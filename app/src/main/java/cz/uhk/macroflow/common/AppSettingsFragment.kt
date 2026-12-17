package cz.uhk.macroflow.common

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.textfield.TextInputEditText
import cz.uhk.macroflow.BuildConfig
import cz.uhk.macroflow.R
import cz.uhk.macroflow.pokemon.audio.GameAudio

/**
 * Nastavení aplikace (docs/adr/0022). Každé upozornění jde vypnout zvlášť a u denních změnit čas;
 * změna se hned promítne do naplánovaných alarmů. Zvuk Makrosvěta (hudba / efekty zvlášť),
 * parťák na spodní liště, promo kódy (dřív schované ve vývojářských nástrojích) a informace o aplikaci.
 */
class AppSettingsFragment : Fragment() {

    private val reminderRows = mutableMapOf<Reminder, View>()
    private var masterSwitch: MaterialSwitch? = null

    private val requestNotifications = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        refreshPermissionCard()
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        inflater.inflate(R.layout.fragment_app_settings, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        // skupiny (docs/adr/0182): upozornění · trénink · Makrosvět · hodinky · data · testování · o aplikaci
        buildNotifications(view.findViewById(R.id.llNotifications))
        buildTraining(view.findViewById(R.id.llTraining))
        buildGame(view.findViewById(R.id.llGame))
        buildWearable(view.findViewById(R.id.llWearable))
        buildData(view.findViewById(R.id.llData))
        buildTesting(view.findViewById(R.id.llTesting))
        buildAbout(view.findViewById(R.id.llAbout))
        setupPromo(view)
        view.findViewById<View>(R.id.btnNotifAllow).setOnClickListener { askForNotifications() }
    }

    override fun onResume() {
        super.onResume()
        refreshPermissionCard()   // návrat ze systémového nastavení
    }

    // ── Upozornění ──────────────────────────────────────────────────────────

    private val icons = mapOf(
        Reminder.MORNING to R.drawable.ic_line_sun,
        Reminder.WORKOUT to R.drawable.ic_ls_lift,
        Reminder.WATER to R.drawable.ic_line_drop,
        Reminder.EVENING to R.drawable.ic_line_moon,
        Reminder.STREAK to R.drawable.ic_line_flame,
        Reminder.WEEKLY to R.drawable.ic_line_repeat,
        Reminder.REST to R.drawable.ic_line_moon,
        Reminder.NOT_TRAINED to R.drawable.ic_ls_lift
    )

    private fun buildNotifications(box: LinearLayout) {
        val ctx = requireContext()
        box.addView(row(box, R.drawable.ic_line_bell, "Upozornění", "Hlavní vypínač všech připomínek").also { r ->
            masterSwitch = switchOf(r, AppSettings.notificationsEnabled(ctx)) { on ->
                AppSettings.setNotificationsEnabled(ctx, on)
                applyEnabledState()
                reschedule()
                if (on) askForNotificationsIfNeeded()
            }
        })
        box.addView(divider())
        Reminder.entries.forEach { rem ->
            val r = row(box, icons.getValue(rem), rem.title, rem.description)
            switchOf(r, AppSettings.reminderSwitch(ctx, rem)) { on ->
                AppSettings.setReminder(ctx, rem, on)
                applyEnabledState()
                reschedule()
            }
            AppSettings.minutes(ctx, rem)?.let { m ->
                val value = r.findViewById<TextView>(R.id.tvSettingValue)
                value.visibility = View.VISIBLE
                value.text = ReminderSchedule.format(m)
                value.contentDescription = "Čas: ${ReminderSchedule.format(m)}, klepnutím změníš"
                value.setOnClickListener { pickTime(rem, value) }
            }
            reminderRows[rem] = r
            box.addView(r)
        }
        applyEnabledState()
    }

