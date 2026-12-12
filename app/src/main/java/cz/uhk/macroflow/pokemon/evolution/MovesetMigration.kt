package cz.uhk.macroflow.pokemon.evolution

import android.content.Context
import cz.uhk.macroflow.data.AppDatabase
import cz.uhk.macroflow.data.FirebaseRepository
import cz.uhk.macroflow.pokemon.wild.MovePool

/**
 * Jednorázové srovnání sad útoků s novými roadmapami (docs/adr/0176): útok, který druh na svém levelu ještě
 * neumí, zmizí a volná místa se doplní naposledy naučenými útoky (zraňující přednostně).
 */
object MovesetMigration {

    private const val KEY = "MOVESETS_V0176"

    fun migrate(speciesId: String, level: Int, current: List<String>): List<String> {
        val pool = MovePool.pool(speciesId, level)
        val names = pool.map { it.name }.toSet()
        val kept = current.filter { it in names }.distinct().take(MovePool.MAX_MOVES).toMutableList()
        val target = minOf(MovePool.MAX_MOVES, pool.size)
        // nejdřív nejnovější zraňující, pak ostatní nejnovější
        val fill = pool.reversed().sortedByDescending { it.power > 0 }.map { it.name }.filter { it !in kept }
        if (kept.none { n -> pool.first { it.name == n }.power > 0 }) fill.firstOrNull { n -> pool.first { it.name == n }.power > 0 }?.let { kept += it }
        for (n in fill) { if (kept.size >= target) break; if (n !in kept) kept += n }
        return kept.take(MovePool.MAX_MOVES)
    }

    /** Volat mimo hlavní vlákno; proběhne jen jednou. */
    fun runOnce(ctx: Context) {
        val prefs = ctx.getSharedPreferences("GamePrefs", Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY, false)) return
        val dao = AppDatabase.getDatabase(ctx).capturedMakromonDao()
        for (m in dao.getAllCaught()) {
            val cur = m.moveListStr.split(',').map { it.trim() }.filter { it.isNotEmpty() }
            val next = migrate(m.makromonId, m.level, cur)
            if (next != cur) {
                m.moveListStr = next.joinToString(",")
                dao.updateMakromon(m)
                if (FirebaseRepository.isLoggedIn) runCatching { kotlinx.coroutines.runBlocking { FirebaseRepository.uploadCapturedMakromon(m) } }
            }
        }
        prefs.edit().putBoolean(KEY, true).apply()
    }
}
