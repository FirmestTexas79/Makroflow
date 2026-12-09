package cz.uhk.macroflow.nutrition

import android.graphics.Color
import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.FragmentManager
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.snackbar.Snackbar
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import cz.uhk.macroflow.R
import cz.uhk.macroflow.dashboard.MacroFlowEngine
import cz.uhk.macroflow.data.AppDatabase
import cz.uhk.macroflow.data.FirebaseRepository
import cz.uhk.macroflow.data.SnackEntity
import cz.uhk.macroflow.nutrition.QuickFood.Row
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Rychlé přidání jídla odkudkoli (docs/adr/0155, fáze 3) – otevírá ho tlačítko s miskou
 * nahoře vpravo na všech hlavních obrazovkách.
 *
 *  - bez hledání nejčastěji zapisované potraviny, s hledáním špajzka + katalog,
 *  - „+“ zapíše výchozí porci a sheet zůstane otevřený (jídlo z víc položek), se „Zpět“,
 *  - klepnutí = dialog porce ([PortionSheet]), u katalogu i „Uložit do špajzky“,
 *  - čárový kód přímo z vyhledávání.
 */
class QuickFoodSheet : BottomSheetDialogFragment() {

    companion object {
        private const val TAG = "QuickFood"
        fun show(fm: FragmentManager) {
            if (fm.findFragmentByTag(TAG) == null) QuickFoodSheet().show(fm, TAG)
        }
    }

    private val db by lazy { AppDatabase.getDatabase(requireContext()) }
    private val adapter = RowsAdapter()
    private lateinit var etSearch: EditText
    private lateinit var tvEmpty: TextView

    private var pantry: List<SnackEntity> = emptyList()
    private var usage: Map<String, Int> = emptyMap()
    private var catalog: List<FoodCatalog.Food> = emptyList()
    private var meals: List<MealRepeat.MyMeal> = emptyList()
    private var query = ""
    private var catalogJob: Job? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        inflater.inflate(R.layout.sheet_quick_food, container, false)

    override fun onStart() {
        super.onStart()
        val d = dialog as? BottomSheetDialog ?: return
        d.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)?.setBackgroundColor(Color.TRANSPARENT)
        d.behavior.skipCollapsed = true
        d.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        d.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val ctx = requireContext()
        etSearch = view.findViewById(R.id.etQuickSearch)
        tvEmpty = view.findViewById(R.id.tvQuickEmpty)
        val rv = view.findViewById<RecyclerView>(R.id.rvQuick)
        rv.layoutManager = LinearLayoutManager(ctx)
        rv.adapter = adapter
        rv.itemAnimator = null
        // výška seznamu podle displeje – aby se sheet vešel i s klávesnicí
        rv.layoutParams = rv.layoutParams.apply { height = (resources.displayMetrics.heightPixels * 0.38f).roundToInt() }

        val ivClear = view.findViewById<View>(R.id.ivQuickClear)
        ivClear.setOnClickListener { etSearch.setText("") }
        etSearch.addTextChangedListener { text ->
            query = text?.toString()?.trim().orEmpty()
            ivClear.visibility = if (query.isEmpty()) View.GONE else View.VISIBLE
            render()
            searchCatalog()
        }
        etSearch.setOnEditorActionListener { _, _, _ -> hideKeyboard(); true }
        view.findViewById<View>(R.id.ivQuickScan).setOnClickListener { scan() }
        // složená jídla a cesty k nim – rychlé přidání nesmí umět jen jednotlivé potraviny (docs/adr/0164)
        view.findViewById<View>(R.id.btnQuickCompose).setOnClickListener {
            hideKeyboard()
            MealBuilderSheet().show(parentFragmentManager, "MealBuilder")
            dismiss()
        }
        view.findViewById<View>(R.id.btnQuickNew).setOnClickListener {
            hideKeyboard()
            IngredientFormSheet.forLog(query.takeIf { it.isNotEmpty() }).show(childFragmentManager, IngredientFormSheet.TAG)
        }
        childFragmentManager.setFragmentResultListener(IngredientFormSheet.RESULT, viewLifecycleOwner) { _, b -> logNew(b) }
        view.findViewById<View>(R.id.btnQuickRepeat).setOnClickListener {
            hideKeyboard()
            MealRepeatSheet(this) { label, kcal, timestamps -> loggedMeal(label, kcal, timestamps) }.show()
        }
        viewLifecycleOwner.lifecycleScope.launch {
            kotlinx.coroutines.flow.combine(db.consumedSnackDao().composedMeals(), db.mealTemplateDao().all()) { c, t -> c to t }
                .collect { (c, t) ->
                    meals = withContext(Dispatchers.Default) { MealRepeatRepository.mine(c, t) }
                    render()
                }
        }
        view.findViewById<View>(R.id.btnQuickOpenSnacks).setOnClickListener {
            dismiss()
            activity?.findViewById<BottomNavigationView>(R.id.bottomNavigation)?.selectedItemId = R.id.nav_snack
        }

