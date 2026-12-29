package cz.uhk.macroflow.profile

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.button.MaterialButtonToggleGroup
import com.google.android.material.slider.Slider
import cz.uhk.macroflow.data.AppDatabase
import cz.uhk.macroflow.R
import cz.uhk.macroflow.common.LoginActivity
import cz.uhk.macroflow.data.BodyMetricsEntity
import cz.uhk.macroflow.data.FirebaseRepository
import cz.uhk.macroflow.data.UserProfileEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class ProfileFragment : Fragment() {

    companion object {
        private val GOAL_LABELS = mapOf("CUT" to "HUBNUTÍ", "MAINTAIN" to "UDRŽENÍ", "BULK" to "NABÍRÁNÍ")
    }

    private var selectedMultiplier: Float = 1.2f
    private var selectedGoal: String = "MAINTAIN"

    // Tělo – drží se v paměti, upravuje se v panelu (docs/adr/0158)
    private var bWeight = 75.0
    private var bHeight = 175.0
    private var bAge = 22
    private var bGender = "male"
    private var loaded = false

    /** Řádky životního stylu (sedavá / v pohybu / náročná) a jejich zaškrtnutí. */
    private lateinit var lifestyleRows: List<View>
    private lateinit var lifestyleChecks: List<ImageView>
    private val lifestyleValues = listOf(1.2f, 1.4f, 1.6f)

    private lateinit var sliderStepGoal: Slider
    private lateinit var tvStepGoalValue: TextView

    private lateinit var btnCut: ViewGroup
    private lateinit var btnMaintain: ViewGroup
    private lateinit var btnBulk: ViewGroup

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.activity_setup, container, false)

        btnCut = view.findViewById(R.id.btnCut)
        btnMaintain = view.findViewById(R.id.btnMaintain)
        btnBulk = view.findViewById(R.id.btnBulk)
        btnCut.setOnClickListener { selectGoal("CUT") }
        btnMaintain.setOnClickListener { selectGoal("MAINTAIN") }
        btnBulk.setOnClickListener { selectGoal("BULK") }

        sliderStepGoal = view.findViewById(R.id.sliderStepGoal)
        tvStepGoalValue = view.findViewById(R.id.tvStepGoalValue)
        sliderStepGoal.addOnChangeListener { _, value, _ -> tvStepGoalValue.text = "${value.toInt()} kroků" }
        sliderStepGoal.addOnSliderTouchListener(object : Slider.OnSliderTouchListener {
            override fun onStartTrackingTouch(slider: Slider) {}
            override fun onStopTrackingTouch(slider: Slider) { save { it.copy(stepGoal = slider.value.toInt()) } }
        })

        lifestyleRows = listOf(R.id.clickLezerni, R.id.clickAktivni, R.id.clickSportovec).map { view.findViewById(it) }
        lifestyleChecks = listOf(R.id.checkLezerni, R.id.checkAktivni, R.id.checkSportovec).map { view.findViewById(it) }
        lifestyleRows.forEachIndexed { i, row -> row.setOnClickListener { selectMode(lifestyleValues[i]) } }

        view.findViewById<TextView>(R.id.tvAppVersion).text = "Makroflow · verze ${cz.uhk.macroflow.BuildConfig.VERSION_NAME}"
        view.findViewById<View>(R.id.llHeroStats).setOnClickListener { showBodySheet() }
        view.findViewById<View>(R.id.tvHeroEditHint).setOnClickListener { showBodySheet() }
        view.findViewById<View>(R.id.cardOptionalMetrics).setOnClickListener { showMetricsBottomSheet() }
        view.findViewById<View>(R.id.cardLearning).setOnClickListener { cz.uhk.macroflow.learning.LearningSheet.show(childFragmentManager) }
        view.findViewById<View>(R.id.cardWeekly).setOnClickListener { cz.uhk.macroflow.report.WeeklyReportSheet.show(childFragmentManager) }
        val appCtx = requireContext().applicationContext
        Thread {
            val days = runCatching { cz.uhk.macroflow.learning.LearningData.quick(appCtx).daysUsed }.getOrDefault(0)
            val unlock = cz.uhk.macroflow.learning.LearningModel.UNLOCK_DAYS
            view.post {
                view.findViewById<TextView>(R.id.tvLearningSub)?.text =
                    if (days >= unlock) "Čím se tvoje aplikace liší od výchozí"
                    else "Odemkne se za ${cz.uhk.macroflow.learning.LearningModel.days((unlock - days).coerceAtLeast(1))}"
            }
        }.start()

        setupAccountSection(view)
        return view
    }

    // ── Cíl ─────────────────────────────────────────────────────────────────

    private fun selectGoal(goal: String) {
        if (goal == selectedGoal) return
        selectedGoal = goal
        view?.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
        updateGoalVisuals()
        save { it.copy(goal = goal) }
    }

    private fun updateGoalVisuals() {
        val ctx = context ?: return
        fun c(id: Int) = androidx.core.content.ContextCompat.getColor(ctx, id)
        val fill = mapOf("CUT" to R.color.brand_accent_deep, "MAINTAIN" to R.color.brand_primary, "BULK" to R.color.brand_accent_warm)
        mapOf("CUT" to btnCut, "MAINTAIN" to btnMaintain, "BULK" to btnBulk).forEach { (key, tile) ->
            val sel = key == selectedGoal
            tile.isSelected = sel
            tile.backgroundTintList = android.content.res.ColorStateList.valueOf(c(if (sel) fill.getValue(key) else R.color.brand_dark_alpha05))
            val onFill = if (key == "BULK") c(R.color.brand_dark) else c(R.color.brand_cream)
            (tile.getChildAt(1) as? TextView)?.setTextColor(if (sel) onFill else c(R.color.brand_dark))
            (tile.getChildAt(0) as? ImageView)?.apply {
                backgroundTintList = android.content.res.ColorStateList.valueOf(
                    if (sel) android.graphics.Color.argb(51, 254, 250, 224) else c(when (key) {
                        "CUT" -> R.color.brand_accent_deep_light; "BULK" -> R.color.brand_accent_warm_light; else -> R.color.brand_primary_alpha30
                    }))
                imageTintList = android.content.res.ColorStateList.valueOf(if (sel) onFill else c(R.color.brand_dark))
            }
            tile.contentDescription = (tile.getChildAt(1) as? TextView)?.text.toString() + if (sel) ", vybráno" else ""
        }
        view?.findViewById<TextView>(R.id.tvHeroGoal)?.text = GOAL_LABELS[selectedGoal] ?: selectedGoal
        view?.findViewById<TextView>(R.id.tvGoalExplain)?.text = ProfileText.goalExplain(selectedGoal, bWeight)
    }

    /** Váha, výška, věk a BMI v souhrnné kartě. */
    private fun updateStats() {
        val v = view ?: return
        v.findViewById<TextView>(R.id.tvHeroWeight).text = ProfileText.num(bWeight)
        v.findViewById<TextView>(R.id.tvHeroHeight).text = ProfileText.num(bHeight)
        v.findViewById<TextView>(R.id.tvHeroAge).text = bAge.toString()
        val h = bHeight / 100
        v.findViewById<TextView>(R.id.tvHeroBmi).text = if (h > 0.5) "%.1f".format(Locale("cs", "CZ"), bWeight / (h * h)) else "—"
    }

    private fun setupAccountSection(view: View) {
        val tvEmail    = view.findViewById<TextView>(R.id.tvUserEmail)
        val btnSignOut = view.findViewById<View>(R.id.btnSignOut)
        val tvSignOut  = view.findViewById<TextView>(R.id.tvSignOut)
        val user = FirebaseRepository.currentUser

        val tvSync = view.findViewById<TextView>(R.id.tvSyncStatus)
        if (user != null) {
            tvEmail?.text = user.email ?: user.displayName ?: "Přihlášený uživatel"
            tvSync?.text = "Data se zálohují do cloudu"
            tvSignOut?.text = "Odhlásit se"
        } else {
            tvEmail?.text = "Offline režim"
            tvSync?.text = "Data jsou jen v telefonu – přihlas se pro zálohu"
            tvSignOut?.text = "Přihlásit se"
        }

        btnSignOut?.setOnClickListener {
            if (FirebaseRepository.isLoggedIn) confirmSignOut()
            else { startActivity(Intent(requireContext(), LoginActivity::class.java)); requireActivity().finish() }
        }

        // Tlačítko smazání účtu — požadavek Google Play pro publikaci
        view.findViewById<View>(R.id.btnDeleteAccount)?.setOnClickListener {
            com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
                .setTitle("Smazat účet")
                .setMessage("Tato akce je nevratná. Všechna tvá data (profil, check-iny, Makromoni) budou trvale smazána.")
                .setPositiveButton("Smazat účet") { _, _ -> deleteAccount() }
                .setNegativeButton("Zrušit", null)
                .show()
        }
    }

    /** Jediné odhlášení v aplikaci (docs/adr/0209): zeptá se, nahraje data a z telefonu je smaže, až když nahrání projde. */
    private fun confirmSignOut() {
        com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
            .setTitle("Odhlásit se?")
            .setMessage("Nejdřív nahraju tvoje data do cloudu a pak je z telefonu smažu. Po přihlášení se vrátí.\n\n" +
                "Nevrátí se jen rozbory sérií z kamery, ty se do cloudu neukládají.")
            .setPositiveButton("Odhlásit") { _, _ -> signOut() }
            .setNegativeButton("Zrušit", null)
            .show()
    }

    private fun signOut() {
        val act = requireActivity()
        val app = act.applicationContext
        val wait = com.google.android.material.dialog.MaterialAlertDialogBuilder(act)
            .setTitle("Odhlašuji").setMessage("Nahrávám data do cloudu. Může to chvíli trvat, nech aplikaci otevřenou.")
            .setCancelable(false).show()
        act.lifecycleScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching { cz.uhk.macroflow.data.LocalState.signOutAndWipe(app) }.onFailure { android.util.Log.e("SignOut", "failed", it) }.isSuccess
            }
            wait.dismiss()
            if (!ok && FirebaseRepository.isLoggedIn) {
                cz.uhk.macroflow.pokemon.skills.ui.GameToast.say(act, "Data se nepodařilo nahrát, nic jsem nesmazal.\nZkontroluj připojení a zkus to znovu.", skin = cz.uhk.macroflow.pokemon.skills.ui.GameToast.Skin.APP)
                return@launch
            }
            // bez tohohle by další přihlášení bez ptaní vzalo stejný Google účet
            com.google.android.gms.auth.api.signin.GoogleSignIn.getClient(act, com.google.android.gms.auth.api.signin.GoogleSignInOptions.DEFAULT_SIGN_IN).signOut()
            act.startActivity(Intent(act, LoginActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
            act.finish()
        }
    }

    // ── Načtení ─────────────────────────────────────────────────────────────

    private fun loadUserData() {
        lifecycleScope.launch {
            val db = AppDatabase.getDatabase(requireContext().applicationContext)
            val profile = withContext(Dispatchers.IO) { db.userProfileDao().getProfileSync() }
            if (profile != null) {
                bWeight = profile.weight; bHeight = profile.height; bAge = profile.age; bGender = profile.gender
                selectedMultiplier = profile.activityMultiplier
                sliderStepGoal.value = profile.stepGoal.toFloat().coerceIn(sliderStepGoal.valueFrom, sliderStepGoal.valueTo)
                tvStepGoalValue.text = "${profile.stepGoal} kroků"
                selectedGoal = profile.goal
            }
            loaded = true
            updateGoalVisuals()
            updateLifestyleVisuals(selectedMultiplier)
            refreshHero()
        }
    }

    /**
     * Tmavá souhrnná karta nahoře: jméno, míry, cíl a dnešní cíl příjmu
     * (stejný výpočet jako Dashboard – MacroCalculator).
     */
    private fun refreshHero() {
        val v = view ?: return
        val appContext = requireContext().applicationContext
        val user = FirebaseRepository.currentUser
        val name = user?.displayName?.takeIf { it.isNotBlank() }
            ?: user?.email?.substringBefore('@')?.replaceFirstChar { it.uppercase() }
            ?: "Sportovec"
        v.findViewById<TextView>(R.id.tvHeroName).text = name
        v.findViewById<TextView>(R.id.tvHeroInitial).text = name.first().uppercase()
        v.findViewById<TextView>(R.id.tvHeroSub).text = user?.email ?: "Offline režim · data jen v telefonu"
        updateStats()
        lifecycleScope.launch {
            val t = withContext(Dispatchers.IO) {
                runCatching { cz.uhk.macroflow.dashboard.MacroCalculator.calculate(appContext) }.getOrNull()
            } ?: return@launch
            val root = view ?: return@launch
            root.findViewById<TextView>(R.id.tvHeroKcal).text = "%,d kcal".format(Locale("cs", "CZ"), t.calories.toInt())
            root.findViewById<TextView>(R.id.tvHeroProtein).text = "Bílkoviny ${t.protein.toInt()} g"
            root.findViewById<TextView>(R.id.tvHeroCarbs).text = "Sacharidy ${t.carbs.toInt()} g"
            root.findViewById<TextView>(R.id.tvHeroFat).text = "Tuky ${t.fat.toInt()} g"
            val kcal = listOf(t.protein * 4, t.carbs * 4, t.fat * 9).map { it.toFloat().coerceAtLeast(0.01f) }
            listOf(R.id.heroBarProtein, R.id.heroBarCarbs, R.id.heroBarFat).forEachIndexed { i, id ->
                val bar = root.findViewById<View>(id)
                bar.layoutParams = (bar.layoutParams as android.widget.LinearLayout.LayoutParams).apply { weight = kcal[i] }
            }
        }
    }

    // ── Ukládání: hned po změně (docs/adr/0158) ─────────────────────────────

    /** Uloží změnu profilu (lokálně, do dnešního check-inu při změně váhy a do cloudu) a obnoví souhrn. */
    private fun save(change: (UserProfileEntity) -> UserProfileEntity) {
        if (!loaded) return
        val appContext = requireContext().applicationContext
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val db = AppDatabase.getDatabase(appContext)
                    val current = db.userProfileDao().getProfileSync() ?: UserProfileEntity(id = 1)
                    val updated = change(current)
                    db.userProfileDao().saveProfile(updated)
                    ProfileSetup.markSaved(appContext)
                    if (updated.weight != current.weight) {
                        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                        db.checkInDao().getCheckInByDateSync(today)?.let { db.checkInDao().insertCheckIn(it.copy(weight = updated.weight)) }
                        appContext.getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)
                            .edit().putString("weightAkt", updated.weight.toString()).apply()
                    }
                    if (FirebaseRepository.isLoggedIn) runCatching { FirebaseRepository.uploadProfile(updated) }
                }
                refreshHero()
            } catch (e: Exception) {
                cz.uhk.macroflow.pokemon.skills.ui.GameToast.say(appContext, "Uložení se nepovedlo: ${e.message}", skin = cz.uhk.macroflow.pokemon.skills.ui.GameToast.Skin.APP)
            }
        }
    }

    /** Panel „Tělo“: pohlaví, váha, výška, věk (otevírá se z mír v souhrnné kartě). */
    private fun showBodySheet() {
        val dialog = BottomSheetDialog(requireContext())
        val v = layoutInflater.inflate(R.layout.sheet_profile_body, null)
        dialog.setContentView(v)
        cz.uhk.macroflow.common.SheetChrome.expand(dialog)
        cz.uhk.macroflow.common.SheetChrome.header(v, "Tělo", "Z těchto údajů se počítá bazál a denní cíl.") { dialog.dismiss() }
        val etW = v.findViewById<EditText>(R.id.etWeight)
        val etH = v.findViewById<EditText>(R.id.etHeight)
        val etA = v.findViewById<EditText>(R.id.etAge)
        val toggle = v.findViewById<MaterialButtonToggleGroup>(R.id.toggleGender)
        etW.setText(ProfileText.num(bWeight)); etH.setText(ProfileText.num(bHeight)); etA.setText(bAge.toString())
        toggle.check(if (bGender == "male") R.id.btnMale else R.id.btnFemale)
        v.findViewById<View>(R.id.btnBodySave).setOnClickListener {
            val w = etW.text.toString().replace(',', '.').toDoubleOrNull()
            val h = etH.text.toString().replace(',', '.').toDoubleOrNull()
            val a = etA.text.toString().toIntOrNull()
            val err = ProfileText.validateBody(w, h, a)
            if (err != null) { cz.uhk.macroflow.pokemon.skills.ui.GameToast.say(requireContext(), err, skin = cz.uhk.macroflow.pokemon.skills.ui.GameToast.Skin.APP); return@setOnClickListener }
            bWeight = w!!; bHeight = h!!; bAge = a!!
            bGender = if (toggle.checkedButtonId == R.id.btnMale) "male" else "female"
            dialog.dismiss()
            updateGoalVisuals()
            save { it.copy(weight = bWeight, height = bHeight, age = bAge, gender = bGender) }
        }
        dialog.show()
    }

    // --- METRIKY (Původní logika zůstává) ---
    private fun showMetricsBottomSheet() {
        val dialog = BottomSheetDialog(requireContext())
        val sheetView = layoutInflater.inflate(R.layout.layout_metrics_sheet, null)
        dialog.setContentView(sheetView)

        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val calendar = Calendar.getInstance()
        val today = Calendar.getInstance()
        val tvDate = sheetView.findViewById<TextView>(R.id.tvSelectedDate)
        val btnPrev = sheetView.findViewById<ImageButton>(R.id.btnPrevDay)
        val btnNext = sheetView.findViewById<ImageButton>(R.id.btnNextDay)

        fun refreshSheet() {
            val dateKey = sdf.format(calendar.time)
            tvDate.text = if (dateKey == sdf.format(today.time)) "Dnes" else dateKey
            btnNext.isEnabled = ! (dateKey == sdf.format(today.time))
            btnNext.alpha = if (btnNext.isEnabled) 1.0f else 0.3f

            lifecycleScope.launch {
                val db = AppDatabase.getDatabase(requireContext())
                val m = withContext(Dispatchers.IO) { db.bodyMetricsDao().getByDateSync(dateKey) }
                sheetView.findViewById<EditText>(R.id.etNeck).setText(m?.neck?.takeIf { it > 0 }?.toString() ?: "")
                sheetView.findViewById<EditText>(R.id.etChest).setText(m?.chest?.takeIf { it > 0 }?.toString() ?: "")
                sheetView.findViewById<EditText>(R.id.etBicep).setText(m?.bicep?.takeIf { it > 0 }?.toString() ?: "")
                sheetView.findViewById<EditText>(R.id.etForearm).setText(m?.forearm?.takeIf { it > 0 }?.toString() ?: "")
                sheetView.findViewById<EditText>(R.id.etWaist).setText(m?.waist?.takeIf { it > 0 }?.toString() ?: "")
                sheetView.findViewById<EditText>(R.id.etAbdomen).setText(m?.abdomen?.takeIf { it > 0 }?.toString() ?: "")
                sheetView.findViewById<EditText>(R.id.etThigh).setText(m?.thigh?.takeIf { it > 0 }?.toString() ?: "")
                sheetView.findViewById<EditText>(R.id.etCalf).setText(m?.calf?.takeIf { it > 0 }?.toString() ?: "")
            }
        }

        refreshSheet()
        btnPrev.setOnClickListener { calendar.add(Calendar.DAY_OF_YEAR, -1); refreshSheet() }

        btnNext.setOnClickListener {

            if (calendar.before(today)) { calendar.add(Calendar.DAY_OF_YEAR, 1); refreshSheet() }

        }
        sheetView.findViewById<Button>(R.id.btnConfirmMetrics).setOnClickListener {
            val metrics = BodyMetricsEntity(
                date = sdf.format(calendar.time),
                neck = sheetView.findViewById<EditText>(R.id.etNeck).text.toString().toFloatOrNull() ?: 0f,
                chest = sheetView.findViewById<EditText>(R.id.etChest).text.toString().toFloatOrNull() ?: 0f,
                bicep = sheetView.findViewById<EditText>(R.id.etBicep).text.toString().toFloatOrNull() ?: 0f,
                forearm = sheetView.findViewById<EditText>(R.id.etForearm).text.toString().toFloatOrNull() ?: 0f,
                waist = sheetView.findViewById<EditText>(R.id.etWaist).text.toString().toFloatOrNull() ?: 0f,
                abdomen = sheetView.findViewById<EditText>(R.id.etAbdomen).text.toString().toFloatOrNull() ?: 0f,
                thigh = sheetView.findViewById<EditText>(R.id.etThigh).text.toString().toFloatOrNull() ?: 0f,
                calf = sheetView.findViewById<EditText>(R.id.etCalf).text.toString().toFloatOrNull() ?: 0f
            )
            lifecycleScope.launch(Dispatchers.IO) {
                val db = AppDatabase.getDatabase(requireContext())
                db.bodyMetricsDao().save(metrics)
                if (FirebaseRepository.isLoggedIn) FirebaseRepository.uploadBodyMetrics(metrics)
                withContext(Dispatchers.Main) { cz.uhk.macroflow.pokemon.skills.ui.GameToast.say(context, "Uloženo!", skin = cz.uhk.macroflow.pokemon.skills.ui.GameToast.Skin.APP); dialog.dismiss() }
            }
        }
        dialog.show()
    }

    // ── Životní styl ────────────────────────────────────────────────────────

    private fun selectMode(multiplier: Float) {
        if (multiplier == selectedMultiplier) return
        selectedMultiplier = multiplier
        view?.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
        updateLifestyleVisuals(multiplier)
        save { it.copy(activityMultiplier = multiplier) }
    }

    private fun updateLifestyleVisuals(m: Float) {
        val ctx = context ?: return
        fun c(id: Int) = androidx.core.content.ContextCompat.getColor(ctx, id)
        lifestyleValues.forEachIndexed { i, value ->
            val sel = value == m
            lifestyleChecks[i].visibility = if (sel) View.VISIBLE else View.INVISIBLE
            ((lifestyleRows[i] as ViewGroup).getChildAt(0) as? ImageView)?.apply {
                backgroundTintList = android.content.res.ColorStateList.valueOf(c(if (sel) R.color.brand_primary else R.color.brand_primary_alpha20))
                imageTintList = android.content.res.ColorStateList.valueOf(c(if (sel) R.color.brand_cream else R.color.brand_dark))
            }
            lifestyleRows[i].contentDescription = if (sel) "vybráno" else null
        }
    }

    override fun onResume() {
        super.onResume()
        loadUserData()
    }

    private fun deleteAccount() {
        val appContext = requireContext().applicationContext
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                // 1. Smazání všech dat z Firestore
                if (FirebaseRepository.isLoggedIn) {
                    try { FirebaseRepository.deleteAllUserData() } catch (e: Exception) { e.printStackTrace() }
                }

                // 2. Smazání Firebase Auth účtu
                FirebaseRepository.currentUser?.delete()?.addOnCompleteListener { task ->
                    if (!task.isSuccessful) {
                        // Pokud selže (expired token) — přesměruj na re-autentizaci
                        lifecycleScope.launch(Dispatchers.Main) {
                            cz.uhk.macroflow.pokemon.skills.ui.GameToast.say(appContext, "Pro smazání se prosím znovu přihlas.", skin = cz.uhk.macroflow.pokemon.skills.ui.GameToast.Skin.APP)
                        }
                        return@addOnCompleteListener
                    }
                }

                // 3. Vyčištění telefonu – stejné jako při odhlášení
                cz.uhk.macroflow.data.LocalState.wipe(appContext)

                withContext(Dispatchers.Main) {
                    cz.uhk.macroflow.pokemon.skills.ui.GameToast.say(appContext, "Účet byl smazán.", skin = cz.uhk.macroflow.pokemon.skills.ui.GameToast.Skin.APP)
                    startActivity(
                        android.content.Intent(appContext, LoginActivity::class.java).apply {
                            flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK or
                                    android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK
                        }
                    )
                    requireActivity().finish()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    cz.uhk.macroflow.pokemon.skills.ui.GameToast.say(appContext, "Chyba: ${e.message}", skin = cz.uhk.macroflow.pokemon.skills.ui.GameToast.Skin.APP)
                }
            }
        }
    }
}