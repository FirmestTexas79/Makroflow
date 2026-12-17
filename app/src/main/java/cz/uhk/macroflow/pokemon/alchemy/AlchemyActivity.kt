package cz.uhk.macroflow.pokemon.alchemy

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import cz.uhk.macroflow.R
import cz.uhk.macroflow.pokemon.forge.ForgeCardView
import cz.uhk.macroflow.pokemon.forge.ForgeProgressView
import cz.uhk.macroflow.pokemon.forge.MinigameTheme
import cz.uhk.macroflow.pokemon.skills.SkillArt
import cz.uhk.macroflow.pokemon.skills.SkillStore
import cz.uhk.macroflow.pokemon.skills.ui.WorkshopMenus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Alchymie – minihra regionu 2 (docs/adr/0125). Nahoře laboratoř Charmirry (police s lahvičkami, kotel, relikvie),
 * pod ní bar odemykání a švestkový panel se 3 × 3 vylepšeními. Tlačítko Bonusy přepne panel na seznam pasivních
 * bonusů za suroviny (bez popupu), Transmutace je reborn. Stejné rozvržení a principy jako Výheň (docs/adr/0118).
 */
class AlchemyActivity : AppCompatActivity() {
    private var st = Alchemy.State()
    private var saved: Alchemy.State? = null
    private var life = Alchemy.Life()
    private var loaded = false
    private lateinit var root: FrameLayout
    private lateinit var lab: LabView
    private lateinit var cards: List<ForgeCardView>
    private lateinit var unlockBar: ForgeProgressView
    private var lastUnlocked = -1
    private val theme = MinigameTheme.ALCHEMY