    private fun pickTime(rem: Reminder, value: TextView) {
        val ctx = requireContext()
        val current = AppSettings.minutes(ctx, rem) ?: return
        MakroflowTimePicker.show(childFragmentManager, current / 60, current % 60, "Čas: ${rem.title}") { h, m ->
            ReminderSchedule.validate(rem, h * 60 + m)?.let { err ->
                cz.uhk.macroflow.pokemon.skills.ui.GameToast.say(ctx, err, skin = cz.uhk.macroflow.pokemon.skills.ui.GameToast.Skin.APP)
                return@show
            }
            AppSettings.setMinutes(ctx, rem, h * 60 + m)
            value.text = ReminderSchedule.format(h * 60 + m)
            reschedule()
        }
    }

    /** Při vypnutém hlavním vypínači jsou jednotlivé řádky zašedlé a neaktivní. */
    private fun applyEnabledState() {
        val master = AppSettings.notificationsEnabled(requireContext())
        reminderRows.values.forEach { r ->
            r.alpha = if (master) 1f else 0.45f
            r.findViewById<View>(R.id.swSetting).isEnabled = master
            r.findViewById<View>(R.id.tvSettingValue).isEnabled = master
        }
    }

    private fun reschedule() {
        MakroflowNotifications.scheduleAll(requireContext().applicationContext)
    }

    private fun systemAllowsNotifications() = NotificationManagerCompat.from(requireContext()).areNotificationsEnabled()

    private fun refreshPermissionCard() {
        val v = view ?: return
        val blocked = AppSettings.notificationsEnabled(requireContext()) && !systemAllowsNotifications()
        v.findViewById<View>(R.id.cardNotifBlocked).visibility = if (blocked) View.VISIBLE else View.GONE
    }

    private fun askForNotificationsIfNeeded() {
        if (!systemAllowsNotifications()) askForNotifications()
    }

