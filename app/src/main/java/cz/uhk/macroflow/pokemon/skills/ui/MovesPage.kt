package cz.uhk.macroflow.pokemon.skills.ui

import cz.uhk.macroflow.pokemon.MoveNames
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import cz.uhk.macroflow.data.AppDatabase
import cz.uhk.macroflow.data.FirebaseRepository
import cz.uhk.macroflow.pokemon.BattleEngine
import cz.uhk.macroflow.pokemon.BattleFactory
import cz.uhk.macroflow.pokemon.CapturedMakromonEntity
import cz.uhk.macroflow.pokemon.MakromonType
import cz.uhk.macroflow.pokemon.Move
import cz.uhk.macroflow.pokemon.Moves
import cz.uhk.macroflow.pokemon.evolution.MoveLearning
import cz.uhk.macroflow.pokemon.species.SpeciesRegistry
import cz.uhk.macroflow.pokemon.wild.MovePool

/**
 * Útoky a roadmapa Makromona (docs/adr/0176): typy, schopnost, statistiky na levelu, 4 útoky do boje a celá
 * roadmapa do levelu 80. Naučený útok z roadmapy jde kdykoli přidat na volné místo nebo vyměnit za jiný.
 */
object MovesPage {

    fun typeColor(t: MakromonType): Int = Color.parseColor(when (t) {
        MakromonType.NORMAL -> "#8C8270"; MakromonType.FIRE -> "#C8552E"; MakromonType.WATER -> "#2E6FB0"
        MakromonType.GRASS -> "#4E8A2A"; MakromonType.ELECTRIC -> "#C9A21A"; MakromonType.BUG -> "#7A8A1E"
        MakromonType.FLYING -> "#6A7FC0"; MakromonType.GHOST -> "#5A3F8A"; MakromonType.GROUND -> "#8A6A3A"
        MakromonType.PSYCHIC -> "#B0477A"; MakromonType.DRAGON -> "#4A3FA8"; MakromonType.POISON -> "#7A3B8A"
        MakromonType.FAIRY -> "#C06A9A"; MakromonType.ICE -> "#3FA6B8"; MakromonType.FIGHTING -> "#A8402E"
    })

    private fun pill(ui: WoodUi, label: String, color: Int): View = ui.text(label, 12f, Color.WHITE, Gravity.CENTER).apply {
        background = GradientDrawable().apply { cornerRadius = 3 * ui.dp; setColor(color) }
        setPadding(ui.px(6f), ui.px(1f), ui.px(6f), ui.px(2f))
        setShadowLayer(2f, 0f, 1f, Color.parseColor("#55000000"))
    }

    private fun section(ui: WoodUi, box: LinearLayout, title: String) =
        box.addView(ui.text(title, 19f, ui.rust).apply { setPadding(0, ui.px(10f), 0, ui.px(4f)) })