    private lateinit var panelTitle: TextView
    private lateinit var panelSub: TextView
    private lateinit var grid: LinearLayout
    private lateinit var passiveScroll: ScrollView
    private lateinit var passiveList: LinearLayout
    private lateinit var passBtn: TextView
    private var showingPassives = false
    private var transmuting = false
    private val passiveUpdaters = mutableListOf<() -> Unit>()
    private val backToUpgrades = object : OnBackPressedCallback(false) {
        override fun handleOnBackPressed() { showPassives(false) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        root = FrameLayout(this).apply { setBackgroundColor(Color.parseColor("#0E0A14")) }
        setContentView(root)
        onBackPressedDispatcher.addCallback(this, backToUpgrades)
        build()
        lifecycleScope.launch {
            val r = withContext(Dispatchers.IO) {
                val s = AlchemyStore.load(this@AlchemyActivity)
                val l = AlchemyStore.life(this@AlchemyActivity)
                Triple(s, l, AlchemyStore.offline(this@AlchemyActivity, s, l))
            }
            val (s, l, off) = r
            val (afterOff, gain) = off
            val newFlasks = afterOff.shelf.count { it > 0 } - s.shelf.count { it > 0 }
            st = afterOff; saved = s; life = l; loaded = true
            lab.setShelf(st.shelf, brewed = false)
            refresh()
            if (gain >= 1 || newFlasks > 0) {
                val parts = mutableListOf<String>()
                if (gain >= 1) parts += "+${Alchemy.format(gain)}"
                if (newFlasks > 0) parts += "$newFlasks nových lahviček"
                cz.uhk.macroflow.pokemon.skills.ui.GameToast.say(this@AlchemyActivity, "⚗️ Kotel mezitím vařil: ${parts.joinToString(", ")}")
            }
            loop()
        }
    }

    private fun dp(v: Float) = (v * resources.displayMetrics.density).toInt()

    private fun button(label: String, size: Float = 18f, onClick: () -> Unit) = TextView(this).apply {
        text = label; typeface = ResourcesCompat.getFont(this@AlchemyActivity, R.font.jersey_15); textSize = size; gravity = Gravity.CENTER
        setTextColor(Color.parseColor("#F8EEFF"))
        background = GradientDrawable().apply { setColor(Color.parseColor("#6A3E78")); cornerRadius = dp(6f).toFloat(); setStroke(dp(3f), Color.parseColor("#160A1C")) }
        setPadding(dp(12f), 0, dp(12f), 0)
        setOnClickListener { onClick() }
    }

    private fun build() {
        val font = ResourcesCompat.getFont(this, R.font.jersey_15)
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(col, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        ViewCompat.setOnApplyWindowInsetsListener(root) { _, ins ->
            val i = ins.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            col.setPadding(i.left, i.top, i.right, i.bottom); ins
        }
        lab = LabView(this).apply {
            onStir = { if (loaded) { st = Alchemy.stir(st); brew = st.brew } }
            onPour = { from, to -> pour(from, to) }
            flaskRate = { tier -> Alchemy.amount(Alchemy.flaskRate(st, life, tier)).second }
        }
        col.addView(lab, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 0.60f))
        unlockBar = ForgeProgressView(this, theme)
        col.addView(unlockBar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(54f)).apply { setMargins(dp(14f), dp(2f), dp(14f), dp(2f)) })

        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8f), dp(6f), dp(8f), dp(6f))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#2A1634")); cornerRadius = dp(10f).toFloat(); setStroke(dp(4f), Color.parseColor("#160A1C"))
            }
        }
        col.addView(panel, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 0.40f).apply { setMargins(dp(8f), dp(2f), dp(8f), dp(8f)) })
        panelTitle = TextView(this).apply {
            text = "LABORATOŘ CHARMIRRY"; typeface = font; textSize = 21f; gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#F0D8A8")); setShadowLayer(0f, 2f, 2f, Color.parseColor("#160A1C"))
        }
        panel.addView(panelTitle)
        panelSub = TextView(this).apply { typeface = font; textSize = 16f; gravity = Gravity.CENTER; visibility = View.GONE; setTextColor(Color.parseColor("#E4D4F0")) }
        panel.addView(panelSub)
        val content = FrameLayout(this)
        panel.addView(content, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f).apply { topMargin = dp(4f) })
        grid = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(grid, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        val list = mutableListOf<ForgeCardView>()
        for (r in 0 until 3) {
            val line = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            grid.addView(line, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
            for (c in 0 until 3) {
                val up = Alchemy.Up.entries[r * 3 + c]
                val card = ForgeCardView(this, theme) { max -> buy(up, max) }
                list += card
                line.addView(card, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply { setMargins(dp(3f), dp(3f), dp(3f), dp(3f)) })
            }
        }
        cards = list
        passiveList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        passiveScroll = ScrollView(this).apply {
            visibility = View.GONE; isVerticalScrollBarEnabled = false; overScrollMode = View.OVER_SCROLL_NEVER
            addView(passiveList, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }
        content.addView(passiveScroll, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        val bar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        panel.addView(bar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(42f)).apply { topMargin = dp(4f) })
        bar.addView(button("← ZPĚT") { finish() }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT))
        bar.addView(View(this), LinearLayout.LayoutParams(dp(6f), 1))
        bar.addView(button("⚗ TRANSMUTACE") { askReborn() }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f))
        bar.addView(View(this), LinearLayout.LayoutParams(dp(6f), 1))
        passBtn = button("✦ BONUSY") { showPassives(!showingPassives) }
        bar.addView(passBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT))
    }

    // ── hra ──
    private fun pour(from: Int, to: Int) {
        if (!loaded) return
        when (val r = Alchemy.pour(st, from, to)) {
            is Alchemy.Pour.Merged -> { st = r.st; lab.setShelf(st.shelf, false); lab.mergeFx(to, r.tier, r.skipped) }
            is Alchemy.Pour.Moved -> { st = r.st; lab.setShelf(st.shelf, false) }
            is Alchemy.Pour.Elixir -> { st = r.st; lab.setShelf(st.shelf, false); lab.elixirFx(); save() }
            Alchemy.Pour.Nothing -> if (st.shelf.getOrNull(from) == Alchemy.TIERS && st.shelf.getOrNull(to) == Alchemy.TIERS && st.elixir)
                cz.uhk.macroflow.pokemon.skills.ui.GameToast.say(this, "Elixír života už vznikl. Druhý se uvařit nedá.")
        }
        refresh()
    }

    private fun buy(up: Alchemy.Up, max: Boolean) {
        if (!loaded) return
        if (!Alchemy.unlocked(st, up)) {
            cz.uhk.macroflow.pokemon.skills.ui.GameToast.say(this, "${up.label}: ${explain(up)} Zamčeno – vydělej ${Alchemy.format(Alchemy.UNLOCK[up.ordinal - 1])}."); return
        }
        if (Alchemy.maxed(st, up)) { cz.uhk.macroflow.pokemon.skills.ui.GameToast.say(this, "${up.label}: už na maximu."); return }
        val (next, n) = if (max) Alchemy.buyMax(st, up) else (Alchemy.buy(st, up)?.let { it to 1 } ?: (st to 0))
        if (n == 0) {                                   // nestačí esence: aspoň řekne, co vylepšení dělá
            cz.uhk.macroflow.pokemon.skills.ui.GameToast.say(this, "${up.label}: ${explain(up)} Potřebuješ ${Alchemy.format(Alchemy.cost(st, up))} esence."); return
        }
        st = next
        if (max) cz.uhk.macroflow.pokemon.skills.ui.GameToast.say(this, "${up.label} +$n")
        refresh()
    }

    private fun askReborn() {
        if (transmuting) return
        val cost = Alchemy.rebornCost(st) ?: run { cz.uhk.macroflow.pokemon.skills.ui.GameToast.say(this, "Všechny relikvie už vznikly."); return }
        val next = Alchemy.Relic.entries[st.reborns]
        WorkshopMenus.show(root, "Transmutace", "Cena: ${Alchemy.format(cost)}") { ui, body, close ->
            body.addView(ui.text("Charmirra vlije do kotle všechno, co máš: esenci, lahvičky z polic i vylepšení laboratoře. " +
                "Kotel vzkypí a z hladiny vystoupí něco, co tu zůstane navždy.\n\n" +
                "Vylepšení se zamknou a odemykají se od začátku. Pasivní bonusy a Elixír života zůstanou.\n\n" +
                "${next.label} – ${next.text}", 15f))
            body.addView(ui.spacer(12f))
            body.addView(ui.button(if (Alchemy.canReborn(st)) "⚗ Transmutovat" else "Zatím málo esence", Alchemy.canReborn(st)) {
                Alchemy.reborn(st)?.let { nxt ->
                    val idx = st.reborns
                    close(); st = nxt; save()
                    transmuting = true
                    lab.setShelf(st.shelf, false)
                    refresh()
                    lab.playRelic(idx) { transmuting = false; refresh() }
                }
            })
        }
    }

    private fun showPassives(on: Boolean) {
        showingPassives = on
        grid.visibility = if (on) View.GONE else View.VISIBLE
        passiveScroll.visibility = if (on) View.VISIBLE else View.GONE
        panelSub.visibility = if (on) View.VISIBLE else View.GONE
        panelTitle.text = if (on) "PASIVNÍ BONUSY" else "LABORATOŘ CHARMIRRY"
        passBtn.text = if (on) "⚗ VYLEPŠENÍ" else "✦ BONUSY"
        backToUpgrades.isEnabled = on
        if (on) { passiveScroll.scrollTo(0, 0); loadPassives() }
    }

    private fun loadPassives() {
        lifecycleScope.launch {
            val have = withContext(Dispatchers.IO) { SkillStore.counts(this@AlchemyActivity) }
            if (!showingPassives) return@launch
            val y = passiveScroll.scrollY
            passiveList.removeAllViews(); passiveUpdaters.clear()
            Alchemy.Passive.entries.groupBy { it.ring }.forEach { (ring, ps) ->
                if (ring > 0) passiveList.addView(ringHeader(ring, theme.text))
                ps.forEach { p -> passiveList.addView(passiveRow(p, have), LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(6f) }) }
            }
            passiveScroll.post { passiveScroll.scrollTo(0, y) }
            updatePassives()
        }
    }

    private fun updatePassives() {
        val b = Alchemy.bonuses(st)
        panelSub.text = "XP +${pct(b.xp)} · útok +${pct(b.attack)} · odraz stavu ${pct(b.ward)} · kořist +${pct(b.drop)}" +
            (if (b.hp > 0) " · HP +${pct(b.hp)}" else "") +
            (if (st.reborns >= 2) " · Alembik ×2" else "")
        passiveUpdaters.forEach { it() }
    }

    /** Nadpis kruhu bonusů; zamčený kruh říká, co ho odemkne. */
    private fun ringHeader(ring: Int, color: Int) = TextView(this).apply {
        val open = st.reborns >= ring
        text = "Kruh ${listOf("", "I", "II", "III").getOrElse(ring) { "$ring" }}" + if (open) "" else "  ·  odemkne ${ring}. transmutaci"
        typeface = ResourcesCompat.getFont(this@AlchemyActivity, R.font.jersey_15); textSize = 22f; setTextColor(color)
        alpha = if (open) 1f else 0.7f
        setPadding(dp(4f), dp(12f), 0, dp(6f))
    }

    private fun passiveRow(p: Alchemy.Passive, have: Map<String, Int>): View {
        val font = ResourcesCompat.getFont(this, R.font.jersey_15)
        val cream = theme.text; val soft = theme.soft; val bad = theme.bad
        fun label(t: String, size: Float, color: Int) = TextView(this).apply { text = t; typeface = font; textSize = size; setTextColor(color) }
        val lvl = Alchemy.passiveLevel(st, p)
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10f), dp(10f), dp(10f), dp(10f))
            background = GradientDrawable().apply { setColor(Color.parseColor("#4E2C5C")); cornerRadius = dp(6f).toFloat(); setStroke(dp(3f), Color.parseColor("#160A1C")) }
        }
        row.addView(pixelIcon(AlchemyArt.icon(this, p.icon), 44f))
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(10f), 0, dp(8f), 0) }
        col.addView(label("${p.label}  ${if (p.maxLevel > 1) "$lvl/${p.maxLevel}" else if (lvl > 0) "✓" else ""}", 21f, cream))
        col.addView(label(p.text, 16f, soft))
        if (lvl < p.maxLevel) {
            val need = Alchemy.passiveCost(st, p)
            val (coin, amount) = Alchemy.amount(need)
            val costRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            costRow.addView(pixelIcon(AlchemyArt.icon(this, coin.icon), 26f))
            val costTv = label(" $amount", 18f, cream); costRow.addView(costTv)
            p.materials.forEach { (r, n) ->
                costRow.addView(View(this), LinearLayout.LayoutParams(dp(12f), 1))
                val ic = SkillArt.resourceIcon(r)
                costRow.addView(ImageView(this).apply {
                    val k = maxOf(1, dp(28f) / SkillArt.ITEM)
                    setImageBitmap(Bitmap.createScaledBitmap(Bitmap.createBitmap(ic, SkillArt.ITEM, SkillArt.ITEM, Bitmap.Config.ARGB_8888), SkillArt.ITEM * k, SkillArt.ITEM * k, false))
                })
                costRow.addView(label(" $n", 18f, if ((have[r.itemId] ?: 0) >= n) cream else bad))
            }
            col.addView(costRow)
            passiveUpdaters += { costTv.setTextColor(if (st.esence >= need) cream else bad) }
        }
        row.addView(col, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        if (!Alchemy.ringOpen(st, p)) row.alpha = 0.55f
        else if (lvl < p.maxLevel) row.addView(button("UVAŘIT", 17f) { buyPassive(p) }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(42f)))
        return row
    }

    private fun buyPassive(p: Alchemy.Passive) {
        lifecycleScope.launch {
            val next = withContext(Dispatchers.IO) { AlchemyStore.buyPassive(this@AlchemyActivity, st, p) }
            if (next == null) cz.uhk.macroflow.pokemon.skills.ui.GameToast.say(this@AlchemyActivity, "Chybí esence nebo suroviny.")
            else { st = next; saved = next; refresh(); loadPassives() }
        }
    }

    private fun pixelIcon(b: Bitmap, sizeDp: Float) = ImageView(this).apply {
        val k = maxOf(1, dp(sizeDp) / maxOf(b.width, b.height))
        setImageBitmap(Bitmap.createScaledBitmap(b, b.width * k, b.height * k, false))
        layoutParams = LinearLayout.LayoutParams(b.width * k, b.height * k)
    }

    private fun pct(v: Double) = "${Math.round(v * 100)} %"

    private fun refresh() {
        Alchemy.Up.entries.forEachIndexed { i, up ->
            val c = cards[i]
            val cost = Alchemy.cost(st, up)
            c.icon = AlchemyArt.icon(this, up.icon)
            c.title = up.label
            c.desc = describe(up)
            c.level = st.lvl(up)
            val maxed = Alchemy.maxed(st, up)
            val (coin, s) = Alchemy.amount(cost)
            c.costIcon = if (maxed) null else AlchemyArt.icon(this, coin.icon); c.cost = if (maxed) "MAX" else s
            c.affordable = maxed || st.esence >= cost
            c.locked = !Alchemy.unlocked(st, up)
            c.lockText = if (c.locked) "${describe(up)} · odemkne po ${Alchemy.format(Alchemy.UNLOCK[up.ordinal - 1])}" else ""
            c.invalidate()
        }
        refreshUnlockBar()
        val (coin, s) = Alchemy.amount(st.esence)
        lab.amount = s
        lab.amountIcon = AlchemyArt.icon(this, coin.icon)
        val per = Alchemy.perSecond(st, life)
        lab.rates = "+${Alchemy.amount(per).second}/s · var ${"%.1f".format(java.util.Locale.forLanguageTag("cs"), Alchemy.brewSeconds(st))} s · tier ${Alchemy.brewTier(st)}"
        lab.slots = Alchemy.slots(st)
        lab.brew = st.brew
        lab.brewTier = Alchemy.brewTier(st)
        lab.shelfFull = Alchemy.freeSlot(st) == null
        if (!transmuting) lab.relics = Alchemy.relics(st).size
        if (showingPassives) updatePassives()
    }

    private fun refreshUnlockBar() {
        val count = Alchemy.Up.entries.count { Alchemy.unlocked(st, it) }
        if (lastUnlocked in 0 until count) {
            val fresh = Alchemy.Up.entries.last { Alchemy.unlocked(st, it) }
            cz.uhk.macroflow.pokemon.skills.ui.GameToast.say(this, "🔓 Odemčeno: ${fresh.label}")
        }
        lastUnlocked = count
        val next = Alchemy.nextUnlock(st)
        if (next == null) {
            unlockBar.caption = "Všechna vylepšení jsou odemčená"; unlockBar.value = "✓"; unlockBar.progress = 1f
        } else {
            val (up, need) = next
            unlockBar.caption = "Další vylepšení: ${up.label}"
            unlockBar.value = "${Alchemy.amount(st.earned).second} / ${Alchemy.amount(need).second}"
            unlockBar.progress = (st.earned / need).toFloat()
        }
        unlockBar.invalidate()
    }

    /** Co vylepšení dělá a jak se změní s další úrovní (teď → po nákupu) – krátce, na kartě je místo na jeden řádek. */
    private fun describe(up: Alchemy.Up): String {
        val l = st.lvl(up)
        val nx = st.copy(levels = st.levels.toMutableList().also { it[up.ordinal]++ })
        val cs = java.util.Locale.forLanguageTag("cs")
        fun x(v: Double) = "×" + String.format(cs, "%.2f", v)
        fun s1(v: Double) = String.format(cs, "%.1f", v).removeSuffix(",0")
        val maxed = Alchemy.maxed(st, up)
        return when (up) {
            Alchemy.Up.SPEED -> "Rychlejší var: ${s1(Alchemy.brewSeconds(st))}" + (if (maxed) " s" else " → ${s1(Alchemy.brewSeconds(nx))} s")
            Alchemy.Up.SHELF -> if (maxed) "Police plná: ${Alchemy.slots(st)} míst" else "Místa na polici: ${Alchemy.slots(st)} → ${Alchemy.slots(nx)}"
            Alchemy.Up.CATALYST -> "Všechna esence ${x(Alchemy.catalystMult(l))}→${x(Alchemy.catalystMult(l + 1))}"
            Alchemy.Up.TIER -> if (maxed) "Kotel vaří tier ${Alchemy.brewTier(st)}" else "Kotel vaří tier ${Alchemy.brewTier(st)} → ${Alchemy.brewTier(nx)}"
            Alchemy.Up.DOUBLE -> "Slití přeskočí tier ${s1(Alchemy.doubleChance(l) * 100)}→${s1(Alchemy.doubleChance(l + 1) * 100)} %"
            Alchemy.Up.APPRENTICE -> Alchemy.apprenticeSeconds(st)?.let { "Učeň slévá co ${s1(it)}→${s1(Alchemy.apprenticeSeconds(nx)!!)} s" }
                ?: "Učeň slévá sám (co ${s1(Alchemy.BASE_APPRENTICE_S)} s)"
            Alchemy.Up.FLAME -> "Když nehraješ ${Math.round(Alchemy.offlineFraction(l) * 100)} → ${Math.round(Alchemy.offlineFraction(l + 1) * 100)} %"
            Alchemy.Up.STEPS -> "Kroky násobí ${x(Alchemy.stepsMult(l, life.steps))}→${x(Alchemy.stepsMult(l + 1, life.steps))}"
            Alchemy.Up.SLEEP -> "Spánek násobí ${x(Alchemy.sleepMult(l, life.sleepHours))}→${x(Alchemy.sleepMult(l + 1, life.sleepHours))}"
        }
    }

    /** Celé vysvětlení do bublinky (klepnutí na zamčenou kartu, podržení prstu). */
    private fun explain(up: Alchemy.Up): String = when (up) {
        Alchemy.Up.SPEED -> "Kotel uvaří lahvičku o 10 % rychleji za každou úroveň."
        Alchemy.Up.SHELF -> "Každá úroveň přidá na polici jedno místo pro lahvičku (nejvýš ${Alchemy.MAX_SLOTS})."
        Alchemy.Up.CATALYST -> "Všechny lahvičky dávají o 10 % víc esence za každou úroveň."
        Alchemy.Up.TIER -> "Kotel vaří rovnou lahvičky o tier lepší – dávají dvakrát víc esence."
        Alchemy.Up.DOUBLE -> "Šance, že slití dvou lahviček přeskočí tier (nejvýš 15 %)."
        Alchemy.Up.APPRENTICE -> "Učeň sám slévá nejnižší dvojice lahviček; každá další úroveň ho zrychlí."
        Alchemy.Up.FLAME -> "Kolik esence police dává, když hru nemáš otevřenou (až ${Alchemy.OFFLINE_CAP_H} h)."
        Alchemy.Up.STEPS -> "Dnešní kroky (dnes ${life.steps}) násobí veškerou esenci; úroveň zvedá, jak moc."
        Alchemy.Up.SLEEP -> "Spánek minulé noci (${String.format(java.util.Locale.forLanguageTag("cs"), "%.1f", life.sleepHours)} h) násobí veškerou esenci; úroveň zvedá, jak moc."
    }

    private fun loop() {
        lifecycleScope.launch {
            var last = System.currentTimeMillis(); var lastSave = last; var lastLife = last
            while (isActive) {
                delay(200)
                val now = System.currentTimeMillis()
                if (!transmuting) {
                    val r = Alchemy.tick(st, (now - last) / 1000.0, life)
                    st = r.st
                    if (r.brewed > 0 || r.merged.isNotEmpty()) lab.setShelf(st.shelf, r.brewed > 0)
                    r.merged.forEach { lab.mergeFx(it, st.shelf[it], false) }
                }
                last = now
                refresh()
                if (now - lastSave > 10_000) { save(); lastSave = now }
                if (now - lastLife > 60_000) { life = withContext(Dispatchers.IO) { AlchemyStore.life(this@AlchemyActivity) }; lastLife = now }
            }
        }
    }

    private fun save() {
        if (!loaded) return
        val s = st; val before = saved
        saved = s
        lifecycleScope.launch(Dispatchers.IO) { AlchemyStore.save(this@AlchemyActivity, s, before) }
    }

    override fun onPause() {
        super.onPause()
        if (loaded) { val s = st; val before = saved; saved = s; Thread { AlchemyStore.save(applicationContext, s, before) }.start() }
    }
}