    /**
     * Android 13+: nejdřív systémový dotaz na oprávnění. Po dvojím odmítnutí už ho systém neukáže,
     * proto se pak otevře systémové nastavení upozornění aplikace (stejně jako při vypnutí v systému).
     */
    private fun askForNotifications() {
        val ctx = requireContext()
        val prefs = ctx.getSharedPreferences("SettingsPrefs", android.content.Context.MODE_PRIVATE)
        val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        val mayAsk = needsPermission && (!prefs.getBoolean("notif_permission_asked", false) ||
            shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS))
        if (mayAsk) {
            prefs.edit().putBoolean("notif_permission_asked", true).apply()
            requestNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName))
        }
    }

    /** Osa (jedna volba) a pak kotouče (víc voleb); uloží se a hned platí v zápisu série. */
    private fun pickGymSetup(onDone: () -> Unit) {
        val ctx = requireContext()
        val g = cz.uhk.macroflow.training.equipment.GymSetup
        val kg = cz.uhk.macroflow.training.equipment.RigMath::kg
        var bar = g.barKg
        MaterialAlertDialogBuilder(ctx).setTitle("Osa")
            .setSingleChoiceItems(g.BAR_OPTIONS.map { "Osa ${kg(it)} kg" }.toTypedArray(), g.BAR_OPTIONS.indexOf(bar).coerceAtLeast(0)) { _, i -> bar = g.BAR_OPTIONS[i] }
            .setNegativeButton("Zrušit", null)
            .setPositiveButton("Dál") { _, _ ->
                val checked = g.PLATE_OPTIONS.map { it in g.plates }.toBooleanArray()
                MaterialAlertDialogBuilder(ctx).setTitle("Kotouče v posilovně")
                    .setMultiChoiceItems(g.PLATE_OPTIONS.map { "${kg(it)} kg" }.toTypedArray(), checked) { _, i, on -> checked[i] = on }
                    .setNegativeButton("Zrušit", null)
                    .setPositiveButton("Uložit") { _, _ ->
                        val plates = g.PLATE_OPTIONS.filterIndexed { i, _ -> checked[i] }
                        if (plates.isEmpty()) { cz.uhk.macroflow.pokemon.skills.ui.GameToast.say(ctx, "Vyber aspoň jeden kotouč", skin = cz.uhk.macroflow.pokemon.skills.ui.GameToast.Skin.APP); return@setPositiveButton }
                        AppSettings.saveGymSetup(ctx, bar, plates)
                        onDone()
                    }.show()
            }.show()
    }

    // ── Makrosvět ───────────────────────────────────────────────────────────

    private fun buildGame(box: LinearLayout) {
        val ctx = requireContext()
        val gameRows = mutableListOf<View>()
        box.addView(row(box, R.drawable.ic_line_star, "Herní část", "Vypnutá = čistý fitness tracker: bez parťáka, bublin, vykukování a vstupu do Makrosvěta").also { r ->
            switchOf(r, MakrosvetGate.gameEnabled(ctx)) { on ->
                MakrosvetGate.setGameEnabled(ctx, on)
                gameRows.forEach { it.alpha = if (on) 1f else 0.45f; it.findViewById<View>(R.id.swSetting).isEnabled = on }
                (activity as? MainActivity)?.updateMakromonVisibility()
            }
        })
        box.addView(divider())
        box.addView(row(box, R.drawable.ic_line_paw, "Parťák na obrazovce", "Aktivní Makromon se prochází po spodní liště").also { r ->
            gameRows += r
            switchOf(r, AppSettings.companionOnScreen(ctx)) { on ->
                AppSettings.setCompanionOnScreen(ctx, on)
                (activity as? MainActivity)?.updateMakromonVisibility()
            }
        })
        box.addView(divider())
        box.addView(row(box, R.drawable.ic_line_music, "Hudba v Makrosvětě", "Melodie lokací – město, louka, hory, jeskyně").also { r ->
            gameRows += r
            switchOf(r, AppSettings.musicEnabled(ctx)) { GameAudio.setMusicEnabled(ctx, it) }
        })
        box.addView(divider())
        box.addView(row(box, R.drawable.ic_line_speaker, "Zvukové efekty", "Začátek souboje, chycení a vítězství").also { r ->
            gameRows += r
            switchOf(r, AppSettings.sfxEnabled(ctx)) { AppSettings.setSfxEnabled(ctx, it) }
        })
        if (!MakrosvetGate.gameEnabled(ctx)) gameRows.forEach { it.alpha = 0.45f; it.findViewById<View>(R.id.swSetting).isEnabled = false }
    }

    // ── Trénink ─────────────────────────────────────────────────────────────

    private fun buildTraining(box: LinearLayout) {
        val ctx = requireContext()
        box.addView(row(box, R.drawable.ic_ls_lift, "Osa a kotouče", "Co máš v posilovně – podle toho ukáže, co naložit na každou stranu").also { r ->
            val value = r.findViewById<TextView>(R.id.tvSettingValue)
            fun show() {
                val g = cz.uhk.macroflow.training.equipment.GymSetup
                value.visibility = View.VISIBLE
                value.text = "${cz.uhk.macroflow.training.equipment.RigMath.kg(g.barKg)} kg · ${g.plates.size} kotoučů"
            }
            show(); chevron(r)
            r.setOnClickListener { pickGymSetup { show() } }
        })
        box.addView(divider())
        box.addView(row(box, R.drawable.ic_line_sun, "Nezhasínat obrazovku", "Během rozdělaného tréninku zůstane displej rozsvícený").also { r ->
            switchOf(r, AppSettings.keepAwakeInWorkout(ctx)) { on -> AppSettings.setKeepAwakeInWorkout(ctx, on) }
        })
        box.addView(divider())
        box.addView(row(box, R.drawable.ic_ls_lift, "Série z kamery do deníku", "Po sérii naměřené kamerou se sama zapíše váha, opakování, tempo i RIR").also { r ->
            switchOf(r, AppSettings.cameraToDiary(ctx)) { on -> AppSettings.setCameraToDiary(ctx, on) }
        })
        box.addView(divider())
        val restRow = row(box, R.drawable.ic_line_bell, "Pauza na zamčeném displeji", "Odpočet v notifikaci (Zopakovat sérii, +30 s) i v Makrosvětu, na konci zavibruje. Délka podle cviku (dřep 4 min, upažování 1 min), klepnutím nastavíš pevnou")
        switchOf(restRow, AppSettings.restReminder(ctx)) { on ->
            AppSettings.setRestReminder(ctx, on)
            cz.uhk.macroflow.training.rest.RestTimer.refresh(ctx)
        }
        restRow.findViewById<TextView>(R.id.tvSettingValue).apply {
            fun fmt(s: Int) = if (s == AppSettings.REST_AUTO) "Podle cviku" else "${s / 60}:${String.format(java.util.Locale.US, "%02d", s % 60)}"
            visibility = View.VISIBLE
            text = fmt(AppSettings.restSeconds(ctx))
            contentDescription = "Délka pauzy ${fmt(AppSettings.restSeconds(ctx))}, klepnutím změníš"
            setOnClickListener {
                val opts = AppSettings.REST_OPTIONS
                val next = opts[(opts.indexOf(AppSettings.restSeconds(ctx)) + 1).mod(opts.size)]
                AppSettings.setRestSeconds(ctx, next)
                text = fmt(next); contentDescription = "Délka pauzy ${fmt(next)}, klepnutím změníš"
                performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
            }
        }
        box.addView(restRow)
        box.addView(divider())
        box.addView(row(box, R.drawable.ic_line_paw, "Skok do Makrosvěta po sérii", "Po zápisu série na chvíli vyskočí bublina „+2 ⚡ · Skok do Makrosvěta“").also { r ->
            switchOf(r, AppSettings.gymBubble(ctx)) { on -> AppSettings.setGymBubble(ctx, on) }
        })
    }

    // ── Promo kódy ──────────────────────────────────────────────────────────

    private fun setupPromo(view: View) {
        val et = view.findViewById<TextInputEditText>(R.id.etPromo)
        val apply = {
            val code = et.text?.toString()?.trim().orEmpty()
            if (code.isEmpty()) {
                view.findViewById<com.google.android.material.textfield.TextInputLayout>(R.id.tilPromo).error = "Zadej kód"
            } else {
                view.findViewById<com.google.android.material.textfield.TextInputLayout>(R.id.tilPromo).error = null
                PromoManager.redeemCode(requireContext(), code, viewLifecycleOwner.lifecycleScope) { et.text?.clear() }
            }
        }
        view.findViewById<View>(R.id.btnPromo).setOnClickListener { apply() }
        et.setOnEditorActionListener { _, _, _ -> apply(); true }
    }

    // ── Data a soukromí ─────────────────────────────────────────────────────

    private fun buildData(box: LinearLayout) {
        val ctx = requireContext()
        box.addView(row(box, R.drawable.ic_line_drop, "Sklenice vody", "Kolik přidá jedno klepnutí na widget Voda a dlaždici „+1 voda“").also { r ->
            val value = r.findViewById<TextView>(R.id.tvSettingValue)
            fun show() { value.visibility = View.VISIBLE; value.text = "${AppSettings.glassMl(ctx)} ml"; value.contentDescription = "Sklenice ${AppSettings.glassMl(ctx)} mililitrů, klepnutím změníš" }
            show()
            val pick = View.OnClickListener {
                val opts = AppSettings.GLASS_OPTIONS
                MaterialAlertDialogBuilder(ctx).setTitle("Sklenice vody")
                    .setSingleChoiceItems(opts.map { "$it ml" }.toTypedArray(), opts.indexOf(AppSettings.glassMl(ctx)).coerceAtLeast(0)) { d, i ->
                        AppSettings.setGlassMl(ctx, opts[i]); show(); d.dismiss()
                        cz.uhk.macroflow.widget.WaterWidget.refresh(ctx)
                    }
                    .setNegativeButton("Zrušit", null).show()
            }
            r.setOnClickListener(pick); value.setOnClickListener(pick)
        })
        box.addView(divider())
        box.addView(row(box, R.drawable.ic_line_shield, "Soukromí a zdraví", "Jak zacházíme s daty a co aplikace není").also { r ->
            chevron(r); r.setOnClickListener { AboutInfo.show(requireContext()) }
        })
        box.addView(divider())
        box.addView(row(box, R.drawable.ic_line_chart, "Export dat", "Jídlo, trénink, váha, voda a kroky jako CSV (Excel) v ZIPu").also { r ->
            chevron(r); r.setOnClickListener { exportData() }
        })
        box.addView(divider())
        box.addView(row(box, R.drawable.ic_line_shield, "Hlášení pádů", "Když aplikace spadne, odešle se anonymní chybový záznam bez tvých údajů. Pomáhá nám to opravit chyby").also { r ->
            switchOf(r, AppSettings.crashReports(ctx)) { on -> AppSettings.setCrashReports(ctx, on) }
        })
        box.addView(divider())
        box.addView(row(box, R.drawable.ic_nav_info, "Ukázková data", "Naplní prázdnou aplikaci 14 dny jídla, vody a kroků na vyzkoušení").also { r ->
            chevron(r); r.setOnClickListener { toggleDemo() }
        })
    }

    // ── Testování ───────────────────────────────────────────────────────────

    private fun buildTesting(box: LinearLayout) {
        box.addView(row(box, R.drawable.ic_nav_info, "Úvod pro testery", "Co Makroflow umí, co testovat a jak dát vědět").also { r ->
            chevron(r); r.setOnClickListener { TesterIntro.show(parentFragmentManager) }
        })
        box.addView(divider())
        box.addView(row(box, R.drawable.ic_line_gift, "Pozvi kamaráda do testu", "Pošli odkaz na testovací verzi z Google Play").also { r ->
            chevron(r); r.setOnClickListener { inviteTester() }
        })
        box.addView(divider())
        box.addView(row(box, R.drawable.ic_line_pencil, "Napsat zpětnou vazbu", "Chyba, nápad nebo co tě štve, přečtu všechno").also { r ->
            chevron(r); r.setOnClickListener { sendFeedback() }
        })
    }

    // ── O aplikaci ──────────────────────────────────────────────────────────

    private fun buildAbout(box: LinearLayout) {
        box.addView(row(box, R.drawable.ic_nav_info, "Verze", "Makroflow ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"))
        if (BuildConfig.DEBUG) {
            box.addView(divider())
            box.addView(row(box, R.drawable.ic_nav_tools, "Vývojářské nástroje", "Jen v debug buildu").also { r ->
                chevron(r); r.setOnClickListener { (activity as? MainActivity)?.replaceFragment(SettingsFragment()) }
            })
        }
    }

    /** Export vlastních dat (docs/adr/0172) – ZIP s CSV, sdílení přes systémovou nabídku. */
    private fun exportData() {
        val ctx = requireContext()
        viewLifecycleOwner.lifecycleScope.launch {
            val file = runCatching { withContext(Dispatchers.IO) { cz.uhk.macroflow.data.DataExport.build(ctx.applicationContext) } }.getOrNull()
            if (file == null) { cz.uhk.macroflow.pokemon.skills.ui.GameToast.say(ctx, "Export se nepovedl.", skin = cz.uhk.macroflow.pokemon.skills.ui.GameToast.Skin.APP); return@launch }
            runCatching { startActivity(cz.uhk.macroflow.data.DataExport.shareIntent(ctx, file)) }
                .onFailure { cz.uhk.macroflow.pokemon.skills.ui.GameToast.say(ctx, "Není čím export otevřít.", skin = cz.uhk.macroflow.pokemon.skills.ui.GameToast.Skin.APP) }
        }
    }

    private fun inviteTester() {
        val text = "Ahoj, testuju svoji appku Makroflow (jídlo, trénink a k tomu malá hra s Makromony). " +
            "Pomohl bys mi? Pošli mi svůj Gmail, přidám tě do testu a pak se přihlas tady:\n" +
            "https://play.google.com/apps/testing/${BuildConfig.APPLICATION_ID}\n" +
            "Appku pak stáhneš tady: https://play.google.com/store/apps/details?id=${BuildConfig.APPLICATION_ID}\n" +
            "Stačí ji mít 14 dní nainstalovanou, díky!"
        startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"; putExtra(Intent.EXTRA_TEXT, text)
        }, "Pozvat kamaráda přes…"))
    }

    private fun sendFeedback() {
        val intent = Intent(Intent.ACTION_SENDTO, android.net.Uri.parse("mailto:")).apply {
            putExtra(Intent.EXTRA_EMAIL, arrayOf("samuel.matasovsk@gmail.com"))
            putExtra(Intent.EXTRA_SUBJECT, "Makroflow ${BuildConfig.VERSION_NAME} – zpětná vazba")
            putExtra(Intent.EXTRA_TEXT, "\n\n—\nVerze ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) · ${Build.MANUFACTURER} ${Build.MODEL} · Android ${Build.VERSION.RELEASE}")
        }
        runCatching { startActivity(intent) }.onFailure {
            cz.uhk.macroflow.pokemon.skills.ui.GameToast.say(requireContext(), "Nemáš nastavený e-mail. Napiš na samuel.matasovsk@gmail.com", skin = cz.uhk.macroflow.pokemon.skills.ui.GameToast.Skin.APP)
        }
    }

    private fun toggleDemo() {
        val ctx = requireContext().applicationContext
        viewLifecycleOwner.lifecycleScope.launch {
            val active = cz.uhk.macroflow.demo.DemoData.isActive(ctx)
            val empty = withContext(Dispatchers.IO) { cz.uhk.macroflow.demo.DemoData.isEmptyApp(ctx) }
            if (!active && !empty) {
                cz.uhk.macroflow.pokemon.skills.ui.GameToast.say(ctx, "Ukázková data jdou zapnout jen do prázdné aplikace.", skin = cz.uhk.macroflow.pokemon.skills.ui.GameToast.Skin.APP); return@launch
            }
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(if (active) "Smazat ukázková data?" else "Zapnout ukázková data?")
                .setMessage(if (active) "Odstraní jen data vložená demem, tvoje vlastní záznamy zůstanou." else "Vloží vymyšlených 14 dní, abys viděl grafy a přehledy. Kdykoli je jde smazat.")
                .setNegativeButton("Zrušit", null)
                .setPositiveButton(if (active) "Smazat" else "Zapnout") { _, _ ->
                    viewLifecycleOwner.lifecycleScope.launch {
                        withContext(Dispatchers.IO) {
                            if (active) cz.uhk.macroflow.demo.DemoData.disable(ctx) else cz.uhk.macroflow.demo.DemoData.enable(ctx)
                        }
                        cz.uhk.macroflow.pokemon.skills.ui.GameToast.say(ctx, if (active) "Ukázková data smazána." else "Ukázková data vložena.", skin = cz.uhk.macroflow.pokemon.skills.ui.GameToast.Skin.APP)
                    }
                }.show()
        }
    }
    // ── Pomocné ─────────────────────────────────────────────────────────────

    private fun row(parent: ViewGroup, icon: Int, title: String, sub: String): View =
        layoutInflater.inflate(R.layout.item_setting_row, parent, false).apply {
            findViewById<ImageView>(R.id.ivSettingIcon).setImageResource(icon)
            findViewById<TextView>(R.id.tvSettingTitle).text = title
            findViewById<TextView>(R.id.tvSettingSub).text = sub
        }

    /** Přepínač v řádku; klepnutí kamkoli na řádek ho přepne. */
    private fun switchOf(row: View, checked: Boolean, onChange: (Boolean) -> Unit): MaterialSwitch {
        val sw = row.findViewById<MaterialSwitch>(R.id.swSetting)
        sw.visibility = View.VISIBLE
        sw.isChecked = checked
        sw.contentDescription = row.findViewById<TextView>(R.id.tvSettingTitle).text
        sw.setOnCheckedChangeListener { _, on -> onChange(on) }
        row.setOnClickListener { if (sw.isEnabled) sw.toggle() }
        return sw
    }

    private fun chevron(row: View) { row.findViewById<View>(R.id.ivSettingChevron).visibility = View.VISIBLE }

    private fun divider() = View(requireContext()).apply {
        setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.brand_dark_alpha10))
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1).apply {
            marginStart = (68 * resources.displayMetrics.density).toInt()
        }
    }

    // ── Hodinky (Garmin) ────────────────────────────────────────────────────

    private fun buildWearable(box: LinearLayout) {
        val ctx = requireContext()
        val statusRow = row(box, R.drawable.ic_line_chart, "Hodinky", "")
        val setupRow = row(box, R.drawable.ic_line_gear, "Připojit hodinky", "Health Connect – kroky, spánek a tep z hodinek").also { chevron(it) }
        val syncRow = row(box, R.drawable.ic_line_cloud, "Synchronizovat teď", "Stáhne z hodinek, co je nového").also { chevron(it) }
        val keyRow = row(box, R.drawable.ic_nav_tools, "Garmin klíč (pro vývojáře)", "Osobní Personal API klíč, uložený šifrovaně v telefonu").also { chevron(it) }
        fun refresh() {
            statusRow.findViewById<TextView>(R.id.tvSettingSub)?.text = cz.uhk.macroflow.wearable.WearableHub.describe(ctx)
            syncRow.isEnabled = cz.uhk.macroflow.wearable.WearableHub.hasAny(ctx)
            syncRow.alpha = if (syncRow.isEnabled) 1f else 0.45f
            setupRow.findViewById<TextView>(R.id.tvSettingTitle)?.text =
                if (cz.uhk.macroflow.wearable.HealthConnectSource.isEnabled(ctx)) "Změnit hodinky" else "Připojit hodinky"
            keyRow.findViewById<TextView>(R.id.tvSettingTitle)?.text =
                if (cz.uhk.macroflow.wearable.GarminKeyStore.hasKey(ctx)) "Změnit / smazat Garmin klíč" else "Garmin klíč (pro vývojáře)"
        }
        setupRow.setOnClickListener { cz.uhk.macroflow.wearable.WatchSetupSheet.show(childFragmentManager) }
        childFragmentManager.setFragmentResultListener("watch_setup", viewLifecycleOwner) { _, _ -> refresh() }
        keyRow.setOnClickListener {
            val input = TextInputEditText(ctx).apply { hint = "Klíč (prázdný = smazat)"; setSingleLine() }
            MaterialAlertDialogBuilder(ctx).setTitle("Garmin Personal API klíč").setView(input)
                .setMessage("Osobní klíč z connect.garmin.com → Nastavení → Personal API. Slouží jen k tvým vlastním datům, ukládá se šifrovaně v telefonu.")
                .setPositiveButton("Uložit") { _, _ -> cz.uhk.macroflow.wearable.GarminKeyStore.save(ctx, input.text?.toString().orEmpty()); refresh() }
                .setNegativeButton("Zrušit", null).show()
        }
        syncRow.setOnClickListener {
            if (!syncRow.isEnabled) return@setOnClickListener
            syncRow.isEnabled = false
            viewLifecycleOwner.lifecycleScope.launch {
                val msg = withContext(Dispatchers.IO) {
                    runCatching { cz.uhk.macroflow.wearable.WearableHub.run(ctx) }
                        .fold({ "Načteno dní: $it" }, { "Synchronizace selhala: ${it.message}" })
                }
                cz.uhk.macroflow.pokemon.skills.ui.GameToast.say(ctx, msg, skin = cz.uhk.macroflow.pokemon.skills.ui.GameToast.Skin.APP)
                refresh()
            }
        }
        box.addView(statusRow); box.addView(divider()); box.addView(setupRow); box.addView(divider()); box.addView(syncRow)
        // vývojářský klíč jen v debug buildu – běžní uživatelé ho nepotřebují
        if (BuildConfig.DEBUG) { box.addView(divider()); box.addView(keyRow) }
        refresh()
    }
}

/** Soukromí a zdravotní upozornění – z Nastavení i z bočního menu. */
object AboutInfo {
    fun show(ctx: android.content.Context) {
        MaterialAlertDialogBuilder(ctx)
            .setTitle("Soukromí a zdraví")
            .setMessage(
                "Tvoje váha, míry a jídelníček jsou tvoje soukromá věc. Do cloudu je ukládáme jen proto, " +
                "aby ti nezmizely při výměně telefonu – nikomu je neprodáváme ani nesdílíme.\n\n" +
                "Makroflow je pomocník pro trénink a výživu, ne zdravotnický prostředek. Výpočty vycházejí " +
                "z ověřených rovnic a studií, ale nenahrazují lékaře, nutričního terapeuta ani trenéra. " +
                "Při zdravotních potížích, v těhotenství nebo při poruchách příjmu potravy se poraď s odborníkem."
            )
            .setPositiveButton("Rozumím", null)
            .show()
    }
}