    /** Typy, schopnost a statistiky druhu na levelu. */
    private fun header(ui: WoodUi, box: LinearLayout, speciesId: String, level: Int) {
        val sp = SpeciesRegistry.byId(speciesId) ?: return
        val mon = BattleEngine.initializeStatsForLevel(BattleFactory.createById(speciesId), level)
        box.addView(ui.row().apply {
            gravity = Gravity.CENTER_VERTICAL
            listOfNotNull(mon.speciesType, mon.type2).forEach { t ->
                addView(pill(ui, MoveLearning.typeLabel(t), typeColor(t)), LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = ui.px(6f) })
            }
        })
        mon.ability?.let { a ->
            box.addView(ui.text("✦ ${a.label}", 17f, ui.ink).apply { setPadding(0, ui.px(6f), 0, 0) })
            box.addView(ui.text(a.desc, 14f, ui.inkSoft))
        }
        val stats = listOf("HP" to mon.maxHp, "Útok" to mon.attack, "Obrana" to mon.defense, "Rychlost" to mon.speed)
        val st = sp.guardianOf?.let { SpeciesRegistry.byId(it)?.stats } ?: sp.stats
        val base = listOf(st.hp, st.atk, st.def, st.spd)
        box.addView(ui.text("Statistiky na levelu $level", 14f, ui.inkSoft).apply { setPadding(0, ui.px(8f), 0, ui.px(2f)) })
        stats.forEachIndexed { i, (label, v) ->
            box.addView(ui.row().apply {
                gravity = Gravity.CENTER_VERTICAL
                addView(ui.text(label, 14f, ui.ink), LinearLayout.LayoutParams(ui.px(74f), ViewGroup.LayoutParams.WRAP_CONTENT))
                addView(View(ui.ctx).apply {
                    background = GradientDrawable().apply { cornerRadius = 2 * ui.dp; setColor(Color.parseColor("#7F9148")) }
                }, LinearLayout.LayoutParams((ui.px(150f) * (base[i] / 130f).coerceIn(0.05f, 1f)).toInt(), ui.px(8f)))
                addView(ui.text("$v", 14f, ui.ink).apply { setPadding(ui.px(8f), 0, 0, 0) })
            })
        }
    }

    /** Řádek útoku: typ, jméno, síla/přesnost, efekt; [state] vpravo. */
    private fun moveRow(ui: WoodUi, m: Move, state: String?, stateColor: Int, dim: Boolean, onClick: (() -> Unit)?): View =
        WorkshopMenus.card(ui).apply {
            orientation = LinearLayout.VERTICAL
            alpha = if (dim) 0.5f else 1f
            addView(ui.row().apply {
                gravity = Gravity.CENTER_VERTICAL
                addView(pill(ui, MoveLearning.typeLabel(m.type), typeColor(m.type)))
                addView(ui.text(m.label, 17f, ui.ink).apply { setPadding(ui.px(8f), 0, 0, 0) }, ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                state?.let { addView(ui.text(it, 14f, stateColor)) }
            })
            val nums = (if (m.power > 0) "Síla ${m.power} · " else "") + "Přesnost ${m.accuracy} % · PP ${m.maxPp}"
            val fx = MoveLearning.fullText(m)
            addView(ui.text(if (fx.isEmpty()) nums else "$nums\n$fx", 13f, ui.inkSoft).apply { setPadding(0, ui.px(3f), 0, 0) })
            (layoutParams as LinearLayout.LayoutParams).topMargin = ui.px(6f)
            onClick?.let { c -> isClickable = true; setOnClickListener { c() } }
        }

    /** Kapsa → Útoky: chycený Makromon, útoky jdou měnit. */
    fun showForCaught(root: FrameLayout, m: CapturedMakromonEntity, onChanged: () -> Unit) {
        val current = MovePool.resolve(m.moveListStr, BattleFactory.createById(m.makromonId).moves).map { it.name }
        val road = MovePool.roadmap(m.makromonId)
        WorkshopMenus.show(root, "Útoky · ${m.name}", "Lv ${m.level} · klepni na naučený útok z roadmapy a vezmi ho do boje") { ui, body, close ->
            header(ui, body, m.makromonId, m.level)
            section(ui, body, "Do boje (${current.size}/${MovePool.MAX_MOVES})")
            current.forEach { n -> Moves.find(n)?.let { body.addView(moveRow(ui, it, null, ui.olive, false, null)) } }
            section(ui, body, "Roadmapa do levelu 80")
            road.forEach { e ->
                val mv = Moves.find(e.move) ?: return@forEach
                val known = e.move in current
                val open = e.level <= m.level
                val state = when { known -> "✓ v boji"; open -> "Lv ${e.level} · vzít ▸"; else -> "🔒 Lv ${e.level}" }
                body.addView(moveRow(ui, mv, state, if (known) ui.olive else if (open) ui.rust else ui.inkSoft, !open,
                    if (open && !known) ({ close(); take(root, m, current, e.move, onChanged) }) else null))
            }
        }
    }

    private fun take(root: FrameLayout, m: CapturedMakromonEntity, current: List<String>, move: String, onChanged: () -> Unit) {
        if (current.size < MovePool.MAX_MOVES) { save(root, m, MoveLearning.learn(current, move), onChanged); return }
        WorkshopMenus.show(root, "Za co vyměnit?", "${m.name} umí ${MovePool.MAX_MOVES} útoky. Který zapomene, aby se naučil ${MoveNames.cz(move)}?") { ui, body, _ ->
            current.forEachIndexed { i, n ->
                Moves.find(n)?.let { body.addView(moveRow(ui, it, "zapomenout ▸", ui.rust, false) { save(root, m, MoveLearning.replace(current, i, move), onChanged) }) }
            }
            body.addView(ui.button("Zpět") { showForCaught(root, m, onChanged) }.apply {
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = ui.px(10f) }
            })
        }
    }

    private fun save(root: FrameLayout, m: CapturedMakromonEntity, moves: List<String>, onChanged: () -> Unit) {
        m.moveListStr = moves.joinToString(",")
        val app = root.context.applicationContext
        Thread {
            AppDatabase.getDatabase(app).capturedMakromonDao().updateMakromon(m)
            if (FirebaseRepository.isLoggedIn) runCatching { kotlinx.coroutines.runBlocking { FirebaseRepository.uploadCapturedMakromon(m) } }
            root.post { onChanged(); showForCaught(root, m, onChanged) }
        }.start()
    }

    /** Makrodex: typy, schopnost, základní síla a roadmapa druhu (jen pro čtení). */
    fun showForSpecies(root: FrameLayout, id: String, title: String) {
        val speciesId = SpeciesRegistry.byId(id)?.guardianOf ?: id
        WorkshopMenus.show(root, "Roadmapa · $title", "Co se druh naučí s levelem (vyvinutý umí i útoky předchůdců)") { ui, body, _ ->
            header(ui, body, speciesId, 50)
            section(ui, body, "Útoky")
            MovePool.roadmap(speciesId).forEach { e ->
                Moves.find(e.move)?.let { body.addView(moveRow(ui, it, if (e.level <= 1) "start" else "Lv ${e.level}", ui.olive, false, null)) }
            }
        }
    }
}
