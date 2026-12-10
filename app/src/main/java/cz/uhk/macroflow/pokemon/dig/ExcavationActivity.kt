package cz.uhk.macroflow.pokemon.dig

import android.animation.ValueAnimator
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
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
import cz.uhk.macroflow.pokemon.skills.ArchStore
import cz.uhk.macroflow.pokemon.skills.Archaeology
import cz.uhk.macroflow.pokemon.skills.Artifact
import cz.uhk.macroflow.pokemon.skills.DigArt
import cz.uhk.macroflow.pokemon.skills.Excavation
import cz.uhk.macroflow.pokemon.skills.GearSlot
import cz.uhk.macroflow.pokemon.skills.Quality
import cz.uhk.macroflow.pokemon.skills.SkillStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.cos
import kotlin.math.sin

/**
 * Aktivní vykopávka nálezu (Archeologie, docs/adr/0123): celá obrazovka je sonda ([ExcavationView]). Nahoře vzácnost
 * nálezu a nápověda k fázi, dole volba nástroje (lopatka / štětec). Po vyzvednutí přijde odhalení: nález se zvětší
 * uprostřed v záři barvy vzácnosti, ukáže kvalitu, bonus a co to znamená pro Sbírku (nový / lepší / duplikát → Střepy).
 * Odchod před koncem: nález zůstane čekat na nalezišti, rozkopaná sonda se zahodí.
 */
class ExcavationActivity : AppCompatActivity() {
    companion object {
        private const val EXTRA = "artifact"
        fun intent(ctx: Context, a: Artifact) = Intent(ctx, ExcavationActivity::class.java).putExtra(EXTRA, a.code)
    }

    private lateinit var root: FrameLayout
    private lateinit var view: ExcavationView
    private lateinit var hint: TextView
    private lateinit var toolRow: LinearLayout
    private var artifact: Artifact = Artifact.LEAF_PRINT
    private var finished = false
    private var lastPhase: Excavation.Phase? = null

