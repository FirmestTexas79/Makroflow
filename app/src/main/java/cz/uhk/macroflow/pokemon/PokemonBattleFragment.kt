package cz.uhk.macroflow.pokemon

import android.animation.*
import android.content.Context
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.*
import android.view.animation.*
import android.widget.*
import androidx.fragment.app.Fragment
import cz.uhk.macroflow.R
import cz.uhk.macroflow.common.MainActivity
import kotlin.math.*
import kotlin.random.Random

class PokemonBattleFragment : Fragment() {

    companion object {
        private const val ARG_TRAINER = "trainer"

        /** Souboj s trenérem v aréně (docs/adr/0076). */
        fun forTrainer(t: cz.uhk.macroflow.pokemon.trainer.Trainer) = PokemonBattleFragment().apply {
            arguments = Bundle().apply { putString(ARG_TRAINER, cz.uhk.macroflow.pokemon.trainer.Trainers.toJson(t)) }
        }
    }

    private var isClosing = false

    /** Shiny se losuje tady (ne ve view), aby na něj mohlo reagovat už intro. */
    private var isShiny = false

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        val ctx = requireContext()
        val dp  = ctx.resources.displayMetrics.density

        // Tutoriálové křoví je vždy stejné; ladicí přepínač vynutí shiny jen pro jedno setkání
        val gamePrefs = ctx.getSharedPreferences("GamePrefs", Context.MODE_PRIVATE)
        val trainer = cz.uhk.macroflow.pokemon.trainer.Trainers.fromJson(arguments?.getString(ARG_TRAINER))
        // Strážce jeskyně / legenda z vrcholu (docs/adr/0014) – příznak platí jen pro tento souboj
        val special = if (trainer != null) null else cz.uhk.macroflow.pokemon.legend.SpecialBattle.from(
            gamePrefs.getString(cz.uhk.macroflow.pokemon.legend.SpecialBattle.PREF, null))
        if (trainer == null) gamePrefs.edit().remove(cz.uhk.macroflow.pokemon.legend.SpecialBattle.PREF).apply()
        val forced = trainer != null || gamePrefs.contains("FORCE_ENCOUNTER_ID") || special != null
        val debugShiny = gamePrefs.getBoolean("DEBUG_FORCE_SHINY", false)
        if (debugShiny) gamePrefs.edit().remove("DEBUG_FORCE_SHINY").apply()
        isShiny = !forced && (debugShiny || cz.uhk.macroflow.pokemon.shiny.ShinyPalette.roll())

        val root = FrameLayout(ctx).apply {
            // tmavé dřevo jako rám spodního panelu souboje (docs/adr/0190)
            setBackgroundColor(Color.parseColor("#2E1B0E"))
            isClickable = true   // v aréně leží souboj přes celou aplikaci – dotyky nesmí propadnout dolů
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        // ── BATTLE OBSAH ──────────────────────────────────────────────────────
        val battleContent = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity     = Gravity.CENTER
            alpha       = 0f
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }

