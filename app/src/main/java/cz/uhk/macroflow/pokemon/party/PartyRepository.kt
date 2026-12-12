package cz.uhk.macroflow.pokemon.party

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await
import java.time.LocalDate

/**
 * Party ve Firestore (docs/adr/0173), bez serverových funkcí – tvar a rozsahy hlídá firestore.rules.
 *
 *  parties/{id}                       kind (friends/random), name, code, week, members[], names{uid: jméno}, owner, open
 *  parties/{id}/weeks/{týden}/m/{uid} name, d1..d7 (body po – ne, 0–20), joined (den připojení), paused[1–7]
 *
 * Každý hráč píše jen svůj týdenní dokument; ostatní čtou jen body a jméno – žádná data o jídle, váze ani spánku.
 */
object PartyRepository {
    const val MAX_MEMBERS = 6
    private const val PARTIES = "parties"
    private val db get() = FirebaseFirestore.getInstance()
    val uid: String? get() = FirebaseAuth.getInstance().currentUser?.uid

    data class Party(
        val id: String, val kind: String, val name: String, val code: String?, val week: String?,
        val members: List<String>, val names: Map<String, String>, val owner: String, val open: Boolean
    ) {
        val isRandom get() = kind == RANDOM
    }

    const val FRIENDS = "friends"
    const val RANDOM = "random"

    @Suppress("UNCHECKED_CAST")
    private fun party(id: String, d: Map<String, Any?>?): Party? {
        d ?: return null
        return Party(id, d["kind"] as? String ?: return null, d["name"] as? String ?: "", d["code"] as? String, d["week"] as? String,
            (d["members"] as? List<String>).orEmpty(), (d["names"] as? Map<String, String>).orEmpty(), d["owner"] as? String ?: "",
            d["open"] as? Boolean ?: false)
    }

    suspend fun get(id: String): Party? = party(id, db.collection(PARTIES).document(id).get().await().data)

    /** Parta kamarádů s kódem pro pozvání. */
    suspend fun createFriends(name: String, myName: String): Party {
        val me = uid ?: error("nepřihlášen")
        val ref = db.collection(PARTIES).document()
        val code = PartyCode.random()
        ref.set(mapOf("kind" to FRIENDS, "name" to name.take(20), "code" to code, "week" to "", "members" to listOf(me),
            "names" to mapOf(me to myName.take(16)), "owner" to me, "open" to true, "createdAt" to FieldValue.serverTimestamp(), "v" to 1)).await()
        return get(ref.id)!!
    }

    suspend fun findByCode(code: String): Party? =
        db.collection(PARTIES).whereEqualTo("code", PartyCode.normalize(code)).limit(1).get().await().documents.firstOrNull()?.let { party(it.id, it.data) }

    /** Přidá hráče do party (transakce: místo se nesmí přečerpat). Vrací partu, nebo null, když je plná. */
    suspend fun join(id: String, myName: String): Party? {
        val me = uid ?: return null
        val ref = db.collection(PARTIES).document(id)
        val ok = db.runTransaction { tr ->
            val p = party(id, tr.get(ref).data) ?: return@runTransaction false
            if (me in p.members) return@runTransaction true
            if (p.members.size >= MAX_MEMBERS) return@runTransaction false
            val members = p.members + me
            tr.update(ref, mapOf("members" to members, "names.$me" to myName.take(16), "open" to (members.size < MAX_MEMBERS)))
            true
        }.await()
        return if (ok) get(id) else null
    }

    suspend fun leave(id: String) {
        val me = uid ?: return
        val ref = db.collection(PARTIES).document(id)
        db.runTransaction { tr ->
            val p = party(id, tr.get(ref).data) ?: return@runTransaction
            if (me !in p.members) return@runTransaction
            if (p.members.size == 1) tr.delete(ref)
            else tr.update(ref, mapOf("members" to p.members - me, "names.$me" to FieldValue.delete(), "open" to true))
        }.await()
    }

