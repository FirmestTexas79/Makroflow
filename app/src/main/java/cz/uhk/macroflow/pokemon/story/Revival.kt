package cz.uhk.macroflow.pokemon.story

import android.content.Context
import cz.uhk.macroflow.data.AppDatabase
import cz.uhk.macroflow.data.FirebaseRepository
import cz.uhk.macroflow.pokemon.BattleEngine
import cz.uhk.macroflow.pokemon.BattleFactory
import cz.uhk.macroflow.pokemon.CapturedMakromonEntity
import cz.uhk.macroflow.pokemon.MakrodexStatusEntity
import cz.uhk.macroflow.pokemon.PokemonLevelCalc
import cz.uhk.macroflow.pokemon.alchemy.AlchemyStore
import cz.uhk.macroflow.pokemon.skills.Artifact
import cz.uhk.macroflow.pokemon.skills.ArchStore
import cz.uhk.macroflow.pokemon.skills.SkillStore
import cz.uhk.macroflow.pokemon.wild.MovePool

/**
 * Oživení u lebky Prastarého (docs/adr/0128). Celá kostra (7 částí z Archeologie) + Elixír života z Alchymie:
 * elixír se vylije na obří lebku, ta zazáří – a nic. Pod její čelistí ale leží malinká lebečka axolotla
 * s neporušenou DNA v kostěných žábrách a ta ožije: hráč dostane **Axlu** (#031), jinak v divočině nežije.
 */
object Revival {
    const val SPECIES = "031"
    const val LEVEL = 12

    enum class State { MISSING, READY, DONE }

    fun state(skeleton: Int, elixir: Boolean, revived: Boolean): State = when {
        revived -> State.DONE
        skeleton >= Artifact.COLOSSUS.size && elixir -> State.READY
        else -> State.MISSING
    }

    const val READY_TITLE = "Obřad u lebky"
    const val READY_TEXT = "Saria zapíchla kolem lebky sedm kolíků – za každou část kostry jeden. Pak ti podá ruku.\n\n" +
        "„Kostra je celá. Elixír máš. Vylij ho na lebku – pomalu, ať se vsákne. A kdyby se nic nestalo… " +
        "no, tak jsme aspoň zkusili nejdražší zalévání v dějinách.“"
    const val READY_BUTTON = "⚗️ Vylít Elixír života"

    /** Po cutscéně – hláška v deníku/na mapě. */
    const val AFTER = "🦎 Axlu je s tebou! Prastarý spí dál, ale pod jeho čelistí ležel někdo mnohem menší – " +
        "a ten na probuzení čekal. Saria si zapisuje: „První jméno, které Svět zapomněl. Bylo malé. Dává to smysl.“"

    /** Lebka po oživení. */
    const val DONE_TEXT = "💀 Lebka Prastarého. Pod čelistí zůstala v písku malá prohlubeň ve tvaru lebečky.\n" +
        "Prastarý spí dál. Axlu, který tu spal s ním, je teď s tebou."

    /**
     * Vylije elixír, zapíše oživení a přidá Axlu do Makro-kapsy. Volat mimo hlavní vlákno.
     * Vrátí false, když oživení neprošlo (chybí elixír nebo už proběhlo).
     */
    suspend fun perform(ctx: Context): Boolean {
        if (ArchStore.isRevived(ctx)) return false
        if (!SkillStore.consume(ctx, AlchemyStore.ELIXIR_ITEM, 1)) return false
        SkillStore.set(ctx, ArchStore.REVIVED, 1)
        val base = BattleEngine.initializeStatsForLevel(BattleFactory.createById(SPECIES), LEVEL)
        val mon = CapturedMakromonEntity(
            makromonId = SPECIES,
            name = base.name,
            level = LEVEL,
            xp = PokemonLevelCalc.xpForLevel(LEVEL),
            moveListStr = MovePool.namesOf(MovePool.wildMoveset(SPECIES, LEVEL)),
            caughtDate = System.currentTimeMillis()
        )
        val db = AppDatabase.getDatabase(ctx)
        db.capturedMakromonDao().insertMakromon(mon)
        db.makrodexStatusDao().unlockMakromon(MakrodexStatusEntity(SPECIES))
        runCatching { cz.uhk.macroflow.pokemon.skills.AwardStore.recordCatch(ctx, SPECIES, false) }
        if (FirebaseRepository.isLoggedIn) runCatching {
            FirebaseRepository.uploadCapturedMakromon(mon)
            FirebaseRepository.uploadMakrodexStatus(SPECIES)
        }
        return true
    }
}