    private fun dp(v: Float) = (v * resources.displayMetrics.density).toInt()
    private val font by lazy { ResourcesCompat.getFont(this, R.font.jersey_15) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        artifact = Artifact.fromCode(intent.getIntExtra(EXTRA, 0)) ?: run { finish(); return }
        root = FrameLayout(this).apply { setBackgroundColor(Color.parseColor("#D89658")) }
        setContentView(root)
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() { if (finished) finish() else askLeave() }
        })
        lifecycleScope.launch {
            val (brushGear, st) = withContext(Dispatchers.IO) {
                SkillStore.equipped(this@ExcavationActivity, GearSlot.BRUSH) to SkillStore.state(this@ExcavationActivity)
            }
            val brush = brushGear?.power ?: 10
            val icon = DigArt.find(artifact)
            val mask = BooleanArray(icon.size) { (icon[it] ushr 24) != 0 }
            val dig = Excavation(artifact, mask, Archaeology.spec(artifact.rarity, st.brushBand, brush), brush, safe = brushGear?.ability == cz.uhk.macroflow.pokemon.skills.Ability.STEADY_HAND)
            build(dig, icon, st.outline, brushGear)
        }
    }

    private fun label(text: String, size: Float, color: Int = Color.parseColor("#FFF4DC")) = TextView(this).apply {
        this.text = text; typeface = font; textSize = size; gravity = Gravity.CENTER; setTextColor(color)
        setShadowLayer(0f, dp(1.5f).toFloat(), dp(1.5f).toFloat(), Color.parseColor("#2A1408"))
    }

    private fun woodButton(text: String, onClick: () -> Unit) = label(text, 20f).apply {
        background = GradientDrawable().apply { setColor(Color.parseColor("#8A4420")); cornerRadius = dp(6f).toFloat(); setStroke(dp(3f), Color.parseColor("#2A120A")) }
        setPadding(dp(14f), dp(8f), dp(14f), dp(10f))
        setOnClickListener { onClick() }
    }

    private fun build(dig: Excavation, icon: IntArray, outline: Boolean, brushGear: cz.uhk.macroflow.pokemon.skills.Gear?) {
        view = ExcavationView(this, dig, icon, artifact.rarity.color.toInt(), outline, brushGear)
        root.addView(view, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        val top = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL }
        top.addView(label("VYKOPÁVKA · ${artifact.site.label.uppercase()}", 22f))
        // vzácnost je tajemství, dokud nález nevyprostíš (docs/adr/0142)
        top.addView(label("Nález: ? ? ?", 18f, Color.parseColor("#FFD25A")))
        hint = label("", 15f).apply { setPadding(dp(16f), dp(2f), dp(16f), 0) }
        top.addView(hint)
        root.addView(top, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP))
        // nástroje se vybírají klepnutím na rohož ve scéně; vpravo nahoře jen odchod
        toolRow = LinearLayout(this)
        val leave = woodButton("✕") { askLeave() }.apply { textSize = 16f; setPadding(dp(10f), dp(4f), dp(10f), dp(6f)) }
        root.addView(leave, FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP or Gravity.END).apply {
            topMargin = dp(10f); rightMargin = dp(10f)
        })
        ViewCompat.setOnApplyWindowInsetsListener(root) { _, ins ->
            val i = ins.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            // lišty jsou skryté (inset 0), ale výřez kamery tam pořád je – nápisy musí začít pod ním
            val safeTop = maxOf(i.top, ins.getInsetsIgnoringVisibility(WindowInsetsCompat.Type.statusBars()).top, dp(36f))
            top.setPadding(dp(40f), safeTop + dp(6f), dp(40f), 0)
            (leave.layoutParams as FrameLayout.LayoutParams).topMargin = safeTop + dp(10f); leave.requestLayout()
            ins
        }
        // scéna se staví až po načtení dat – insety už mohly proběhnout, tak si je vyžádáme znovu
        top.setPadding(dp(40f), dp(42f), dp(40f), 0)
        ViewCompat.requestApplyInsets(root)
        view.onChange = { runOnUiThread { update() } }
        view.onCrack = { runOnUiThread { flash("Prasklo to! Poslední vrstvu nad nálezem jen štětcem.") } }
        view.onWind = { runOnUiThread { flash("Zafoukal vítr a zanesl kus nálezu pískem.") } }
        setTool(ExcavationView.Tool.TROWEL)
        update()
    }

    private var flashUntil = 0L
    private fun flash(t: String) { hint.text = t; hint.setTextColor(Color.parseColor("#FFB08A")); flashUntil = System.currentTimeMillis() + 2200 }

    private fun setTool(t: ExcavationView.Tool) {
        if (view.tool != t) view.tool = t
    }

    private fun update() {
        val d = view.dig
        if (d.phase != lastPhase) {
            lastPhase = d.phase
            when (d.phase) {
                Excavation.Phase.BRUSH -> { setTool(ExcavationView.Tool.BRUSH); flash("Nález je pod poslední vrstvou. Teď jen štětcem!") }
                Excavation.Phase.LIFT -> { toolRow.visibility = View.GONE; flash("Odkryto! Drž prst na nálezu a tahem do strany ho vyvažuj.") }
                Excavation.Phase.DONE -> { finishDig(); return }
                else -> Unit
            }
        }
        if (System.currentTimeMillis() < flashUntil) return
        hint.setTextColor(Color.parseColor("#FFF4DC"))
        hint.text = when (d.phase) {
            Excavation.Phase.DIG -> if (view.tool == ExcavationView.Tool.TROWEL) "Lopatkou ťukej do políček. Kde prosvítají světlé tečky, je nález – tam už jen štětcem (rohož dole)."
                else "Štětec čistí jen poslední jemnou vrstvu. Hrubou hlínu sundej lopatkou – klepni na ni na rohoži."
            Excavation.Phase.BRUSH -> "Tahej prstem po nálezu – rafička tempa ať je v zeleném. Rychle = škrábance, pomalu = obrušování."
            Excavation.Phase.LIFT -> "Zvedáš… ${Math.round(d.lift * 100)} %. Rafička náklonu ať zůstane v zeleném."
            Excavation.Phase.DONE -> ""
        } + "  ·  Neporušenost ${d.integrity.toInt()} %"
    }

    private fun askLeave() {
        cz.uhk.macroflow.pokemon.skills.ui.WorkshopMenus.show(root, "Odejít od sondy?", "Nález zůstane čekat na nalezišti, ale rozkopanou sondu zasype písek.") { ui, body, close ->
            body.addView(ui.button("Odejít") { close(); finish() })
            body.addView(ui.spacer(8f))
            body.addView(ui.button("Kopat dál") { close() })
        }
    }

    private fun finishDig() {
        if (finished) return
        finished = true
        val q = view.dig.quality
        val integrity = view.dig.integrity.toInt()
        lifecycleScope.launch {
            val saved = withContext(Dispatchers.IO) { ArchStore.saveFind(this@ExcavationActivity, artifact, q) }
            reveal(q, integrity, saved)
        }
    }

    /** Odhalení: záře v barvě vzácnosti, otáčející se paprsky, velký nález, kvalita hvězdami, bonus a výsledek. */
    private fun reveal(q: Quality, integrity: Int, saved: ArchStore.Saved) {
        val dim = FrameLayout(this).apply { setBackgroundColor(Color.parseColor("#CC120804")); isClickable = true; alpha = 0f }
        val rays = RaysView(this, artifact.rarity.color.toInt())
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL }
        val big = Bitmap.createBitmap(DigArt.find(artifact), 24, 24, Bitmap.Config.ARGB_8888)
        val img = ImageView(this).apply {
            setImageDrawable(BitmapDrawable(resources, big).apply { isFilterBitmap = false })
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        val size = dp(168f)
        val frame = FrameLayout(this)
        frame.addView(rays, FrameLayout.LayoutParams(dp(300f), dp(300f), Gravity.CENTER))
        frame.addView(img, FrameLayout.LayoutParams(size, size, Gravity.CENTER))
        col.addView(frame, LinearLayout.LayoutParams(dp(300f), dp(260f)))
        col.addView(label(artifact.label, 30f))
        col.addView(label("${artifact.rarity.label} · ${artifact.category.label}", 18f, artifact.rarity.color.toInt()))
        val stars = "★".repeat(q.code) + "☆".repeat(3 - q.code)
        col.addView(label("$stars  ${q.label} (neporušenost $integrity %)", 20f, Color.parseColor("#FFE08A")))
        col.addView(label("„${artifact.description}“", 16f, Color.parseColor("#E8D8C0")).apply { setPadding(dp(24f), dp(8f), dp(24f), dp(6f)) })
        col.addView(label("Bonus: " + Archaeology.bonusText(artifact.bonus, q.mult), 18f, Color.parseColor("#B8F0A0")))
        val outcome = when (val o = saved.outcome) {
            is Archaeology.Outcome.New -> "Nový nález ve Sbírce!"
            is Archaeology.Outcome.Upgraded -> "Lepší kus! Ve Sbírce nahradí ${o.from.label} nález."
            is Archaeology.Outcome.Duplicate -> "Tenhle už máš stejně dobrý – rozložen na ${o.shards} Střepů."
        }
        col.addView(label(outcome, 18f).apply { setPadding(0, dp(6f), 0, 0) })
        col.addView(label("+${saved.xp.gained} XP Archeologie" + if (saved.xp.leveledUp) " · Level ${saved.xp.newLevel}!" else "", 16f, Color.parseColor("#FFE08A")))
        saved.newClue?.let { col.addView(label("🗺️ V hlíně byla stopa k nalezišti „${it.label}“! ${cz.uhk.macroflow.pokemon.skills.ui.ArchMenus.where(it).replaceFirstChar { c -> c.uppercase() }} se objevil kruh s otazníkem – klepni na něj.", 16f, Color.parseColor("#9CD4FF")).apply { setPadding(dp(20f), dp(6f), dp(20f), 0) }) }
        col.addView(woodButton("Do Sbírky") { setResult(RESULT_OK); finish() }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(16f) })
        dim.addView(col, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER))
        root.addView(dim, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        dim.animate().alpha(1f).setDuration(300).start()
        img.scaleX = 0.2f; img.scaleY = 0.2f
        img.animate().scaleX(1f).scaleY(1f).setDuration(700).setInterpolator(android.view.animation.OvershootInterpolator(1.6f)).start()
    }

    /** Otáčející se paprsky záře za nálezem (barva vzácnosti). */
    private class RaysView(ctx: Context, private val color: Int) : View(ctx) {
        private val p = Paint().apply { isAntiAlias = true }
        private var a = 0f
        private val anim = ValueAnimator.ofFloat(0f, 360f).apply {
            duration = 9000; repeatCount = ValueAnimator.INFINITE; interpolator = android.view.animation.LinearInterpolator()
            addUpdateListener { a = it.animatedValue as Float; invalidate() }
            start()
        }

        override fun onDetachedFromWindow() { super.onDetachedFromWindow(); anim.cancel() }

        override fun onDraw(c: Canvas) {
            val cx = width / 2f; val cy = height / 2f; val r = minOf(cx, cy)
            p.shader = android.graphics.RadialGradient(cx, cy, r, intArrayOf((color and 0x00FFFFFF) or (0xAA shl 24), color and 0x00FFFFFF), null, android.graphics.Shader.TileMode.CLAMP)
            c.drawCircle(cx, cy, r, p)
            p.shader = null
            p.color = (color and 0x00FFFFFF) or (0x55 shl 24)
            for (k in 0 until 12) {
                val ang = Math.toRadians((a + k * 30).toDouble())
                val path = android.graphics.Path().apply {
                    moveTo(cx, cy)
                    lineTo(cx + (cos(ang - 0.09) * r).toFloat(), cy + (sin(ang - 0.09) * r).toFloat())
                    lineTo(cx + (cos(ang + 0.09) * r).toFloat(), cy + (sin(ang + 0.09) * r).toFloat())
                    close()
                }
                c.drawPath(path, p)
            }
        }
    }
}