    /** Náhodná parta na tento týden: volné místo v otevřené partě, jinak se založí nová. */
    suspend fun joinRandom(week: String, myName: String): Party {
        val me = uid ?: error("nepřihlášen")
        val candidates = db.collection(PARTIES).whereEqualTo("kind", RANDOM).whereEqualTo("week", week).whereEqualTo("open", true)
            .limit(10).get().await().documents.mapNotNull { party(it.id, it.data) }.filter { me !in it.members }
            .sortedByDescending { it.members.size }      // doplnit nejdřív skoro plné party
        for (c in candidates) join(c.id, myName)?.let { return it }
        val ref = db.collection(PARTIES).document()
        ref.set(mapOf("kind" to RANDOM, "name" to PartyCode.randomName(week, ref.id), "code" to "", "week" to week, "members" to listOf(me),
            "names" to mapOf(me to myName.take(16)), "owner" to me, "open" to true, "createdAt" to FieldValue.serverTimestamp(), "v" to 1)).await()
        return get(ref.id)!!
    }

    // ── týdenní příspěvky ──

    private fun weekDoc(id: String, week: String, member: String) =
        db.collection(PARTIES).document(id).collection("weeks").document(week).collection("m").document(member)

    /** Nahraje body svého týdne (d1 = pondělí … d7 = neděle). */
    suspend fun upload(id: String, week: String, myName: String, days: Map<String, Int>, monday: LocalDate, joined: LocalDate, paused: Set<Int>) {
        val me = uid ?: return
        val data = HashMap<String, Any>()
        data["name"] = myName.take(16)
        for (i in 0 until 7) data["d${i + 1}"] = (days[monday.plusDays(i.toLong()).toString()] ?: 0).coerceIn(0, PartyScore.DAY_MAX)
        data["joined"] = joined.toString()
        data["paused"] = paused.filter { it in 1..7 }.sorted()
        data["updatedAt"] = FieldValue.serverTimestamp()
        weekDoc(id, week, me).set(data, SetOptions.merge()).await()
    }

    /** Členové party v daném týdnu (jen ti, kdo už něco nahráli). */
    @Suppress("UNCHECKED_CAST")
    suspend fun members(id: String, week: String, monday: LocalDate): List<PartyEval.Member> =
        db.collection(PARTIES).document(id).collection("weeks").document(week).collection("m").get().await().documents.map { d ->
            val days = (0 until 7).associate { i -> monday.plusDays(i.toLong()).toString() to ((d.getLong("d${i + 1}") ?: 0L).toInt()) }
            val joined = runCatching { LocalDate.parse(d.getString("joined")) }.getOrDefault(monday)
            val paused = (d.get("paused") as? List<Long>).orEmpty().map { monday.plusDays(it - 1).toString() }.toSet()
            PartyEval.Member(d.id, d.getString("name") ?: "?", days, joined, paused)
        }
}

/** Kódy a jména part. */
object PartyCode {
    private const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"   // bez 0/O a 1/I
    fun random(rng: kotlin.random.Random = kotlin.random.Random.Default) = (1..6).map { ALPHABET[rng.nextInt(ALPHABET.length)] }.joinToString("")
    fun normalize(code: String) = code.trim().uppercase().filter { it in ALPHABET }

    private val ADJ = listOf("Železná", "Ranní", "Tichá", "Bouřná", "Zlatá", "Mlžná", "Kamenná", "Divoká", "Věrná", "Hladová")
    private val NOUN = listOf("smečka", "družina", "výprava", "hlídka", "rota", "karavana", "posádka", "garda")
    /** Jméno náhodné party (deterministické podle id, ať ho všichni vidí stejně). */
    fun randomName(week: String, id: String): String {
        val h = (week + id).hashCode() and 0x7fffffff
        return "${ADJ[h % ADJ.size]} ${NOUN[(h / ADJ.size) % NOUN.size]}"
    }
}