        val titleTv = TextView(ctx).apply {
            text      = when {
                trainer?.kind == cz.uhk.macroflow.pokemon.trainer.Trainer.Kind.GHOST -> "☾  TRENÉR DUCHŮ  ☾"
                trainer != null -> "⚔  ARÉNA  ⚔"
                special?.kind == cz.uhk.macroflow.pokemon.legend.SpecialBattle.Kind.LEGEND -> "✦  LEGENDA  ✦"
                special?.friendly == true -> "✋  PŘÁTELSKÝ ZÁPAS  ✋"
                special != null -> "⚔  STRÁŽCE  ⚔"
                isShiny -> "✦  SHINY SETKÁNÍ  ✦"
                else -> "★  SETKÁNÍ  ★"
            }
            textSize  = 10f
            typeface  = androidx.core.content.res.ResourcesCompat.getFont(ctx, R.font.jersey_15)
            setTextColor(Color.parseColor(if (isShiny || special?.kind == cz.uhk.macroflow.pokemon.legend.SpecialBattle.Kind.LEGEND) "#FFD54F" else if (special != null) "#FF8A80" else "#A8C8F8"))
            gravity   = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).also { it.bottomMargin = (6 * dp).toInt() }
        }

        // V onCreateView fragmentu uprav onCaught takto:
        val battleView = PokemonBattleView(ctx, null, isShiny, special, trainer).also { arenaView = it }.apply {
            // 3D aréna vyplní celou výšku nad herním plátnem (docs/adr/0038)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
            // V onCreateView fragmentu uprav onCaught:
            onCaught = onCaught@{
                if (trainer != null) { view?.postDelayed({ safeClose() }, 400); return@onCaught }
                val prefs = ctx.getSharedPreferences("GamePrefs", Context.MODE_PRIVATE)

                // Tady je ten trik: pokud v prefs JE force encounter,
                // pošleme "starter_bush", jinak pošleme "wild"
                val isFromQuestBush = prefs.contains("FORCE_ENCOUNTER_ID")
                val source = if (isFromQuestBush) "starter_bush" else "wild"

                // Zavoláme manažer (Ujisti se, že v MakromonMapActivity je questManager public)
                (activity as? MakromonMapActivity)?.let { mapActivity ->
                    mapActivity.questManager.onMakromonCaught(source)
                }

                // Odstraníme příznak až POTÉ, co jsme ho použili
                prefs.edit().remove("FORCE_ENCOUNTER_ID").apply()

                (requireActivity() as? cz.uhk.macroflow.common.MainActivity)?.updateMakromonVisibility()

                view?.postDelayed({ safeClose() }, 2000)
            }
        }

        val closeBtn = TextView(ctx).apply {
            text      = "✕  Zavřít"
            textSize  = 13f
            typeface  = androidx.core.content.res.ResourcesCompat.getFont(ctx, R.font.jersey_15)
            setTextColor(Color.parseColor("#C9AE84"))
            gravity   = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).also { it.topMargin = (8 * dp).toInt(); it.bottomMargin = (resources.displayMetrics.heightPixels * 0.22f).toInt() }
            setOnClickListener { safeClose() }
        }

        // Nadpis leží na obloze arény (pod stavovým řádkem), aréna sahá až nahoru
        val arenaFrame = FrameLayout(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
        }
        battleView.layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        titleTv.layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP)
            .also { it.topMargin = (44 * dp).toInt() }
        titleTv.textSize = 16f
        titleTv.setShadowLayer(4f, 0f, 1.5f, Color.parseColor("#CC000000"))
        arenaFrame.addView(battleView)
        arenaFrame.addView(titleTv)
        battleContent.addView(arenaFrame)
        battleContent.addView(closeBtn)
        root.addView(battleContent)

        // ── INTRO podle lokace: Hory mají vlastní (kameny a hory), jinde křoví ──
        val biome = runCatching {
            BiomeType.valueOf(gamePrefs.getString("LAST_BIOME", BiomeType.TOWN.name) ?: BiomeType.TOWN.name)
        }.getOrDefault(BiomeType.TOWN)
        val introOverlay = if (trainer != null) buildTrainerIntro(ctx, dp, battleContent, trainer) else when (biome) {
            BiomeType.MOUNTAINS -> buildMountainIntro(ctx, dp, battleContent)
            BiomeType.CAVE_OPEN, BiomeType.CAVE_MAZE -> buildCaveIntro(ctx, dp, battleContent)
            BiomeType.WATER, BiomeType.LAKE, BiomeType.MISTY_LAKE -> buildWaterIntro(ctx, dp, battleContent)
            BiomeType.FOREST -> buildForestIntro(ctx, dp, battleContent)
            else -> cz.uhk.macroflow.pokemon.encounter.LocationIntros.forBiome(biome.name)?.let { buildKitIntro(ctx, dp, battleContent, it) }
                ?: buildIntroOverlay(ctx, dp, battleContent, biome)
        }
        root.addView(introOverlay)

        // Zvuk: hudba lokace se ztiší a zazní nástup souboje
        cz.uhk.macroflow.pokemon.audio.GameAudio.duck(true)
        cz.uhk.macroflow.pokemon.audio.GameAudio.sfx(ctx, cz.uhk.macroflow.pokemon.audio.GameAudio.Sfx.BATTLE_START)

        return root
    }

    // ─────────────────────────────────────────────────────────────────────────
    // ŘÍZENÍ INTRA: přeskočení klepnutím, úklid po zavření
    // ─────────────────────────────────────────────────────────────────────────

    private val introHandler = Handler(Looper.getMainLooper())
    private val introAnimators = mutableListOf<Animator>()
    /** Intro už skončilo nebo bylo přeskočeno – další fáze se nespouštějí. */
    private var introDone = false
    private var revealStarted = false
    private var waitedForArena = false
    /** Pohled souboje – intro se ptá, jestli je 3D aréna hotová. */
    private var arenaView: PokemonBattleView? = null

    private fun <T : Animator> T.tracked(): T { introAnimators += this; return this }

    override fun onDestroyView() {
        cz.uhk.macroflow.pokemon.audio.GameAudio.duck(false)       // hudba lokace zase naplno
        // Dřív zpožděná volání a animace dobíhaly i po zavření souboje
        introHandler.removeCallbacksAndMessages(null)
        introAnimators.toList().forEach { it.cancel() }
        introAnimators.clear()
        arenaView?.forfeitIfRanked()
        arenaView?.onArenaReady = null; arenaView = null
        super.onDestroyView()
    }

    /** Pixel art bez rozmazání při zvětšení. */
    private fun ImageView.crisp() {
        (drawable as? android.graphics.drawable.BitmapDrawable)?.apply { isFilterBitmap = false; setAntiAlias(false) }
    }

    /**
     * Společné odhalení souboje: záblesk (bílý, v Horách písečný, u shiny zlatý) + případně déšť hvězd.
     */
    private fun revealBattle(
        ctx: Context, overlay: FrameLayout, battleContent: View,
        screenW: Float, screenH: Float, dp: Float,
        baseFlash: Int = Color.argb(235, 255, 255, 255)
    ) {
        if (revealStarted) return
        // Aréna se ještě dopočítává → intro chvíli počká na posledním snímku (nejvýš 2,5 s),
        // aby po záblesku nebylo vidět prázdné pozadí (docs/adr/0048)
        val bv = arenaView
        if (bv != null && !bv.arenaReady && !waitedForArena) {
            waitedForArena = true
            var fired = false
            val go = { if (!fired) { fired = true; revealBattle(ctx, overlay, battleContent, screenW, screenH, dp, baseFlash) } }
            bv.onArenaReady = { introHandler.post { go() } }
            introHandler.postDelayed({ go() }, 2500)
            return
        }
        revealStarted = true

        val flashColor = if (isShiny) Color.argb(240, 255, 214, 102) else baseFlash
        if (isShiny) spawnStarBurst(ctx, (overlay.parent as? FrameLayout) ?: overlay, screenW / 2f, screenH * 0.38f, dp)

        // Záblesk jako samostatná vrstva NAVRCHU. Dřív se animovalo pozadí overlaye, jenže to
        // celé zakrýval přechod – záblesk nebyl vidět a intro na konci jen naráz zmizelo.
        val flash = View(ctx).apply {
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
            setBackgroundColor(flashColor)
            alpha = 0f
        }
        overlay.addView(flash)

        val flashIn = ObjectAnimator.ofFloat(flash, "alpha", 0f, 1f).apply { duration = if (isShiny) 180 else 110 }
        flashIn.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(a: Animator) {
                // Na vrcholu záblesku vyměnit scénu za souboj
                overlay.getChildAt(0)?.visibility = View.INVISIBLE
                overlay.setBackgroundColor(Color.TRANSPARENT)
                battleContent.alpha = 1f
            }
        })
        val flashOut = ObjectAnimator.ofFloat(flash, "alpha", 1f, 0f).apply {
            duration = if (isShiny) 650 else 380
            interpolator = DecelerateInterpolator()
        }
        AnimatorSet().apply {
            playSequentially(flashIn, flashOut)
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(a: Animator) { overlay.visibility = View.GONE }
            })
            tracked()
            start()
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // ARÉNA: pruhy se jmény a „VS“ (docs/adr/0076)
    // ─────────────────────────────────────────────────────────────────────────

    private fun buildTrainerIntro(ctx: Context, dp: Float, battleContent: View, trainer: cz.uhk.macroflow.pokemon.trainer.Trainer): FrameLayout {
        val font = runCatching { androidx.core.content.res.ResourcesCompat.getFont(ctx, R.font.jersey_15) }.getOrNull()
        val overlay = FrameLayout(ctx).apply {
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
            setBackgroundColor(Color.BLACK)
        }
        val stage = FrameLayout(ctx).apply {
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        }
        overlay.addView(stage)
        val ghost = trainer.kind == cz.uhk.macroflow.pokemon.trainer.Trainer.Kind.GHOST
        fun band(text: String, sub: String, color: Int, top: Boolean) = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(color)
            // pruh přesahuje displej o 40 dp na každou stranu → texty odsazené dovnitř, na střed
            setPadding((64 * dp).toInt(), 0, (64 * dp).toInt(), 0)
            rotation = -6f
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, (120 * dp).toInt(),
                if (top) Gravity.TOP else Gravity.BOTTOM).also {
                it.leftMargin = (-40 * dp).toInt(); it.rightMargin = (-40 * dp).toInt()
                if (top) it.topMargin = (150 * dp).toInt() else it.bottomMargin = (190 * dp).toInt()
            }
            addView(TextView(ctx).apply { this.text = sub; textSize = 15f; typeface = font; gravity = Gravity.CENTER
                setTextColor(Color.parseColor("#CCFEFAE0")); letterSpacing = 0.15f })
            // dlouhé jméno se zmenší, aby se vešlo celé
            addView(TextView(ctx).apply {
                this.text = text; typeface = font; gravity = Gravity.CENTER; maxLines = 1
                setTextColor(Color.parseColor("#FEFAE0"))
                setShadowLayer(0.01f, 3 * dp, 3 * dp, Color.parseColor("#66000000"))
                setAutoSizeTextTypeUniformWithConfiguration(18, 40, 1, android.util.TypedValue.COMPLEX_UNIT_SP)
            }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, (52 * dp).toInt()))
        }
        val enemyBand = band(trainer.battleName, if (ghost) "DUCH TRENÉRA" else "TRENÉR",
            Color.parseColor(if (ghost) "#4B3F72" else "#8E2F23"), top = true)
        val meBand = band("TY", "TVŮJ TÝM", Color.parseColor("#3D5A1E"), top = false)
        val vs = TextView(ctx).apply {
            text = "VS"; textSize = 96f; typeface = font; gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#E9B072")); setShadowLayer(0f, 5 * dp, 5 * dp, Color.parseColor("#BC6C25"))
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER)
                .also { it.bottomMargin = (20 * dp).toInt() }
            scaleX = 0f; scaleY = 0f
        }
        stage.addView(enemyBand); stage.addView(meBand); stage.addView(vs)

        overlay.post {
            val w = overlay.width.toFloat(); val h = overlay.height.toFloat()
            enemyBand.translationX = -w * 1.2f
            meBand.translationX = w * 1.2f
            fun finish() {
                if (introDone) return
                introDone = true
                revealBattle(ctx, overlay, battleContent, w, h, dp, baseFlash = Color.argb(235, 255, 236, 200))
            }
            val inEnemy = ObjectAnimator.ofFloat(enemyBand, "translationX", -w * 1.2f, 0f).apply { duration = 420; interpolator = DecelerateInterpolator(2f) }
            val inMe = ObjectAnimator.ofFloat(meBand, "translationX", w * 1.2f, 0f).apply { duration = 420; interpolator = DecelerateInterpolator(2f) }
            val pop = AnimatorSet().apply {
                playTogether(ObjectAnimator.ofFloat(vs, "scaleX", 0f, 1.25f, 1f), ObjectAnimator.ofFloat(vs, "scaleY", 0f, 1.25f, 1f))
                duration = 380; interpolator = OvershootInterpolator(2.5f)
            }
            AnimatorSet().apply {
                play(inEnemy).with(inMe)
                play(pop).after(inEnemy)
                addListener(object : AnimatorListenerAdapter() {
                    override fun onAnimationEnd(a: Animator) { introHandler.postDelayed({ finish() }, 900) }
                })
                tracked()
                start()
            }
            overlay.setOnClickListener { finish() }
        }
        return overlay
    }

    // ─────────────────────────────────────────────────────────────────────────
    // HORY: kameny a hory (pixel art z MountainScene)
    // ─────────────────────────────────────────────────────────────────────────

    private fun buildMountainIntro(ctx: Context, dp: Float, battleContent: View): FrameLayout {
        val overlay = FrameLayout(ctx).apply {
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
            setBackgroundColor(Color.BLACK)
        }
        val scene = cz.uhk.macroflow.pokemon.encounter.MountainEncounterView(ctx).apply {
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        }
        overlay.addView(scene)
        scene.onReveal = {
            introDone = true
            revealBattle(ctx, overlay, battleContent, overlay.width.toFloat(), overlay.height.toFloat(), dp,
                baseFlash = Color.argb(235, 255, 236, 200))
        }
        overlay.setOnClickListener { if (!introDone) scene.skip() }
        introHandler.postDelayed({ scene.start() }, 120)
        return overlay
    }

    // ─────────────────────────────────────────────────────────────────────────
    // JESKYNĚ: tma, netopýři a zářící oči (pixel art z CaveEncounterScene)
    // ─────────────────────────────────────────────────────────────────────────

    private fun buildCaveIntro(ctx: Context, dp: Float, battleContent: View): FrameLayout {
        val overlay = FrameLayout(ctx).apply {
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
            setBackgroundColor(Color.BLACK)
        }
        val scene = cz.uhk.macroflow.pokemon.cave.CaveEncounterView(ctx).apply {
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        }
        overlay.addView(scene)
        scene.onReveal = {
            introDone = true
            // studený záblesk krystalového světla
            revealBattle(ctx, overlay, battleContent, overlay.width.toFloat(), overlay.height.toFloat(), dp,
                baseFlash = Color.argb(235, 200, 236, 255))
        }
        overlay.setOnClickListener { if (!introDone) scene.skip() }
        introHandler.postDelayed({ scene.start() }, 120)
        return overlay
    }

    // ─────────────────────────────────────────────────────────────────────────
    // VODA: soumrak, splávek, stín pod hladinou a vodní sloup (docs/adr/0030)
    // ─────────────────────────────────────────────────────────────────────────

    private fun buildWaterIntro(ctx: Context, dp: Float, battleContent: View): FrameLayout {
        val overlay = FrameLayout(ctx).apply {
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
            setBackgroundColor(Color.BLACK)
        }
        val scene = cz.uhk.macroflow.pokemon.encounter.PixelEncounterView(
            ctx,
            factory = { w, h -> cz.uhk.macroflow.pokemon.encounter.WaterScene(w, h) },
            revealAt = cz.uhk.macroflow.pokemon.encounter.WaterIntro.REVEAL_AT,
            end = cz.uhk.macroflow.pokemon.encounter.WaterIntro.END,
            skipTo = cz.uhk.macroflow.pokemon.encounter.WaterIntro.PULL_UNDER
        ).apply {
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        }
        overlay.addView(scene)
        scene.onReveal = {
            introDone = true
            // chladný záblesk vodní tříště
            revealBattle(ctx, overlay, battleContent, overlay.width.toFloat(), overlay.height.toFloat(), dp,
                baseFlash = Color.argb(235, 214, 244, 255))
        }
        overlay.setOnClickListener { if (!introDone) scene.skip() }
        introHandler.postDelayed({ scene.start() }, 120)
        return overlay
    }

    // ─────────────────────────────────────────────────────────────────────────
    // HVOZD: soumrak v lese, oči v keři, rozlet listí a ptáci (docs/adr/0036)
    // ─────────────────────────────────────────────────────────────────────────

    private fun buildForestIntro(ctx: Context, dp: Float, battleContent: View): FrameLayout {
        val overlay = FrameLayout(ctx).apply {
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
            setBackgroundColor(Color.BLACK)
        }
        val scene = cz.uhk.macroflow.pokemon.encounter.PixelEncounterView(
            ctx,
            factory = { w, h -> cz.uhk.macroflow.pokemon.encounter.ForestScene(w, h) },
            revealAt = cz.uhk.macroflow.pokemon.encounter.ForestIntro.REVEAL_AT,
            end = cz.uhk.macroflow.pokemon.encounter.ForestIntro.END,
            skipTo = cz.uhk.macroflow.pokemon.encounter.ForestIntro.SHAKE_START
        ).apply {
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        }
        overlay.addView(scene)
        scene.onReveal = {
            introDone = true
            // teplý záblesk světla mezi stromy
            revealBattle(ctx, overlay, battleContent, overlay.width.toFloat(), overlay.height.toFloat(), dp,
                baseFlash = Color.argb(235, 236, 250, 200))
        }
        overlay.setOnClickListener { if (!introDone) scene.skip() }
        introHandler.postDelayed({ scene.start() }, 120)
        return overlay
    }

    // ─────────────────────────────────────────────────────────────────────────
    // OSTATNÍ LOKACE: vlastní pixelové intro z encounter/LocationIntros (patra Věže, průsmyk, doly …)
    // ─────────────────────────────────────────────────────────────────────────

    private fun buildKitIntro(ctx: Context, dp: Float, battleContent: View, intro: cz.uhk.macroflow.pokemon.encounter.LocationIntro): FrameLayout {
        val overlay = FrameLayout(ctx).apply {
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
            setBackgroundColor(Color.BLACK)
        }
        // Intro je přiblížený výřez skutečné mapy lokace (1 px scény = 1 px mapy)
        val bmp = android.graphics.BitmapFactory.decodeResource(resources,
            resources.getIdentifier(intro.map, "drawable", ctx.packageName), android.graphics.BitmapFactory.Options().apply { inScaled = false })
        val px = IntArray(bmp.width * bmp.height).also { bmp.getPixels(it, 0, bmp.width, 0, 0, bmp.width, bmp.height) }
        val map = cz.uhk.macroflow.pokemon.encounter.Img(bmp.width, bmp.height, px)
        val scene = cz.uhk.macroflow.pokemon.encounter.PixelEncounterView(ctx, factory = { w, h -> intro.make(map, w, h) },
            revealAt = intro.revealAt, end = intro.end, skipTo = intro.skipTo, targetWidth = intro.targetWidth).apply {
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        }
        overlay.addView(scene)
        scene.onReveal = {
            introDone = true
            revealBattle(ctx, overlay, battleContent, overlay.width.toFloat(), overlay.height.toFloat(), dp, baseFlash = intro.flash)
        }
        overlay.setOnClickListener { if (!introDone) scene.skip() }
        introHandler.postDelayed({ scene.start() }, 120)
        return overlay
    }

    // ─────────────────────────────────────────────────────────────────────────
    // KŘOVÍ (louka, město)
    // ─────────────────────────────────────────────────────────────────────────

    private fun buildIntroOverlay(
        ctx: Context,
        dp: Float,
        battleContent: View,
        biome: BiomeType
    ): FrameLayout {

        val bushLeftRes  = ctx.resources.getIdentifier("bush",  "drawable", ctx.packageName)
        val bushRightRes = ctx.resources.getIdentifier("bush1", "drawable", ctx.packageName)
        val leafRes      = ctx.resources.getIdentifier("leaf",  "drawable", ctx.packageName)

        val overlay = FrameLayout(ctx).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(Color.BLACK)
        }

        // Vše, co má pod zábleskem zmizet, je v jednom kontejneru (revealBattle skryje první dítě)
        val stage = FrameLayout(ctx).apply {
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        }
        overlay.addView(stage)

        val gradientView = View(ctx).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            alpha = 0f
        }
        stage.addView(gradientView)

        val bushLeft = ImageView(ctx).apply {
            if (bushLeftRes != 0) setImageResource(bushLeftRes)
            scaleType    = ImageView.ScaleType.FIT_XY
            layoutParams = FrameLayout.LayoutParams(1, 1)
            crisp()
        }
        val bushRight = ImageView(ctx).apply {
            if (bushRightRes != 0) setImageResource(bushRightRes)
            else if (bushLeftRes != 0) setImageResource(bushLeftRes)
            scaleType    = ImageView.ScaleType.FIT_XY
            scaleX       = -1f
            layoutParams = FrameLayout.LayoutParams(1, 1)
            crisp()
        }

        // Listy nad křovím
        val leafContainer = FrameLayout(ctx).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }

        stage.addView(bushLeft)
        stage.addView(bushRight)
        stage.addView(leafContainer)

        overlay.post {
            val screenW = overlay.width.toFloat()
            val screenH = overlay.height.toFloat()

            // Barva pozadí podle lokace (voda modrá, jinak les)
            val (inner, outer) = if (biome == BiomeType.WATER)
                Color.argb(255, 18, 52, 92) to Color.argb(255, 4, 12, 30)
            else Color.argb(255, 25, 55, 15) to Color.argb(255, 8, 18, 3)
            gradientView.background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(inner, outer)).apply {
                gradientType   = GradientDrawable.RADIAL_GRADIENT
                gradientRadius = screenW * 0.85f
            }

            // Keř je čtvercový pixel art – dřív se roztahoval na 80 % × 50 % obrazovky a deformoval
            val bushSize = (screenW * 0.80f).toInt()
            val bushTopMargin = (screenH * 0.92f).toInt() - bushSize

            (bushLeft.layoutParams as FrameLayout.LayoutParams).apply {
                width = bushSize; height = bushSize
                gravity    = Gravity.NO_GRAVITY
                leftMargin = -(bushSize / 10)
                topMargin  = bushTopMargin
            }
            bushLeft.requestLayout()

            (bushRight.layoutParams as FrameLayout.LayoutParams).apply {
                width = bushSize; height = bushSize
                gravity    = Gravity.NO_GRAVITY
                leftMargin = (screenW - bushSize + bushSize / 10).toInt()
                topMargin  = bushTopMargin
            }
            bushRight.requestLayout()
            overlay.requestLayout()

            // Klepnutím intro přeskočíš: křoví rychle uhne a hned je záblesk
            overlay.setOnClickListener {
                if (introDone) return@setOnClickListener
                introDone = true
                introAnimators.toList().forEach { it.cancel() }
                gradientView.alpha = 1f
                bushLeft.animate().translationX(-screenW).setDuration(160).start()
                bushRight.animate().translationX(screenW).setDuration(160).start()
                revealBattle(ctx, overlay, battleContent, screenW, screenH, dp)
            }

            introHandler.postDelayed({
                runIntroSequence(
                    ctx           = ctx,
                    overlay       = overlay,
                    battleContent = battleContent,
                    gradientView  = gradientView,
                    bushLeft      = bushLeft,
                    bushRight     = bushRight,
                    leafContainer = leafContainer,
                    leafRes       = leafRes,
                    screenW       = screenW,
                    screenH       = screenH,
                    bushTopMargin = bushTopMargin.toFloat(),
                    bushH         = bushSize.toFloat(),
                    dp            = dp
                )
            }, 120)
        }

        return overlay
    }

    private fun runIntroSequence(
        ctx: Context,
        overlay: FrameLayout,
        battleContent: View,
        gradientView: View,
        bushLeft: ImageView,
        bushRight: ImageView,
        leafContainer: FrameLayout,
        leafRes: Int,
        screenW: Float,
        screenH: Float,
        bushTopMargin: Float,
        bushH: Float,
        dp: Float
    ) {
        if (introDone) return

        // ── FÁZE 1: Černá → Gradient ──
        val fadeInGradient = ObjectAnimator.ofFloat(gradientView, "alpha", 0f, 1f).apply { duration = 400 }.tracked()

        fadeInGradient.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                if (introDone) return

                // ── FÁZE 2: Wiggle křoví ──
                introHandler.postDelayed({
                    if (introDone) return@postDelayed
                    val wiggleSet = AnimatorSet().apply {
                        playTogether(
                            ObjectAnimator.ofFloat(bushLeft, "rotation", 0f, -5f, 4f, -3f, 2f, 0f).apply {
                                duration = 550; interpolator = LinearInterpolator()
                            },
                            ObjectAnimator.ofFloat(bushLeft, "translationY", 0f, -14f * dp, 7f * dp, -4f * dp, 0f).apply {
                                duration = 550; interpolator = AccelerateDecelerateInterpolator()
                            },
                            ObjectAnimator.ofFloat(bushRight, "rotation", 0f, 4f, -5f, 3f, -2f, 0f).apply {
                                duration = 550; interpolator = LinearInterpolator()
                            },
                            ObjectAnimator.ofFloat(bushRight, "translationY", 0f, -10f * dp, 12f * dp, -3f * dp, 0f).apply {
                                duration = 550; interpolator = AccelerateDecelerateInterpolator()
                            }
                        )
                    }.tracked()

                    wiggleSet.addListener(object : AnimatorListenerAdapter() {
                        override fun onAnimationEnd(animation: Animator) {
                            if (introDone) return

                            // ── FÁZE 3: Křoví odletí + listy ──
                            spawnLeafParticles(ctx, leafContainer, leafRes, screenW * 0.50f, bushTopMargin + bushH * 0.25f, screenW, dp)

                            val flySet = AnimatorSet().apply {
                                playTogether(
                                    ObjectAnimator.ofFloat(bushLeft, "translationX", 0f, -(screenW * 0.90f))
                                        .apply { duration = 420; interpolator = AccelerateInterpolator(2f) },
                                    ObjectAnimator.ofFloat(bushRight, "translationX", 0f, screenW * 0.90f)
                                        .apply { duration = 420; interpolator = AccelerateInterpolator(2f) }
                                )
                            }.tracked()

                            flySet.addListener(object : AnimatorListenerAdapter() {
                                override fun onAnimationEnd(animation: Animator) {
                                    if (introDone) return
                                    // ── FÁZE 4: záblesk a souboj ──
                                    introDone = true
                                    revealBattle(ctx, overlay, battleContent, screenW, screenH, dp)
                                }
                            })
                            flySet.start()
                        }
                    })
                    wiggleSet.start()
                }, 120)
            }
        })

        introHandler.postDelayed({ if (!introDone) fadeInGradient.start() }, 200)
    }

    // ─────────────────────────────────────────────────────────────────────────
    // LEAF PARTICLES
    // ─────────────────────────────────────────────────────────────────────────

    private fun spawnLeafParticles(
        ctx: Context,
        container: FrameLayout,
        leafRes: Int,
        originX: Float,
        originY: Float,
        screenW: Float,
        dp: Float
    ) {
        repeat(14) { i ->
            introHandler.postDelayed({
                if (container.isAttachedToWindow) {
                    spawnSingleLeaf(ctx, container, leafRes, originX, originY, screenW, dp)
                }
            }, i * 45L)
        }
    }

    private fun spawnSingleLeaf(
        ctx: Context,
        container: FrameLayout,
        leafRes: Int,
        originX: Float,
        originY: Float,
        screenW: Float,
        dp: Float
    ) {
        val leafSizeDp = 32f + Random.nextFloat() * 20f
        val leafSize   = (leafSizeDp * dp).toInt()

        // ── OPRAVA: pozice přes leftMargin/topMargin, ne x/y ─────────────────
        // leaf.x a leaf.y jsou zkratky za translationX/Y relativně k layout pozici.
        // FrameLayout umísťuje view na (0,0), takže nastavení leaf.x = originX
        // ve skutečnosti nastavovalo translationX – animace ho pak přepsala od 0f
        // a list skončil v rohu. Správně: absolutní pozice = leftMargin + topMargin,
        // translationX/Y pak přidávají relativní pohyb na vrchol té pozice.
        val spawnX = (originX - leafSize / 2f + (Random.nextFloat() - 0.5f) * 60f * dp).toInt()
        val spawnY = (originY - leafSize / 2f + (Random.nextFloat() - 0.5f) * 30f * dp).toInt()

        val leaf = ImageView(ctx).apply {
            if (leafRes != 0) setImageResource(leafRes)
            crisp()
            layoutParams = FrameLayout.LayoutParams(leafSize, leafSize).apply {
                leftMargin = spawnX
                topMargin  = spawnY
            }
            alpha    = 0f
            rotation = Random.nextFloat() * 360f
        }
        container.addView(leaf)

        // Směr letu: primárně nahoru a do stran
        val angleDeg = -90.0 + Random.nextDouble(-70.0, 70.0)
        val angleRad = Math.toRadians(angleDeg)
        val dist     = (120f + Random.nextFloat() * 220f) * dp

        val dx = cos(angleRad).toFloat() * dist
        val dy = sin(angleRad).toFloat() * dist

        val duration = 700L + Random.nextLong(0L, 500L)

        AnimatorSet().apply {
            playTogether(
                ObjectAnimator.ofFloat(leaf, "alpha", 0f, 1f, 0.85f, 0f).apply {
                    this.duration = duration
                },
                ObjectAnimator.ofFloat(leaf, "translationX", 0f, dx).apply {
                    this.duration = duration
                    interpolator  = DecelerateInterpolator(1.8f)
                },
                ObjectAnimator.ofFloat(leaf, "translationY", 0f, dy).apply {
                    this.duration = duration
                    interpolator  = DecelerateInterpolator(1.5f)
                },
                ObjectAnimator.ofFloat(
                    leaf, "rotation",
                    leaf.rotation,
                    leaf.rotation + (if (Random.nextBoolean()) 200f else -200f) + Random.nextFloat() * 80f
                ).apply {
                    this.duration = duration
                    interpolator  = LinearInterpolator()
                },
                ObjectAnimator.ofFloat(leaf, "scaleX", 1f, 0.2f).apply { this.duration = duration },
                ObjectAnimator.ofFloat(leaf, "scaleY", 1f, 0.2f).apply { this.duration = duration }
            )
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(a: Animator) {
                    container.removeView(leaf)
                }
            })
            start()
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // SHINY: DÉŠŤ HVĚZD PŘI ODHALENÍ
    // ─────────────────────────────────────────────────────────────────────────

    private fun spawnStarBurst(ctx: Context, container: FrameLayout, cx: Float, cy: Float, dp: Float) {
        val colors = intArrayOf(Color.parseColor("#FFD54F"), Color.parseColor("#FFF3C4"), Color.WHITE)
        repeat(26) { i ->
            val star = TextView(ctx).apply {
                text = if (i % 3 == 0) "✦" else "✧"
                setTextColor(colors[i % colors.size])
                textSize = 14f + Random.nextFloat() * 18f
                setShadowLayer(8f * dp, 0f, 0f, Color.parseColor("#FFC107"))
                layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT)
                    .apply { leftMargin = cx.toInt(); topMargin = cy.toInt() }
                alpha = 0f
            }
            container.addView(star)
            val a = Math.toRadians(i * (360.0 / 26) + Random.nextDouble(-6.0, 6.0))
            val dist = (110f + Random.nextFloat() * 170f) * dp
            val dur = 900L + Random.nextLong(0L, 500L)
            AnimatorSet().apply {
                playTogether(
                    ObjectAnimator.ofFloat(star, "alpha", 0f, 1f, 1f, 0f).apply { duration = dur },
                    ObjectAnimator.ofFloat(star, "translationX", 0f, cos(a).toFloat() * dist).apply { duration = dur; interpolator = DecelerateInterpolator(2f) },
                    ObjectAnimator.ofFloat(star, "translationY", 0f, sin(a).toFloat() * dist).apply { duration = dur; interpolator = DecelerateInterpolator(2f) },
                    ObjectAnimator.ofFloat(star, "rotation", 0f, if (i % 2 == 0) 270f else -270f).apply { duration = dur },
                    ObjectAnimator.ofFloat(star, "scaleX", 0.3f, 1.3f, 0.6f).apply { duration = dur },
                    ObjectAnimator.ofFloat(star, "scaleY", 0.3f, 1.3f, 0.6f).apply { duration = dur }
                )
                startDelay = (i % 4) * 40L
                addListener(object : AnimatorListenerAdapter() {
                    override fun onAnimationEnd(a: Animator) { container.removeView(star) }
                })
                start()
            }
        }
    }

    // ─────────────────────────────────────────────────────────────────────────

    private fun safeClose() {
        if (isClosing) return
        isClosing = true
        if (isAdded && !isRemoving) parentFragmentManager.popBackStack()
    }
}