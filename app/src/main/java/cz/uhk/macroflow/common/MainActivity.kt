package cz.uhk.macroflow.common

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.addCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.navigation.NavigationView
import cz.uhk.macroflow.R
import cz.uhk.macroflow.achievements.AchievementEngine
import cz.uhk.macroflow.achievements.AchievementUnlockQueue
import cz.uhk.macroflow.achievements.AchievementsFragment
import cz.uhk.macroflow.dashboard.DashboardFragment
import cz.uhk.macroflow.data.AppDatabase
import cz.uhk.macroflow.data.FirebaseRepository
import cz.uhk.macroflow.history.HistoryFragment
import cz.uhk.macroflow.nutrition.SnackFragment
import cz.uhk.macroflow.pokemon.InventoryFragment
import cz.uhk.macroflow.pokemon.MakrodexFragment
import cz.uhk.macroflow.pokemon.MakromonMapActivity
import cz.uhk.macroflow.profile.ProfileFragment
import cz.uhk.macroflow.training.PlanFragment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    // ── Drawer ────────────────────────────────────────────────────────
    private lateinit var drawerLayout: DrawerLayout
    private lateinit var navigationView: NavigationView

    // ── FAB long-press stav ───────────────────────────────────────────
    // isLongPressTriggered zabraňuje tomu, aby se po long-pressu spustil i onClick
    private var isLongPressTriggered = false
    private var holdRunnable: Runnable? = null

    // ── Kroky (cache pro UI, živá data jsou v CompanionForegroundService) ──
    private var currentStepsForUI = 0

    // ── Controllers ───────────────────────────────────────────────────
    // Každý controller zapouzdřuje jednu logickou oblast a drží si vlastní stav

    /** Řídí zobrazení, načítání spritu a animaci Pokémona na spodní liště */
    private lateinit var makromonBarController: MakromonBarController

    /** Řídí fialový částicový efekt kolem FAB (Ghost Plate / Lure) */
    private lateinit var lureSmokeController: LureSmokeController

    /** Řídí denní XP odměnu a real-time přidávání XP aktivnímu Pokémonovi */
    private lateinit var makromonXpController: MakromonXpController

    companion object {
        private const val REQ_NOTIFICATION_PERMISSION = 100
        private const val KEY_RESUME_SESSION = "resume_session"
        private var peekedInProcess = false
    }

    // ═══════════════════════════════════════════════════════════════════
    // LIFECYCLE
    // ═══════════════════════════════════════════════════════════════════

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        cz.uhk.macroflow.pokemon.skills.ui.GameToast.init(application)
        // odezva na stisk karet a tlačítek na všech obrazovkách i v panelech (docs/adr/0199)
        supportFragmentManager.registerFragmentLifecycleCallbacks(object : androidx.fragment.app.FragmentManager.FragmentLifecycleCallbacks() {
            override fun onFragmentViewCreated(fm: androidx.fragment.app.FragmentManager, f: Fragment, v: android.view.View, savedInstanceState: Bundle?) {
                v.post { PressFeedback.attach(v) }
                // obsah, který se dočte z databáze, přibude později
                v.postDelayed({ if (f.isAdded) PressFeedback.attach(v) }, 900)
            }
        }, true)
        setContentView(R.layout.activity_main)
        hideStatusBar()
        // Debug: ukázka všech vzhledů oznámení (adb … --es debug_toasts WOOD|GOLD|PAPER|STEEL|ALERT|APP|UNDO), docs/adr/0198
        if (cz.uhk.macroflow.BuildConfig.DEBUG) intent.getStringExtra("debug_toasts")?.let { which ->
            val GT = cz.uhk.macroflow.pokemon.skills.ui.GameToast
            window.decorView.postDelayed({
                when (which) {
                    "WOOD" -> GT.show(this, cz.uhk.macroflow.pokemon.skills.ui.GameToast.Kind.XP, "+15 XP", "Ignar", 0.4f)
                    "GOLD" -> GT.say(this, "🏆 Úspěch odemčen: První rekord")
                    "PAPER" -> GT.say(this, "🍽️ Kuřecí prsa (150 g)\n248 kcal přidáno", skin = cz.uhk.macroflow.pokemon.skills.ui.GameToast.Skin.PAPER)
                    "STEEL" -> GT.say(this, "Píšeš v librách – uloží se v kg", cz.uhk.macroflow.pokemon.skills.ui.GameToast.Kind.INFO, skin = cz.uhk.macroflow.pokemon.skills.ui.GameToast.Skin.STEEL)
                    "ALERT" -> GT.say(this, "Produkt 8594 se nepodařilo dohledat", skin = cz.uhk.macroflow.pokemon.skills.ui.GameToast.Skin.PAPER)
                    "APP" -> GT.say(this, "Ukázková data vložena.", skin = cz.uhk.macroflow.pokemon.skills.ui.GameToast.Skin.APP)
                    "UNDO" -> GT.say(this, "🗑️ Série smazána\nTlak na rovné lavici", cz.uhk.macroflow.pokemon.skills.ui.GameToast.Kind.OK,
                        "ZPĚT" to { GT.say(this, "Vráceno", skin = cz.uhk.macroflow.pokemon.skills.ui.GameToast.Skin.STEEL) }, skin = cz.uhk.macroflow.pokemon.skills.ui.GameToast.Skin.STEEL)
                }
            }, 2500)
        }
        // Debug: přechod do Makrosvěta (adb … --ez debug_portal true)
        if (cz.uhk.macroflow.BuildConfig.DEBUG && intent.getBooleanExtra("debug_portal", false))
            window.decorView.postDelayed({ if (!isFinishing) openMakromonBattle() }, 1500)
        // Debug: detail cviku (adb … --es debug_exercise skull_crusher)
        if (cz.uhk.macroflow.BuildConfig.DEBUG) intent.getStringExtra("debug_exercise")?.let { id ->
            window.decorView.postDelayed({
                if (!isFinishing) cz.uhk.macroflow.training.atlas.ExerciseDetailSheet.show(supportFragmentManager, id)
            }, 1200)
        }

        // ── Inicializace controllerů ──────────────────────────────────
        // Musí být hned po setContentView, aby měly přístup k views
        val ivMakromon = findViewById<ImageView>(R.id.ivDiglettBottomBar)
        makromonBarController = MakromonBarController(this, ivMakromon, lifecycleScope)
        lureSmokeController  = LureSmokeController(this)
        makromonXpController  = MakromonXpController(this, lifecycleScope)

        // ── Notifikační kanály (musí být před startem service) ────────
        MakroflowNotifications.createChannels(this)

        // ── Cloud sync při startu (pojistka pro offline změny) ────────
        // Nejdřív převod starých zápisů strojů na celkovou váhu (docs/adr/0141), ať se nahraje už převedené
        lifecycleScope.launch(Dispatchers.IO) {
            runCatching { cz.uhk.macroflow.training.log.WorkoutRepository.upgradeMachineWeights(applicationContext) }
            runCatching { cz.uhk.macroflow.nutrition.EnergyRepair.run(applicationContext) }   // docs/adr/0167
            if (FirebaseRepository.isLoggedIn) {
                try {
                    FirebaseRepository.syncLocalDataToCloud(applicationContext)
                } catch (e: Exception) { e.printStackTrace() }
            }
        }

        // ── Views ─────────────────────────────────────────────────────
        drawerLayout   = findViewById(R.id.drawerLayout)
        navigationView = findViewById(R.id.navigationView)
        val bottomNav     = findViewById<BottomNavigationView>(R.id.bottomNavigation)
        val fabHome       = findViewById<FloatingActionButton>(R.id.fabHome)
        val btnOpenDrawer = findViewById<ImageButton>(R.id.btnOpenDrawer)
        mainTopBar = findViewById(R.id.topBar)

        bottomNav.itemActiveIndicatorColor = null

        // ── Výchozí fragment ──────────────────────────────────────────
        AppSettings.loadGymSetup(this)
        if (savedInstanceState == null) replaceFragment(DashboardFragment())
        // Debug: rovnou obrazovka pro audit vzhledu (adb … --es debug_screen plan|snack|history|profile|appsettings|
        // settings|achievements|pokedex|inventory|trainer|report|summary|session), docs/adr/0199
        if (cz.uhk.macroflow.BuildConfig.DEBUG && savedInstanceState == null) intent.getStringExtra("debug_screen")?.let { s ->
            when (s) {
                "plan" -> replaceFragment(PlanFragment())
                "snack" -> replaceFragment(SnackFragment())
                "history" -> replaceFragment(HistoryFragment())
                "profile" -> replaceFragment(ProfileFragment())
                "appsettings" -> replaceFragment(AppSettingsFragment())
                "settings" -> replaceFragment(SettingsFragment())
                "achievements" -> replaceFragment(AchievementsFragment())
                "pokedex" -> replaceFragment(MakrodexFragment())
                "inventory" -> replaceFragment(InventoryFragment())
                "trainer" -> replaceFragment(cz.uhk.macroflow.training.TrainerFragment())
                "report" -> window.decorView.postDelayed({ showReportSetupDialog() }, 800)
                // trénink s cviky z deníku – graf síly u cviku (docs/adr/0204)
                "session" -> window.decorView.postDelayed({
                    cz.uhk.macroflow.training.log.WorkoutSessionSheet.showCustom(supportFragmentManager, "Zkušební trénink",
                        listOf("deadlift", "bench_press", "back_squat"))
                }, 800)
                // shrnutí posledního tréninku s „Příště“ (docs/adr/0201)
                "summary" -> lifecycleScope.launch {
                    val d = withContext(kotlinx.coroutines.Dispatchers.IO) {
                        cz.uhk.macroflow.data.AppDatabase.getDatabase(this@MainActivity).workoutDao().getAllSync().maxOfOrNull { it.date }
                    } ?: java.time.LocalDate.now().toString()
                    cz.uhk.macroflow.training.log.WorkoutSummarySheet.show(supportFragmentManager, "Poslední trénink", "", date = d)
                }
            }
        }
        resumeSession = savedInstanceState?.getBundle(KEY_RESUME_SESSION)

        // ── Úvod pro testery při prvním spuštění (docs/adr/0136) – ukáže se v onResume ─────
        testerIntroForced = cz.uhk.macroflow.BuildConfig.DEBUG && intent.getBooleanExtra("debug_tester_intro", false)
        // Debug: vykukující Makromon hned (adb … --ez debug_peek true)
        if (cz.uhk.macroflow.BuildConfig.DEBUG && intent.getBooleanExtra("debug_peek", false)) { peekedInProcess = false; forcePeek = true }

        // ── Notifikace pauzy: „Upravit“ / klepnutí → rozdělaný trénink (docs/adr/0186) ─
        if (cz.uhk.macroflow.BuildConfig.DEBUG) intent.getIntExtra("debug_rest_left", -1).takeIf { it >= 0 }
            ?.let { cz.uhk.macroflow.training.rest.RestTimer.debugSeed(this, it * 1000L) }
        handleRestIntent(intent)

        // ── Oprávnění + naplánování notifikací ────────────────────────
        // Při prvním spuštění až po úvodu (docs/adr/0191): dřív vyskočily dva systémové dotazy dřív, než
        // člověk vůbec věděl, co je to za aplikaci. Úvod pak zavolá [onTesterIntroClosed].
        if (!TesterIntro.shouldShow(this)) requestPermissionsAndSchedule()

        // ── Pokemon bar (po prvním layoutu, aby měly views rozměry) ──
        window.decorView.post { updateMakromonVisibility() }

        // ── Kroky — načteme ranní stav z DB do RAM ────────────────────
        loadTodayStepsFromDb()

        // ── Foreground service pro krokoměr a notifikaci ─────────────
        val serviceIntent = Intent(this, CompanionForegroundService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent)
        } else {
            startService(serviceIntent)
        }

        // ── Back press — zavře drawer místo navigace zpět ─────────────
        onBackPressedDispatcher.addCallback(this) {
            val current = supportFragmentManager.findFragmentById(R.id.nav_host_fragment)
            if (drawerLayout.isDrawerOpen(GravityCompat.END)) {
                drawerLayout.closeDrawer(GravityCompat.END)
            } else if (current != null && current !is DashboardFragment && supportFragmentManager.backStackEntryCount == 0) {
                // Zpět z jiné obrazovky (Profil, Plán, Nastavení…) vede na Přehled dne, ne ven z aplikace (docs/adr/0191)
                replaceFragment(DashboardFragment())
            } else {
                // dočasně vypnout, předat dál a zase zapnout – jinak by po prvním „zpět“ (např. z Tréninku)
                // už zpět nezavíralo otevřené boční menu
                isEnabled = false
                onBackPressedDispatcher.onBackPressed()
                isEnabled = true
            }
        }

        setupFabListeners(fabHome, bottomNav)
        setupBottomNav(bottomNav)
        setupDrawerNav(btnOpenDrawer)

        checkAchievementsDelayed()
        runItemSpawner()
        updateMakromonVisibility()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleRestIntent(intent)
    }

    /** Z notifikace pauzy: otevře rozdělaný trénink, u „Upravit“ rovnou zápis další série s minulou váhou. */
    private fun handleRestIntent(i: Intent?) {
        // widget Rychlé přidání (docs/adr/0187)
        if (i?.getBooleanExtra(cz.uhk.macroflow.widget.QuickAddWidgetProvider.EXTRA_QUICK_ADD, false) == true) {
            i.removeExtra(cz.uhk.macroflow.widget.QuickAddWidgetProvider.EXTRA_QUICK_ADD)
            window.decorView.postDelayed({
                if (!isFinishing && !isDestroyed && !supportFragmentManager.isStateSaved)
                    cz.uhk.macroflow.nutrition.QuickFoodSheet.show(supportFragmentManager)
            }, 350)
            return
        }
        // dlaždice „Začít trénink“ (docs/adr/0187): rozdělaný trénink, jinak Plán s dnešním tréninkem
        if (i?.getBooleanExtra(cz.uhk.macroflow.tiles.WorkoutTileService.EXTRA_START_TRAINING, false) == true) {
            i.removeExtra(cz.uhk.macroflow.tiles.WorkoutTileService.EXTRA_START_TRAINING)
            val args = cz.uhk.macroflow.training.rest.RestTimer.sessionArgs(this)
                ?.takeIf { cz.uhk.macroflow.training.rest.RestTimer.status(this, overShownMs = cz.uhk.macroflow.training.rest.RestCore.ACTIVE_WINDOW_MS) != cz.uhk.macroflow.training.rest.RestStatus.None }
            window.decorView.postDelayed({
                if (isFinishing || isDestroyed || supportFragmentManager.isStateSaved) return@postDelayed
                if (args != null) cz.uhk.macroflow.training.log.WorkoutSessionSheet.openFromRest(supportFragmentManager, args, false)
                else if (cz.uhk.macroflow.training.log.WorkoutSessionSheet.findIn(supportFragmentManager) == null) {
                    replaceFragment(cz.uhk.macroflow.training.PlanFragment.autoStart())
                    findViewById<BottomNavigationView>(R.id.bottomNavigation)?.menu?.findItem(R.id.nav_plan)?.isChecked = true
                }
            }, 450)
            return
        }
        if (i?.getBooleanExtra(cz.uhk.macroflow.training.rest.RestNotifier.EXTRA_OPEN_SESSION, false) != true) return
        val edit = i.getBooleanExtra(cz.uhk.macroflow.training.rest.RestNotifier.EXTRA_EDIT_LAST, false)
        i.removeExtra(cz.uhk.macroflow.training.rest.RestNotifier.EXTRA_OPEN_SESSION)
        val args = cz.uhk.macroflow.training.rest.RestTimer.sessionArgs(this)
        resumeSession = null
        window.decorView.postDelayed({
            if (!isFinishing && !isDestroyed)
                cz.uhk.macroflow.training.log.WorkoutSessionSheet.openFromRest(supportFragmentManager, args, edit)
        }, 450)
    }

    /** Debug: úvod pro testery i když už byl viděn (adb … --ez debug_tester_intro true). */
    private var testerIntroForced = false

    override fun onResume() {
        super.onResume()
        runCatching { cz.uhk.macroflow.training.rest.RestTimer.refresh(applicationContext) }
        // týdenní výzva party (docs/adr/0173): body se nahrají nejvýš jednou za 20 min
        lifecycleScope.launch(kotlinx.coroutines.Dispatchers.IO) { runCatching { cz.uhk.macroflow.pokemon.party.PartySync.sync(applicationContext) } }
        // nové roadmapy útoků (docs/adr/0176): jednou srovná sady útoků chycených Makromonů
        lifecycleScope.launch(kotlinx.coroutines.Dispatchers.IO) { runCatching { cz.uhk.macroflow.pokemon.evolution.MovesetMigration.runOnce(applicationContext) } }
        // Úvod až v onResume: při prvním spuštění se současně ptá na oprávnění k notifikacím a při změně konfigurace
        // se aktivita znovu vytvoří – z onCreate se dialog někdy neukázal vůbec (stav už byl uložený).
        if (TesterIntro.shouldShow(this) || testerIntroForced) window.decorView.postDelayed({
            if (!isFinishing && !isDestroyed && lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)) {
                testerIntroForced = false
                TesterIntro.show(supportFragmentManager)
            }
        }, 700)
        if (cz.uhk.macroflow.pokemon.PortalTransitionView.pendingExitReveal) {
            cz.uhk.macroflow.pokemon.PortalTransitionView.pendingExitReveal = false
            cz.uhk.macroflow.pokemon.PortalTransitionView.reveal(window.decorView as android.view.ViewGroup, exit = true)
            // zpět z Makrosvěta: rozdělaný trénink znovu na obrazovku, ne Dashboard pod ním
            resumeSession?.let { args ->
                resumeSession = null
                window.decorView.postDelayed({
                    if (!isFinishing && !isDestroyed) cz.uhk.macroflow.training.log.WorkoutSessionSheet.reopen(supportFragmentManager, args)
                }, 350)
            }
        }
        // Refresh Pokémona (mohl se změnit zatímco jsme byli v jiné aktivitě)
        updateMakromonVisibility()
        schedulePeek()
        // Denní XP — controller si hlídá aby se nedalo vícekrát za den
        makromonXpController.awardDailyXp()
        // Zkontrolujeme zda je Ghost Plate stále aktivní
        runItemSpawner()
        // Větvený vývoj Spirry podle toho, co s ní děláš (docs/adr/0031)
        checkSpirraEvolution()
        // Hodinky: kdyz je v aplikaci neco noveho (trenink, spanek), stahne se to samo, nejvys jednou za 10 minut
        val hubApp = applicationContext
        Thread { runCatching { cz.uhk.macroflow.wearable.WearableHub.runIfStale(hubApp, 10 * 60_000L) } }.start()
        runCatching { cz.uhk.macroflow.wearable.WearableSyncWorker.schedule(hubApp) }
    }

    /** Větvený vývoj Spirry: od levelu 12 do cesty, kterou splnila první (docs/adr/0031, 0055). */
    private fun checkSpirraEvolution() {
        cz.uhk.macroflow.pokemon.evolution.SpirraEvolutionFlow.check(this) { updateMakromonVisibility() }
    }

    override fun onStop() {
        super.onStop()
        // Widget Makra: po odchodu z aplikace ukáže aktuální stav (jídlo, cíle, check-in)
        cz.uhk.macroflow.widget.MacroWidget.refresh(this)
        cz.uhk.macroflow.widget.WaterWidget.refresh(this)
        cz.uhk.macroflow.widget.TrainingWidget.refresh(this)
        cz.uhk.macroflow.widget.PartnerWidget.refresh(this)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideStatusBar()
    }


    override fun onDestroy() {
        super.onDestroy()
        // Zastavíme animaci Pokémona aby nedošlo k memory leaku
        makromonBarController.stop()
        // Zastavíme částicový efekt a vyčistíme overlay
        lureSmokeController.stop()
    }

    // ═══════════════════════════════════════════════════════════════════
    // VEŘEJNÉ METODY (volané z fragmentů)
    // ═══════════════════════════════════════════════════════════════════

    /**
     * Načte dnešní počet kroků z Room DB do RAM cache.
     * Volají to fragmenty, které potřebují aktuální hodnotu synchronně.
     */
    fun loadTodayStepsFromDb() {
        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        lifecycleScope.launch(Dispatchers.IO) {
            val db = AppDatabase.getDatabase(this@MainActivity)
            val entity = db.stepsDao().getStepsForDateSync(todayStr)
            withContext(Dispatchers.Main) {
                currentStepsForUI = entity?.count ?: 0
            }
        }
    }

    /** Vrátí počet dnešních kroků z RAM cache (bez DB dotazu) */
    fun getTodayStepsCount(): Int = currentStepsForUI

    /**
     * Přidá XP aktivnímu Pokémonovi v reálném čase.
     * Volají fragmenty přes: (activity as? MainActivity)?.addXpToActivePokemonRealTime(xp)
     */
    fun addXpToActiveMakromonRealTime(xpAmount: Int, reason: String? = null) {
        makromonXpController.addXpRealTime(xpAmount, reason)
    }

    /**
     * Refreshne vizuál Pokémona na spodní liště.
     * Volají fragmenty po změně aktivního Pokémona (nasazení, evoluce, shiny).
     */
    fun updateMakromonVisibility() {
        makromonBarController.refresh()
    }

    /**
     * Zkontroluje/spustí/zastaví Ghost Plate efekt podle aktuálního stavu prefs.
     * Volají fragmenty po aktivaci/deaktivaci Ghost Plate v inventáři.
     */
    fun runItemSpawner() {
        lureSmokeController.runIfActive()
    }

    /**
     * Zastaví Ghost Plate efekt okamžitě.
     * Volá se při navigaci pryč z Dashboardu nebo otevření souboje.
     */
    fun stopLureSmoke() {
        lureSmokeController.stop()
    }

    /**
     * Otevře mapu Pokémon soubojů jako novou aktivitu.
     * Spouští se long-pressem na FAB (2 sekundy).
     */
    fun openMakromonBattle() {
        if (portal != null) return   // přechod už běží
        lureSmokeController.stop()
        MakrosvetGate.markEntered(this)
        // rozdělaný trénink si zapamatovat – po návratu z Makrosvěta se otevře znovu (docs/adr/0181)
        resumeSession = cz.uhk.macroflow.training.log.WorkoutSessionSheet.findIn(supportFragmentManager)?.arguments?.let { Bundle(it) }
        val root = window.decorView as android.view.ViewGroup
        portal = cz.uhk.macroflow.pokemon.PortalTransitionView.cover(root) {
            startActivity(Intent(this, MakromonMapActivity::class.java).putExtra(MakromonMapActivity.EXTRA_PORTAL, true))
            overridePendingTransition(0, 0)
            // overlay drží, dokud mapa nepřekreslí obrazovku; pak pryč, ať po návratu nezavazí
            root.postDelayed({ portal?.let { root.removeView(it) }; portal = null }, 700)
        }
    }

    private var portal: cz.uhk.macroflow.pokemon.PortalTransitionView? = null

    /** Vykukování nejvýš jednou za spuštění aplikace (proces). */
    private val peekedThisLaunch get() = peekedInProcess

    /** Argumenty tréninku, který byl otevřený při skoku do Makrosvěta (přežije i znovuvytvoření aktivity). */
    private var resumeSession: Bundle? = null

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        resumeSession?.let { outState.putBundle(KEY_RESUME_SESSION, it) }
    }

    /**
     * Přidá fragment do nav_host_fragment s fade animací.
     * Při odchodu z Dashboardu zastaví Ghost Plate efekt.
     */
    /**
     * Horní lišta (účet, přidat jídlo) plave nad obsahem – při posouvání dolů se schová, při posunu
     * nahoru nebo u horního okraje se vrátí, ať nepřekrývá čísla v kartách (docs/adr/0160).
     */
    private fun hookTopBarScroll(root: View) {
        val bar = mainTopBar ?: return
        bar.animate().cancel(); bar.alpha = 1f; bar.translationY = 0f; bar.visibility = View.VISIBLE
        fun show(visible: Boolean) {
            val shown = bar.tag != "hidden"
            if (visible == shown) return
            bar.tag = if (visible) null else "hidden"
            bar.animate().alpha(if (visible) 1f else 0f).translationY(if (visible) 0f else -bar.height.toFloat() / 2)
                .setDuration(180).withStartAction { if (visible) bar.visibility = View.VISIBLE }
                .withEndAction { if (!visible) bar.visibility = View.INVISIBLE }.start()
        }
        val slop = (8 * resources.displayMetrics.density)
        fun onScroll(y: Int, dy: Int) = when {
            y < slop * 4 -> show(true)
            dy > slop -> show(false)
            dy < -slop -> show(true)
            else -> Unit
        }
        fun find(v: View): View? {
            if (v is androidx.core.widget.NestedScrollView || v is androidx.recyclerview.widget.RecyclerView) return v
            if (v is android.view.ViewGroup) for (i in 0 until v.childCount) find(v.getChildAt(i))?.let { return it }
            return null
        }
        when (val s = find(root)) {
            is androidx.core.widget.NestedScrollView -> s.setOnScrollChangeListener(
                androidx.core.widget.NestedScrollView.OnScrollChangeListener { _, _, y, _, oldY -> onScroll(y, y - oldY) })
            is androidx.recyclerview.widget.RecyclerView -> s.addOnScrollListener(object : androidx.recyclerview.widget.RecyclerView.OnScrollListener() {
                override fun onScrolled(rv: androidx.recyclerview.widget.RecyclerView, dx: Int, dy: Int) = onScroll(rv.computeVerticalScrollOffset(), dy)
            })
        }
        bar.tag = null
    }

    /**
     * Horní lišta aktivity, zachycená v onCreate dřív, než se vloží fragment. Trenér s kamerou má vlastní
     * `topBar` (ConstraintLayout) a findViewById vracel jeho – pád ClassCastException při otevření Trenéra.
     */
    private var mainTopBar: android.widget.LinearLayout? = null

    /** Rozložení horní lišty: [home] = hlavní stránka (velké „Přidat jídlo“ pod účtem). */
    private fun layoutTopBar(home: Boolean) {
        val bar = mainTopBar ?: return
        val quick = findViewById<View>(R.id.btnQuickFood)
        val account = findViewById<View>(R.id.btnOpenDrawer)
        val d = resources.displayMetrics.density
        fun px(v: Int) = (v * d).toInt()
        bar.removeAllViews()
        bar.orientation = if (home) android.widget.LinearLayout.VERTICAL else android.widget.LinearLayout.HORIZONTAL
        bar.gravity = android.view.Gravity.END
        val size = if (home) 60 else 44
        quick.setPadding(px(if (home) 14 else 10), px(if (home) 14 else 10), px(if (home) 14 else 10), px(if (home) 14 else 10))
        val qp = android.widget.LinearLayout.LayoutParams(px(size), px(size)).apply {
            if (home) topMargin = px(10) else marginEnd = px(8)
        }
        val ap = android.widget.LinearLayout.LayoutParams(px(44), px(44)).apply { if (home) gravity = android.view.Gravity.END }
        if (home) { bar.addView(account, ap); bar.addView(quick, qp) }
        else { bar.addView(quick, qp); bar.addView(account, ap) }
    }

    fun replaceFragment(fragment: Fragment) {
        // Ghost Plate efekt patří jen k Dashboardu
        if (fragment !is DashboardFragment) lureSmokeController.stop()

        supportFragmentManager.beginTransaction()
            .setCustomAnimations(R.anim.page_enter, R.anim.page_exit)
            .replace(R.id.nav_host_fragment, fragment)
            .commit()
        syncBottomNav(fragment)
    }

    /**
     * Spodní lišta ukazuje, kde uživatel je. Dashboard a obrazovky z bočního menu (Nastavení, Úspěchy,
     * Makrodex …) nemají záložku → označí se prázdné místo pod tlačítkem domů. Dřív zůstávala označená
     * předchozí záložka (po startu PLÁN) a klepnutí na ni nic neudělalo – výběr stejné položky se nehlásí.
     * isChecked listener nespouští, takže tu nevzniká smyčka.
     */
    private fun syncBottomNav(fragment: Fragment) {
        val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNavigation) ?: return
        val id = when (fragment) {
            is PlanFragment -> R.id.nav_plan
            is SnackFragment -> R.id.nav_snack
            is HistoryFragment -> R.id.nav_history
            is ProfileFragment -> R.id.nav_profile
            else -> R.id.nav_placeholder
        }
        if (bottomNav.selectedItemId != id) bottomNav.menu.findItem(id)?.isChecked = true
        animateBottomNav(bottomNav, id)
    }

    /** Vybraná ikona nahoru a větší, ostatní zpět (prázdné místo = všechny zpět). */
    private fun animateBottomNav(bottomNav: BottomNavigationView, selectedId: Int) {
        for (i in 0 until bottomNav.menu.size()) {
            val menuItem = bottomNav.menu.getItem(i)
            val itemView = bottomNav.findViewById<View>(menuItem.itemId) ?: continue
            val isSelected = menuItem.itemId == selectedId && selectedId != R.id.nav_placeholder
            itemView.animate()
                .scaleX(if (isSelected) 1.1f else 1.0f)
                .scaleY(if (isSelected) 1.1f else 1.0f)
                .translationY(if (isSelected) -(4.dp) else 0f)
                .setDuration(if (isSelected) 250 else 200)
                .start()
        }
    }

    /**
     * Spustí kontrolu achievementů s volitelným zpožděním.
     * Zpoždění zajistí, že DB operace (uložení dat) proběhnou dřív než check.
     */
    fun checkAchievementsDelayed(delayMs: Long = 1500L) {
        Handler(Looper.getMainLooper()).postDelayed({
            // Při prvním spuštění nejdřív úvod, oslava „Vítej v Makroflow!“ až po něm (docs/adr/0191)
            if (TesterIntro.shouldShow(this)) { achievementsAfterIntro = true; return@postDelayed }
            lifecycleScope.launch {
                val db = AppDatabase.getDatabase(this@MainActivity)
                val newlyUnlocked = withContext(Dispatchers.IO) {
                    AchievementEngine.checkAll(this@MainActivity)
                }
                if (newlyUnlocked.isNotEmpty()) {
                    AchievementUnlockQueue.enqueue(this@MainActivity, newlyUnlocked)
                }
            }
        }, delayMs)
    }

    /** Smaže všechny achievementy z lokální DB (debug funkce) */
    fun resetAchievements() {
        lifecycleScope.launch(Dispatchers.IO) {
            AppDatabase.getDatabase(this@MainActivity).achievementDao().deleteAll()
        }
    }

    /** Probudí CompanionForegroundService aby překreslila sticky notifikaci */
    fun refreshStickyNotification() {
        startService(Intent(this, CompanionForegroundService::class.java))
    }

    /** Otevře pravý drawer a aktualizuje hlavičku s aktuálními user daty */
    fun openDrawer() {
        updateDrawerHeader()
        drawerLayout.openDrawer(GravityCompat.END)
    }

    // ═══════════════════════════════════════════════════════════════════
    // PRIVÁTNÍ SETUP METODY
    // ═══════════════════════════════════════════════════════════════════

    /**
     * Nastaví click a touch listenery pro FAB tlačítko.
     * Krátký klik → Dashboard, Long press (2s) → Pokemon souboj.
     */
    private fun setupFabListeners(
        fabHome: FloatingActionButton,
        bottomNav: BottomNavigationView
    ) {
        // Krátký klik — jen pokud neproběhl long press
        fabHome.setOnClickListener {
            if (!isLongPressTriggered) {
                replaceFragment(DashboardFragment())   // lištu srovná syncBottomNav
            }
        }

        // Podržení = portál do Makrosvěta s vlastní animací (docs/adr/0183); krátké klepnutí dál = Dashboard.
        // Kroužek se ukáže až po chvilce, ať krátké klepnutí nebliká.
        fabHome.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    isLongPressTriggered = false
                    v.animate().scaleX(0.9f).scaleY(0.9f).setDuration(150).start()
                    if (MakrosvetGate.gameEnabled(this)) {
                        holdRunnable = Runnable { holdRunnable = null; startPortalHold(v) }
                        v.postDelayed(holdRunnable!!, 140L)
                    }
                }
                MotionEvent.ACTION_MOVE -> {
                    val slop = 3 * android.view.ViewConfiguration.get(this).scaledTouchSlop
                    if (event.x < -slop || event.y < -slop || event.x > v.width + slop || event.y > v.height + slop) cancelPortalHold(v)
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    holdRunnable?.let { v.removeCallbacks(it); holdRunnable = null }
                    if (holdView?.completed == true) isLongPressTriggered = true
                    cancelPortalHold(v)
                    if (!isLongPressTriggered) v.animate().scaleX(1.0f).scaleY(1.0f).setDuration(150).start()
                }
            }
            false // false = event propadne do onClickListeneru
        }
    }

    private var holdView: PortalHoldView? = null

    private fun startPortalHold(fab: View) {
        val root = window.decorView as ViewGroup
        val loc = IntArray(2); fab.getLocationInWindow(loc)
        val r = fab.width / 2f
        val holds = MakrosvetGate.holds(this)
        val sprite = MakrosvetGate.peekerSprite(this, (r * 1.25f).toInt().coerceAtLeast(8))
        holdView = PortalHoldView(this, loc[0] + r, loc[1] + fab.height / 2f, r, sprite, hint = holds < MakrosvetGate.HINT_HOLDS).apply {
            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            elevation = 50f
            onComplete = {
                isLongPressTriggered = true
                MakrosvetGate.countHold(this@MainActivity)
                fab.animate().scaleX(1.0f).scaleY(1.0f).setDuration(100).start()
                openMakromonBattle()
            }
        }
        root.addView(holdView)
    }

    private fun cancelPortalHold(fab: View) {
        holdRunnable?.let { fab.removeCallbacks(it); holdRunnable = null }
        holdView?.let { if (!it.completed) it.cancel() }
        holdView = null
    }

    // ── Vykukující Makromon (docs/adr/0183) ───────────────────────────────────

    private var lastTouchAt = 0L
    private var forcePeek = false
    private val peekCheck = Runnable { maybePeek() }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        lastTouchAt = android.os.SystemClock.uptimeMillis()
        return super.dispatchTouchEvent(ev)
    }

    private fun schedulePeek() {
        if (peekedThisLaunch) return
        window.decorView.removeCallbacks(peekCheck)
        window.decorView.postDelayed(peekCheck, MakrosvetGate.PEEK_IDLE_MS)
    }

    /** Jen na Dashboardu, bez otevřeného okna, po chvilce klidu; jednou za spuštění a podle [MakrosvetGate.shouldPeek]. */
    private fun maybePeek() {
        if (isFinishing || isDestroyed || peekedThisLaunch || portal != null) return
        if (!lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)) return
        val idle = android.os.SystemClock.uptimeMillis() - lastTouchAt
        if (idle < MakrosvetGate.PEEK_IDLE_MS) { window.decorView.postDelayed(peekCheck, MakrosvetGate.PEEK_IDLE_MS - idle); return }
        val onDashboard = supportFragmentManager.findFragmentById(R.id.nav_host_fragment) is DashboardFragment
        val dialogOpen = supportFragmentManager.fragments.any { it is androidx.fragment.app.DialogFragment } ||
            drawerLayout.isDrawerOpen(GravityCompat.END)
        if (!onDashboard || dialogOpen || !(forcePeek || MakrosvetGate.shouldPeek(this))) return
        val fab = findViewById<FloatingActionButton>(R.id.fabHome) ?: return
        if (!fab.isShown) return
        val loc = IntArray(2); fab.getLocationInWindow(loc)
        val r = fab.width / 2f
        val sprite = MakrosvetGate.peekerSprite(this, (r * 2.6f).toInt()) ?: return
        val fabRect = android.graphics.RectF(loc[0].toFloat(), loc[1].toFloat(), loc[0] + fab.width.toFloat(), loc[1] + fab.height.toFloat())
        val corner = fab.shapeAppearanceModel.topLeftCornerSize.getCornerSize(android.graphics.RectF(0f, 0f, fab.width.toFloat(), fab.height.toFloat()))
        peekedInProcess = true
        MakrosvetGate.markPeeked(this)
        val root = window.decorView as ViewGroup
        root.addView(MakromonPeekView(this, loc[0] + r, loc[1] + fab.height / 2f, r, sprite, fabRect, corner).apply {
            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            elevation = 40f
        })
    }

    /**
     * Nastaví listener pro spodní navigační lištu.
     * Při výběru položky animuje ikonu nahoru a ostatní vrátí na místo.
     */
    private fun setupBottomNav(bottomNav: BottomNavigationView) {
        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_plan    -> replaceFragment(PlanFragment())
                R.id.nav_snack   -> replaceFragment(SnackFragment())
                R.id.nav_history -> replaceFragment(HistoryFragment())
                R.id.nav_profile -> replaceFragment(ProfileFragment())
            }

            bottomNav.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            true
        }
        // pojistka: klepnutí na už označenou záložku, když je na obrazovce něco jiného (např. otevřené z menu)
        bottomNav.setOnItemReselectedListener { item ->
            val cur = supportFragmentManager.findFragmentById(R.id.nav_host_fragment)
            when (item.itemId) {
                R.id.nav_plan    -> if (cur !is PlanFragment) replaceFragment(PlanFragment())
                R.id.nav_snack   -> if (cur !is SnackFragment) replaceFragment(SnackFragment())
                R.id.nav_history -> if (cur !is HistoryFragment) replaceFragment(HistoryFragment())
                R.id.nav_profile -> if (cur !is ProfileFragment) replaceFragment(ProfileFragment())
            }
        }
    }

    /**
     * Nastaví tlačítko pro otevření draweru a listener pro položky v draweru.
     */
    private fun setupDrawerNav(btnOpenDrawer: ImageButton) {
        btnOpenDrawer.setOnClickListener { openDrawer() }
        findViewById<View>(R.id.btnQuickFood).setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            cz.uhk.macroflow.nutrition.QuickFoodSheet.show(supportFragmentManager)
        }
        // Na hlavní stránce velké tlačítko pod účtem, jinde malé vedle něj (docs/adr/0155)
        supportFragmentManager.registerFragmentLifecycleCallbacks(object : androidx.fragment.app.FragmentManager.FragmentLifecycleCallbacks() {
            override fun onFragmentResumed(fm: androidx.fragment.app.FragmentManager, f: androidx.fragment.app.Fragment) {
                if (f.id == R.id.nav_host_fragment) {
                    layoutTopBar(f is DashboardFragment)
                    f.view?.let { hookTopBarScroll(it) }
                }
            }
        }, false)
        // Vývojářské nástroje a mazání úspěchů jen v debug buildu
        navigationView.menu.setGroupVisible(R.id.groupDebug, cz.uhk.macroflow.BuildConfig.DEBUG)

        navigationView.setNavigationItemSelectedListener { item ->
            drawerLayout.closeDrawer(GravityCompat.END)

            when (item.itemId) {
                // ── Sbírka ────────────────────────────────────────────
                R.id.nav_pokedex       -> replaceFragment(MakrodexFragment())
                R.id.nav_inventory     -> replaceFragment(InventoryFragment())
                R.id.nav_generate_report -> showReportSetupDialog()

                // ── Profil & Nastavení ────────────────────────────────
                R.id.drawerProfile -> replaceFragment(ProfileFragment())
                R.id.drawerAppSettings   -> replaceFragment(AppSettingsFragment())
                R.id.drawerSettings      -> replaceFragment(SettingsFragment())
                R.id.drawerAchievements  -> replaceFragment(AchievementsFragment())

                // ── Debug ─────────────────────────────────────────────
                R.id.drawerResetAchievements -> {
                    lifecycleScope.launch(Dispatchers.IO) {
                        AppDatabase.getDatabase(this@MainActivity).achievementDao().deleteAll()
                        withContext(Dispatchers.Main) {
                            cz.uhk.macroflow.pokemon.skills.ui.GameToast.say(this@MainActivity, "Achievementy byly smazány", skin = cz.uhk.macroflow.pokemon.skills.ui.GameToast.Skin.APP)
                        }
                    }
                }
                R.id.drawerDisclaimer -> AboutInfo.show(this)

                // ── Účet ──────────────────────────────────────────────
                R.id.drawerSignOut -> handleSignOut()
            }
            true
        }
    }

    /**
     * Zpracuje odhlášení nebo přihlášení.
     * Pokud uživatel není prokazatelně přihlášen (Firebase lag), jen přesměruje na Login.
     * Pokud je přihlášen: sync → signOut → vyčištění DB a prefs → Login.
     */
    private fun handleSignOut() {
        val user = FirebaseRepository.currentUser

        if (user == null) {
            // Firebase ještě nenačetl uživatele — bezpečně přesměrujeme bez mazání dat
            startActivity(Intent(this, LoginActivity::class.java))
            return
        }

        lifecycleScope.launch(Dispatchers.IO) {
            val db = AppDatabase.getDatabase(this@MainActivity)

            // Sync před odhlášením (aby se neuvedla data)
            if (FirebaseRepository.isLoggedIn) {
                try { FirebaseRepository.syncLocalDataToCloud(applicationContext) }
                catch (e: Exception) { e.printStackTrace() }
                FirebaseRepository.signOut()
            }

            // Zastavení animací (musí být na Main)
            withContext(Dispatchers.Main) {
                makromonBarController.hide()
                lureSmokeController.stop()
            }

            // Totální vyčištění lokálních dat
            db.stepsDao().deleteAll()
            db.clearAllTables()

            // Vymazání všech SharedPreferences
            listOf("GamePrefs", "UserPrefs", "TrainingPrefs", "QuestPrefs").forEach { name ->
                getSharedPreferences(name, MODE_PRIVATE).edit().clear().apply()
            }

            // Návrat na Login s vyčištěným zásobníkem aktivit
            withContext(Dispatchers.Main) {
                startActivity(
                    Intent(this@MainActivity, LoginActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    }
                )
                finish()
            }
        }
    }

    /**
     * Aktualizuje hlavičku draweru podle stavu přihlášení.
     * Zobrazí jméno, email, iniciály a online/offline indikátor.
     */
    private fun updateDrawerHeader() {
        val header     = navigationView.getHeaderView(0)
        val tvName     = header.findViewById<TextView>(R.id.tvDrawerName)
        val tvEmail    = header.findViewById<TextView>(R.id.tvDrawerEmail)
        val tvInitials = header.findViewById<TextView>(R.id.tvAvatarInitials)
        val btnLogin   = header.findViewById<View>(R.id.btnDrawerLogin)
        val dotOnline  = header.findViewById<View>(R.id.viewOnlineDot)
        val signOutItem = navigationView.menu.findItem(R.id.drawerSignOut)

        val user = FirebaseRepository.currentUser

        if (user != null) {
            val name = user.displayName ?: "Sportovec"
            tvName.text     = name
            tvEmail.text    = user.email ?: ""
            tvInitials.text = name.firstOrNull()?.uppercase() ?: "S"
            btnLogin.visibility  = View.GONE
            dotOnline.visibility = View.VISIBLE
            signOutItem?.title   = "Odhlásit se"
        } else {
            tvName.text     = "Sportovec"
            tvEmail.text    = "Offline režim"
            tvInitials.text = "?"
            btnLogin.visibility  = View.VISIBLE
            dotOnline.visibility = View.GONE
            signOutItem?.title   = "Přihlásit se"
        }

        btnLogin.setOnClickListener {
            drawerLayout.closeDrawer(GravityCompat.END)
            startActivity(Intent(this, LoginActivity::class.java))
        }
    }

    /**
     * Zobrazí dialog pro generování PDF reportu.
     * Uživatel zadá název, report se vygeneruje a nabídne ke sdílení.
     */
    private fun showReportSetupDialog() {
        val dp = resources.displayMetrics.density
        val input = android.widget.EditText(this).apply {
            hint = "Název reportu, např. Sam – prosinec"
            setTextColor(getColor(R.color.brand_dark))
            setHintTextColor(getColor(R.color.brand_dark_alpha40))
        }
        val box = android.widget.FrameLayout(this).apply {
            setPadding((24 * dp).toInt(), (4 * dp).toInt(), (24 * dp).toInt(), 0)
            addView(input)
        }

        com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
            .setTitle("PDF report pro trenéra")
            .setMessage("Vytvoří PDF s tvým plánem a historií, které můžeš poslat trenérovi.")
            .setView(box)
            .setPositiveButton("Vytvořit a sdílet") { _, _ ->
                val name = input.text.toString().ifEmpty { "Report Makroflow" }
                lifecycleScope.launch {
                    val pdfUri = ReportGenerator.generatePdfReport(this@MainActivity, name)
                    if (pdfUri != null) sharePdfReport(pdfUri)
                    else cz.uhk.macroflow.pokemon.skills.ui.GameToast.say(this@MainActivity, "Chyba při vytváření PDF!", skin = cz.uhk.macroflow.pokemon.skills.ui.GameToast.Skin.APP)
                }
            }
            .setNegativeButton("Zrušit", null)
            .show()
    }

    /** Otevře share sheet pro odeslání PDF souboru */
    private fun sharePdfReport(uri: android.net.Uri) {
        startActivity(
            Intent.createChooser(
                Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    putExtra(Intent.EXTRA_SUBJECT, "Makroflow – tréninkový report")
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                },
                "Odeslat PDF trenérovi přes..."
            )
        )
    }

    /**
     * Požádá o potřebná oprávnění a naplánuje notifikace.
     * Na Android 13+ (Tiramisu) žádá o POST_NOTIFICATIONS + ACTIVITY_RECOGNITION.
     * Na Android 10+ jen ACTIVITY_RECOGNITION.
     * Na starších verzích rovnou naplánuje notifikace.
     */
    /** Kontrola úspěchů čeká, až se zavře úvod. */
    private var achievementsAfterIntro = false

    /** Úvod pro testery se zavřel – teď je čas zeptat se na oprávnění a ukázat odemčené úspěchy. */
    fun onTesterIntroClosed() {
        requestPermissionsAndSchedule()
        if (achievementsAfterIntro) { achievementsAfterIntro = false; checkAchievementsDelayed(600L) }
    }

    private fun requestPermissionsAndSchedule() {
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                val perms = mutableListOf(Manifest.permission.POST_NOTIFICATIONS)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    perms.add(Manifest.permission.ACTIVITY_RECOGNITION)
                }
                requestPermissions(perms.toTypedArray(), REQ_NOTIFICATION_PERMISSION)
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> {
                requestPermissions(
                    arrayOf(Manifest.permission.ACTIVITY_RECOGNITION),
                    REQ_NOTIFICATION_PERMISSION
                )
            }
            else -> MakroflowNotifications.scheduleAll(this)
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQ_NOTIFICATION_PERMISSION) {
            MakroflowNotifications.scheduleAll(this)
        }
    }

    /**
     * Skryje status bar pro immersive full-screen zážitek.
     * Na Android 11+ používá WindowInsetsController, na starších systemUiVisibility.
     */
    private fun hideStatusBar() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.insetsController?.let {
                it.hide(WindowInsets.Type.statusBars())
                it.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = (
                    View.SYSTEM_UI_FLAG_FULLSCREEN or
                            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                            View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                            View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    )
        }
    }

    // Extension property pro převod Int dp na Float px
    val Int.dp: Float
        get() = this * resources.displayMetrics.density
}