        viewLifecycleOwner.lifecycleScope.launch {
            val dao = db.snackDao()
            combine(dao.getAllSnacksSmart(System.currentTimeMillis()), dao.getAllUsage()) { s, u ->
                s to u.associate { it.snackName to it.usageCount }
            }.collect { (s, u) -> pantry = s; usage = u; render() }
        }
        viewLifecycleOwner.lifecycleScope.launch {
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
            db.consumedSnackDao().getConsumedByDate(today).collect { consumed ->
                val app = context?.applicationContext ?: return@collect
                val st = withContext(Dispatchers.IO) { MacroFlowEngine.calculateDailyStatusForDate(app, Date(), consumed) }
                val left = st.caloriesLeft.roundToInt()
                val protein = st.proteinLeft.roundToInt()
                view.findViewById<TextView>(R.id.tvQuickSub).text = when {
                    left >= 0 -> "Dnes zbývá ${n(left)} kcal" + if (protein > 0) " · $protein g bílkovin" else " · bílkoviny splněné ✓"
                    else -> "Dnes ${n(abs(left))} kcal nad cílem"
                }
            }
        }

        etSearch.requestFocus()
        etSearch.postDelayed({
            if (isAdded) (ctx.getSystemService(InputMethodManager::class.java))?.showSoftInput(etSearch, InputMethodManager.SHOW_IMPLICIT)
        }, 250)
    }

    private fun n(v: Int) = String.format(Locale("cs"), "%,d", v).replace(' ', ' ').replace(' ', ' ')

    private fun searchCatalog() {
        catalogJob?.cancel()
        val q = query
        if (FoodCatalog.tokens(q).isEmpty()) {
            if (catalog.isNotEmpty()) { catalog = emptyList(); render() }
            return
        }
        val app = requireContext().applicationContext
        catalogJob = viewLifecycleOwner.lifecycleScope.launch {
            delay(180)
            val found = withContext(Dispatchers.IO) { FoodCatalogDb.search(app, q) }
            if (q != query) return@launch
            catalog = found
            render()
        }
    }

    private fun render() {
        val rows = QuickFood.rows(pantry, usage, query, catalog, meals)
        // byl-li seznam nahoře, zůstane nahoře – jinak by Moje jídla načtená později odsunula Oblíbené mimo záběr
        val rv = view?.findViewById<RecyclerView>(R.id.rvQuick)
        val atTop = (rv?.layoutManager as? LinearLayoutManager)?.findFirstVisibleItemPosition()?.let { it <= 0 } ?: true
        adapter.submitList(rows) { if (atTop) rv?.scrollToPosition(0) }
        tvEmpty.visibility = if (rows.isEmpty() && query.isNotEmpty()) View.VISIBLE else View.GONE
        if (rows.isEmpty() && query.isNotEmpty()) tvEmpty.text = "„$query“ ve špajzce ani v katalogu není."
    }

    // ── Zápis ───────────────────────────────────────────────────────────────

    private fun log(name: String, scaled: SnackCatalog.Scaled) {
        val app = requireContext().applicationContext
        val root = view ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            val ts = FoodLog.add(app, name, scaled)
            root.performHapticFeedback(cz.uhk.macroflow.common.Haptics.CONFIRM)
            Snackbar.make(root, "$name (${SnackRowBinder.grams(scaled.grams)} g) · ${scaled.kcal} kcal přidáno", Snackbar.LENGTH_LONG)
                .setBackgroundTint(ContextCompat.getColor(app, R.color.brand_dark))
                .setTextColor(ContextCompat.getColor(app, R.color.brand_cream))
                .setActionTextColor(ContextCompat.getColor(app, R.color.brand_accent_warm))
                .setAction("ZPĚT") { kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch { FoodLog.remove(app, ts) } }
                .show()
        }
    }

    /** Nová potravina z formuláře: zápis snědeného množství, případně do špajzky s tímhle balením (docs/adr/0166). */
    private fun logNew(b: Bundle) {
        val name = b.getString(IngredientFormSheet.NAME) ?: return
        val grams = b.getFloat(IngredientFormSheet.GRAMS)
        val v = b.getFloatArray(IngredientFormSheet.PER100) ?: return
        fun opt(i: Int) = v[i].takeIf { !it.isNaN() }
        val per100 = SnackEntity(name = name, weight = "100g", p = v[1], s = v[2], t = v[3], isPre = false,
            energyKj = v[0] * cz.uhk.macroflow.energy.FoodEnergy.KJ_PER_KCAL.toFloat(), fiber = v[4],
            sugar = opt(5), satFat = opt(6), salt = opt(7))
        val scaled = SnackCatalog.scale(per100, grams)
        log(name, scaled)
        if (b.getBoolean(IngredientFormSheet.SAVE)) {
            saveToPantry(per100.copy(weight = "${Amounts.fmt(grams)}g", p = scaled.p, s = scaled.s, t = scaled.t,
                fiber = scaled.fiber, energyKj = scaled.kj, sugar = scaled.sugar, satFat = scaled.satFat, salt = scaled.salt))
        }
    }

    /** Moje jídlo: suroviny a váhy k úpravě, pak zápis. */
    private fun openMeal(m: MealRepeat.MyMeal) {
        hideKeyboard()
        RepeatEditSheet(requireContext(), m.name, m.items) { edited -> logMeal(m.name, edited) }.show()
    }

    private fun logMeal(name: String, items: List<MealRepeat.Item>) {
        val app = requireContext().applicationContext
        viewLifecycleOwner.lifecycleScope.launch {
            val ts = MealRepeatRepository.log(app, items, keepTimes = false)
            loggedMeal(name, MealRepeat.totalKcal(items), ts)
        }
    }

    private fun loggedMeal(label: String, kcal: Int, timestamps: List<Long>) {
        val root = view ?: return
        if (timestamps.isEmpty()) return
        val app = requireContext().applicationContext
        root.performHapticFeedback(cz.uhk.macroflow.common.Haptics.CONFIRM)
        Snackbar.make(root, "$label · $kcal kcal přidáno", Snackbar.LENGTH_LONG)
            .setBackgroundTint(ContextCompat.getColor(app, R.color.brand_dark))
            .setTextColor(ContextCompat.getColor(app, R.color.brand_cream))
            .setActionTextColor(ContextCompat.getColor(app, R.color.brand_accent_warm))
            .setAction("ZPĚT") { kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch { MealRepeatRepository.undo(app, timestamps) } }
            .show()
    }

    private fun quickAdd(snack: SnackEntity) =
        log(snack.name, SnackCatalog.scale(snack, SnackCatalog.portionGrams(snack.weight)))

    private fun openPortion(snack: SnackEntity, food: FoodCatalog.Food?, savable: Boolean = food != null) {
        hideKeyboard()
        PortionSheet.show(requireContext(), viewLifecycleOwner.lifecycleScope, snack, food,
            onSave = if (savable) { s -> saveToPantry(s) } else null,
            onLog = { name, scaled -> log(name, scaled) })
    }

    private fun saveToPantry(snack: SnackEntity) {
        val app = requireContext().applicationContext
        lifecycleScope.launch(Dispatchers.IO) {
            val saved = snack.copy(id = db.snackDao().insertSnackGetId(snack.copy(id = 0)).toInt())
            runCatching { FirebaseRepository.uploadCustomSnack(saved) }
            withContext(Dispatchers.Main) { Toast.makeText(app, "${snack.name} je ve špajzce", Toast.LENGTH_SHORT).show() }
        }
    }

    private fun scan() {
        hideKeyboard()
        GmsBarcodeScanning.getClient(requireContext()).startScan().addOnSuccessListener { barcode ->
            val code = barcode.rawValue ?: return@addOnSuccessListener
            if (!isAdded) return@addOnSuccessListener
            viewLifecycleOwner.lifecycleScope.launch {
                val product = BarcodeProductLookup.lookup(db, code, context?.applicationContext)
                if (!isAdded) return@launch
                if (product == null) {
                    Toast.makeText(requireContext(), "Produkt $code se nepodařilo dohledat", Toast.LENGTH_SHORT).show()
                    return@launch
                }
                val snack = QuickFood.fromScan(product)
                // ve špajzce už je? → rovnou ta (má uloženou porci)
                val existing = pantry.firstOrNull { SnackCatalog.normalize(it.name) == SnackCatalog.normalize(snack.name) }
                if (existing != null) openPortion(existing, null)
                else openPortion(snack, null, savable = true)
            }
        }
    }

    private fun hideKeyboard() {
        if (!::etSearch.isInitialized) return
        etSearch.clearFocus()
        context?.getSystemService(InputMethodManager::class.java)?.hideSoftInputFromWindow(etSearch.windowToken, 0)
    }

    // ── Seznam ──────────────────────────────────────────────────────────────

    private inner class RowsAdapter : ListAdapter<Row, RecyclerView.ViewHolder>(object : DiffUtil.ItemCallback<Row>() {
        override fun areItemsTheSame(a: Row, b: Row) = when {
            a is Row.Header && b is Row.Header -> a.kind == b.kind
            a is Row.Item && b is Row.Item -> a.food?.id == b.food?.id && (a.food != null || a.snack.id == b.snack.id)
            a is Row.Footer && b is Row.Footer -> true
            a is Row.Meal && b is Row.Meal -> a.meal.name == b.meal.name
            else -> false
        }
        override fun areContentsTheSame(a: Row, b: Row) = a == b
    }) {
        override fun getItemViewType(position: Int) = when (getItem(position)) {
            is Row.Header -> 0
            is Row.Item -> 1
            is Row.Footer -> 2
            is Row.Meal -> 3
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            if (viewType == 2) return object : RecyclerView.ViewHolder(TextView(parent.context).apply {
                layoutParams = RecyclerView.LayoutParams(-1, -2)
                val p = (8 * resources.displayMetrics.density).roundToInt()
                setPadding(p, p, p, p)
                gravity = android.view.Gravity.CENTER
                textSize = 10.5f; alpha = 0.55f
                setTextColor(ContextCompat.getColor(parent.context, R.color.brand_dark))
                text = FoodCatalog.ATTRIBUTION
            }) {}
            val layout = if (viewType == 0) R.layout.item_snack_header else R.layout.item_snack_row
            return object : RecyclerView.ViewHolder(LayoutInflater.from(parent.context).inflate(layout, parent, false)) {}
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            when (val row = getItem(position)) {
                is Row.Header -> bindHeader(holder.itemView, row)
                is Row.Item -> SnackRowBinder.bind(
                    holder.itemView, row.snack,
                    onClick = { openPortion(it, row.food) },
                    onQuickAdd = { holder.itemView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK); quickAdd(it) },
                    onLongClick = { openPortion(it, row.food) },
                    onFavorite = { snack ->
                        val app = requireContext().applicationContext
                        viewLifecycleOwner.lifecycleScope.launch { Favorites.toggle(app, snack) }
                    }
                )
                is Row.Footer -> Unit
                is Row.Meal -> {
                    SnackRowBinder.bind(holder.itemView, QuickFood.mealSnack(row.meal),
                        onClick = { openMeal(row.meal) },
                        onQuickAdd = {   // stejně jako minule, jedním klepnutím
                            holder.itemView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            logMeal(row.meal.name, row.meal.items)
                        },
                        onLongClick = { openMeal(row.meal) })
                    holder.itemView.findViewById<TextView>(R.id.tvSnackEmoji)?.text = "🍲"
                }
            }
        }
    }

    private fun bindHeader(v: View, row: Row.Header) {
        val color = ContextCompat.getColor(requireContext(),
            if (row.kind == QuickFood.Kind.FAVORITES || row.kind == QuickFood.Kind.FREQUENT) R.color.brand_accent_warm
            else if (row.kind == QuickFood.Kind.MEALS) R.color.brand_dark else R.color.brand_primary)
        v.findViewById<TextView>(R.id.tvHeaderEmoji).apply {
            text = row.kind.emoji
            backgroundTintList = android.content.res.ColorStateList.valueOf((0x2E shl 24) or (color and 0xFFFFFF))
        }
        v.findViewById<TextView>(R.id.tvSnackHeader).text = row.kind.title
        v.findViewById<TextView>(R.id.tvHeaderCount).text = row.count.toString()
        v.findViewById<View>(R.id.headerLine).backgroundTintList = android.content.res.ColorStateList.valueOf((0x40 shl 24) or (color and 0xFFFFFF))
        v.contentDescription = "${row.kind.title}, ${row.count}"
    }
}
