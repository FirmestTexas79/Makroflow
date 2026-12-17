package cz.uhk.macroflow.nutrition

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.addCallback
import androidx.core.content.ContextCompat
import androidx.core.widget.addTextChangedListener
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import cz.uhk.macroflow.R
import cz.uhk.macroflow.data.AppDatabase
import cz.uhk.macroflow.data.ConsumedSnackEntity
import cz.uhk.macroflow.data.SnackEntity
import cz.uhk.macroflow.energy.FoodEnergy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Složit jídlo ze surovin (docs/adr/0068). Každá surovina má krokování po 10 g, souhrn ukazuje
 * kcal a makra celého jídla; „Kolik sníš“ zapíše celé jídlo nebo jeho část. Recept z Fitness
 * receptů sem přijde předvyplněný přes [prefill] a uživatel ho upraví.
 */
class MealBuilderSheet(private val isPreSelected: Boolean = false) : BottomSheetDialogFragment() {

    private val db by lazy { AppDatabase.getDatabase(requireContext()) }

    data class Ingredient(
        val name: String,
        var weight: Float,
        val perGramP: Float,
        val perGramS: Float,
        val perGramT: Float,
        val perGramFiber: Float,
        val perGramKj: Float,
        /** Cukry, nasycené tuky, sůl na 1 g (docs/adr/0155); null = neznámé. */
        val perGramDetail: List<Float?> = listOf(null, null, null),
        /** „g“ nebo „ml“ a rychlé volby množství (docs/adr/0165). */
        val unit: String = "g",
        val presets: List<Amounts.Preset> = emptyList()
    ) {
        val kcal: Int get() = (perGramKj * weight / 4.184f).roundToInt()
    }

    private val ingredients = mutableListOf<Ingredient>()
    /** Potraviny z katalogu podle názvu – kvůli balení a tekutinám při přidání (docs/adr/0165). */
    private val catalogFoods = mutableMapOf<String, FoodCatalog.Food>()
    private var allPantrySnacks: List<SnackEntity> = emptyList()
    private lateinit var pantryAdapter: PantryAdapter
    private var portion = 1f
    private var prefillName: String? = null
    private var prefillBadge: String? = null
    private var prefillSub: String? = null
    private var staple = false

    /** Předvyplnění (recept): název, suroviny a štítek nad názvem. Volat před show(). */
    fun prefill(name: String, items: List<Ingredient>, badge: String = "RECEPT", sub: String? = null): MealBuilderSheet {
        prefillName = name; prefillBadge = badge; prefillSub = sub
        ingredients.clear(); ingredients += items
        return this
    }

    /** Režim „pevná položka dne“ (docs/adr/0069): neuloží se do deníku, ale do [DailyStaples]. */
    fun asStaple(): MealBuilderSheet { staple = true; return this }

    private fun c(id: Int) = ContextCompat.getColor(requireContext(), id)
    private fun dp(v: Number) = (v.toFloat() * resources.displayMetrics.density).toInt()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        inflater.inflate(R.layout.sheet_meal_builder, container, false)

    override fun onStart() {
        super.onStart()
        (dialog as? BottomSheetDialog)?.let { d ->
            d.findViewById<FrameLayout>(com.google.android.material.R.id.design_bottom_sheet)?.let { sheet ->
                sheet.setBackgroundColor(Color.TRANSPARENT)
                sheet.layoutParams = sheet.layoutParams.apply { height = (resources.displayMetrics.heightPixels * 0.92f).toInt() }
            }
            d.behavior.skipCollapsed = true
            d.behavior.state = BottomSheetBehavior.STATE_EXPANDED
            // Žádné zavření tahem ani klepnutím vedle – smazalo by rozdělané jídlo. Zavírá se křížkem.
            d.behavior.isDraggable = false
            d.setCanceledOnTouchOutside(false)
        }
    }

    /** Přepnutí mezi skládáním a výběrem ze špajzky (ta má vlastní křížek = zpět). */
    private fun showPantry(show: Boolean) {
        val v = view ?: return
        v.findViewById<View>(R.id.viewMealBuilder).visibility = if (show) View.GONE else View.VISIBLE
        v.findViewById<View>(R.id.viewPantrySearch).visibility = if (show) View.VISIBLE else View.GONE
        v.findViewById<View>(R.id.btnCloseMeal).visibility = if (show) View.GONE else View.VISIBLE
    }

    /** Křížek / tlačítko zpět: ze špajzky zpátky na skládání, jinak zavřít – s potvrzením, je-li co ztratit. */
    private fun requestClose() {
        val v = view ?: return
        if (v.findViewById<View>(R.id.viewPantrySearch).visibility == View.VISIBLE) {
            v.findViewById<EditText>(R.id.etPantrySearch).setText("")
            showPantry(false); return
        }
        val named = v.findViewById<EditText>(R.id.etMealName).text.isNotBlank() && prefillName == null
        if (ingredients.isEmpty() && !named) { dismiss(); return }
        android.app.AlertDialog.Builder(requireContext(), R.style.CustomAlertDialog)
            .setTitle("Zahodit rozdělané jídlo?")
            .setMessage("Suroviny, které jsi přidal, se neuloží.")
            .setPositiveButton("Zahodit") { _, _ -> dismiss() }
            .setNegativeButton("Pokračovat", null)
            .show()
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val etSearch = view.findViewById<EditText>(R.id.etPantrySearch)

        prefillName?.let { view.findViewById<EditText>(R.id.etMealName).setText(it) }
        prefillBadge?.let { view.findViewById<TextView>(R.id.tvMealBadge).text = it }
        prefillSub?.let { view.findViewById<TextView>(R.id.tvMealSub).text = it }
        if (staple) {
            view.findViewById<TextView>(R.id.tvMealBadge).text = "KAŽDÝ DEN"
            view.findViewById<EditText>(R.id.etMealName).hint = "Např. Proteinový shake"
            view.findViewById<TextView>(R.id.tvMealSub).text = "Pevná položka: plán dne s ní počítá každý den a zapíšeš ji jedním klepnutím."
            view.findViewById<TextView>(R.id.btnSaveMeal).text = "Uložit jako pevnou položku"
        }

        view.findViewById<MacroDonutView>(R.id.donutMeal).apply {
            trackColor = Color.parseColor("#26FEFAE0"); centerTextColor = c(R.color.brand_cream); ringWidthDp = 8f
        }

        pantryAdapter = PantryAdapter { snack ->
            addSnackAsIngredient(snack)
            showPantry(false)
            etSearch.setText("")
        }
        view.findViewById<RecyclerView>(R.id.rvPantryResults).apply {
            layoutManager = LinearLayoutManager(requireContext()); adapter = pantryAdapter
        }
        // oblíbené první (docs/adr/0162); živě – hvězdička i nově uložené suroviny se hned projeví
        viewLifecycleOwner.lifecycleScope.launch {
            db.snackDao().getAllSnacksSmart(System.currentTimeMillis()).collect { allPantrySnacks = it }
        }

        view.findViewById<View>(R.id.btnAddFromPantry).setOnClickListener {
            showPantry(true)
            pantryAdapter.updateList(allPantrySnacks)
            etSearch.requestFocus()
        }
        etSearch.addTextChangedListener { t ->
            val q = t.toString().trim()
            val pantryHits = if (q.isEmpty()) allPantrySnacks else allPantrySnacks.filter { SnackCatalog.matches(it, q) }
            pantryAdapter.updateList(pantryHits)
            // pod špajzkou katalog potravin (docs/adr/0155) – s krátkou prodlevou
            catalogJob?.cancel()
            if (FoodCatalog.tokens(q).isEmpty()) return@addTextChangedListener
            val app = requireContext().applicationContext
            catalogJob = viewLifecycleOwner.lifecycleScope.launch {
                kotlinx.coroutines.delay(180)
                val found = withContext(Dispatchers.IO) { FoodCatalogDb.search(app, q) }
                if (etSearch.text.toString().trim() != q) return@launch
                val freshFoods = FoodCatalog.withoutPantry(found, pantryHits.map { it.name })
                val fresh = freshFoods.map { f -> FoodCatalog.toSnack(f).also { catalogFoods[it.name] = f } }
                pantryAdapter.updateList(pantryHits + fresh)
            }
        }
        view.findViewById<View>(R.id.btnCustomIngredient).setOnClickListener { openCustom(null) }
        view.findViewById<View>(R.id.btnSearchCustom).setOnClickListener {
            openCustom(etSearch.text.toString().trim().takeIf { it.isNotEmpty() })
        }
        childFragmentManager.setFragmentResultListener(IngredientFormSheet.RESULT, viewLifecycleOwner) { _, b -> addCustom(b) }
        view.findViewById<View>(R.id.btnClosePantry).setOnClickListener {
            showPantry(false); etSearch.setText("")
        }
        view.findViewById<View>(R.id.btnScanIngredient).setOnClickListener { scan() }
        view.findViewById<View>(R.id.btnCloseMeal).setOnClickListener { requestClose() }
        (dialog as? androidx.activity.ComponentDialog)?.onBackPressedDispatcher?.addCallback(viewLifecycleOwner) { requestClose() }
        view.findViewById<View>(R.id.btnSaveMeal).setOnClickListener { saveFinalMeal(view) }

        renderPortions()
        renderIngredients()
    }

    // ── Vykreslení ──────────────────────────────────────────────────────────

    private fun renderIngredients() {
        val v = view ?: return
        val box = v.findViewById<LinearLayout>(R.id.llIngredients)
        box.removeAllViews()
        v.findViewById<View>(R.id.tvIngEmpty).visibility = if (ingredients.isEmpty()) View.VISIBLE else View.GONE
        ingredients.forEachIndexed { i, ing -> box.addView(ingredientRow(ing, i)) }
        renderTotals()
    }

    private fun ingredientRow(ing: Ingredient, index: Int): View {
        val ctx = requireContext()
        // karta suroviny: řádek s názvem a množstvím, pod ním rychlé volby (docs/adr/0165)
        val cardBox = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 0, 0, dp(4))
            background = GradientDrawable().apply {
                cornerRadius = dp(18).toFloat(); setColor(c(R.color.brand_dark_alpha05)); setStroke(dp(1), c(R.color.brand_dark_alpha10))
            }
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                .apply { if (index > 0) topMargin = dp(8) }
        }
        val row = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(10), dp(6), dp(6))
        }
        cardBox.addView(row)
        val info = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        info.addView(TextView(ctx).apply {
            text = ing.name; textSize = 14.5f; maxLines = 2; setTextColor(c(R.color.brand_dark))
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        })
        val macros = TextView(ctx).apply { textSize = 11.5f; setTextColor(c(R.color.brand_primary)) }
        fun macroText() = "${ing.kcal} kcal · B ${fmt(ing.perGramP * ing.weight)} · S ${fmt(ing.perGramS * ing.weight)} · T ${fmt(ing.perGramT * ing.weight)}"
        macros.text = macroText()
        info.addView(macros)
        row.addView(info, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        // krokování po 10 g
        val stepper = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            background = GradientDrawable().apply { cornerRadius = dp(100).toFloat(); setColor(c(R.color.brand_cream)) }
        }
        val et = EditText(ctx).apply {
            background = null; gravity = Gravity.CENTER; textSize = 15f; setTextColor(c(R.color.brand_dark))
            inputType = InputType.TYPE_CLASS_NUMBER; setSelectAllOnFocus(true); minEms = 2
            typeface = Typeface.create("sans-serif-black", Typeface.NORMAL)
            setText(ing.weight.roundToInt().toString())
            setPadding(0, 0, 0, 0)
        }
        val chips = mutableListOf<Pair<TextView, Float>>()
        fun paintChips() = chips.forEach { (tv, amount) ->
            val on = kotlin.math.abs(amount - ing.weight) < 0.5f
            tv.background = GradientDrawable().apply {
                cornerRadius = dp(100).toFloat(); setColor(c(if (on) R.color.brand_dark else R.color.brand_cream))
            }
            tv.setTextColor(c(if (on) R.color.brand_cream else R.color.brand_dark))
        }
        fun setWeight(w: Float) {
            ing.weight = w.coerceAtLeast(0f)
            macros.text = macroText(); renderTotals(); paintChips()
        }
        et.addTextChangedListener { t -> t.toString().toFloatOrNull()?.let { if (it != ing.weight) setWeight(it) } }
        fun stepBtn(icon: Int, desc: String, delta: Float) = ImageButton(ctx).apply {
            setImageResource(icon); contentDescription = desc
            background = null; setColorFilter(c(R.color.brand_dark)); setPadding(dp(8), dp(8), dp(8), dp(8))
            scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
            setOnClickListener {
                performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                val w = ((ing.weight + delta) / 10f).roundToInt() * 10f
                et.setText(w.coerceAtLeast(0f).roundToInt().toString())
            }
        }
        stepper.addView(stepBtn(R.drawable.ic_line_minus, "Ubrat 10 ${ing.unit}", -10f), LinearLayout.LayoutParams(dp(34), dp(34)))
        stepper.addView(et, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(34)))
        stepper.addView(TextView(ctx).apply { text = ing.unit; textSize = 12f; setTextColor(c(R.color.brand_primary)) })
        stepper.addView(stepBtn(R.drawable.ic_line_plus, "Přidat 10 ${ing.unit}", 10f), LinearLayout.LayoutParams(dp(34), dp(34)))
        row.addView(stepper, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            .apply { marginStart = dp(8) })

        row.addView(ImageButton(ctx).apply {
            setImageResource(R.drawable.ic_line_trash); contentDescription = "Odebrat ${ing.name}"
            background = null; setColorFilter(c(R.color.brand_accent_deep)); setPadding(dp(10), dp(10), dp(10), dp(10))
            setOnClickListener { ingredients.remove(ing); renderIngredients() }
        }, LinearLayout.LayoutParams(dp(40), dp(40)))

        if (ing.presets.isNotEmpty()) {
            val strip = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; setPadding(dp(12), 0, dp(12), dp(6)) }
            ing.presets.forEach { pr ->
                val tv = TextView(ctx).apply {
                    text = pr.label; textSize = 12.5f
                    typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                    setPadding(dp(12), dp(6), dp(12), dp(6))
                    contentDescription = "Nastavit ${pr.label}"
                    setOnClickListener {
                        performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        et.setText(Amounts.fmt(pr.amount))
                        setWeight(pr.amount)
                    }
                }
                chips += tv to pr.amount
                strip.addView(tv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                    .apply { marginEnd = dp(6) })
            }
            cardBox.addView(android.widget.HorizontalScrollView(ctx).apply {
                isHorizontalScrollBarEnabled = false
                addView(strip)
            })
            paintChips()
        }
        return cardBox
    }

    /** Volby „Kolik sníš“: celé jídlo nebo jeho část. */
    private fun renderPortions() {
        val box = view?.findViewById<LinearLayout>(R.id.llPortion) ?: return
        box.removeAllViews()
        listOf(1f to "Celé", 0.5f to "½", 1f / 3 to "⅓", 0.25f to "¼").forEachIndexed { i, (f, label) ->
            val on = kotlin.math.abs(f - portion) < 0.01f
            box.addView(TextView(requireContext()).apply {
                text = label; gravity = Gravity.CENTER; textSize = 14f
                typeface = Typeface.create("sans-serif-black", Typeface.NORMAL)
                setTextColor(if (on) c(R.color.brand_cream) else c(R.color.brand_dark))
                background = GradientDrawable().apply {
                    cornerRadius = dp(100).toFloat()
                    setColor(if (on) c(R.color.brand_dark) else c(R.color.brand_dark_alpha05))
                    if (!on) setStroke(dp(1), c(R.color.brand_dark_alpha12))
                }
                setOnClickListener { portion = f; it.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK); renderPortions(); renderTotals() }
            }, LinearLayout.LayoutParams(0, dp(42), 1f).apply { if (i > 0) marginStart = dp(6) })
        }
    }

    private data class Totals(val g: Float, val p: Float, val s: Float, val t: Float, val fiber: Float, val kj: Float,
                              val sugar: Float? = null, val satFat: Float? = null, val salt: Float? = null) {
        val kcal: Int get() = FoodEnergy.kjToKcal(kj.toDouble()).roundToInt()
    }

    private fun totals(k: Float = portion) = Totals(
        ingredients.sumOf { it.weight.toDouble() }.toFloat() * k,
        ingredients.sumOf { (it.perGramP * it.weight).toDouble() }.toFloat() * k,
        ingredients.sumOf { (it.perGramS * it.weight).toDouble() }.toFloat() * k,
        ingredients.sumOf { (it.perGramT * it.weight).toDouble() }.toFloat() * k,
        ingredients.sumOf { (it.perGramFiber * it.weight).toDouble() }.toFloat() * k,
        ingredients.sumOf { (it.perGramKj * it.weight).toDouble() }.toFloat() * k,
        detailSum(0, k), detailSum(1, k), detailSum(2, k)
    )

    /** Součet známých hodnot detailu (surovina bez údaje se nepočítá); null, když ji nezná žádná surovina. */
    private fun detailSum(i: Int, k: Float): Float? {
        val known = ingredients.mapNotNull { ing -> ing.perGramDetail[i]?.let { it * ing.weight } }
        return if (known.isEmpty()) null else known.sum() * k
    }

    private fun renderTotals() {
        val v = view ?: return
        val t = totals()
        v.findViewById<MacroDonutView>(R.id.donutMeal).apply {
            setMacros(t.p, t.s, t.t); centerText = t.kcal.toString(); centerSub = "kcal"; invalidate()
        }
        val box = v.findViewById<LinearLayout>(R.id.llMealTotals)
        box.removeAllViews()
        val onDark = listOf(Color.parseColor("#B5C47A"), Color.parseColor("#E9B072"), Color.parseColor("#E8955A"), Color.parseColor("#D9D3B0"))
        box.addView(TextView(requireContext()).apply {
            text = "${t.g.roundToInt()} g" + if (portion < 1f) " · část z ${totals(1f).g.roundToInt()} g" else ""
            textSize = 12f; setTextColor(Color.parseColor("#B3FEFAE0"))
        })
        listOf("Bílkoviny" to t.p, "Sacharidy" to t.s, "Tuky" to t.t, "Vláknina" to t.fiber).forEachIndexed { i, (n, g) ->
            box.addView(LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(5), 0, 0)
                addView(TextView(context).apply { text = n; textSize = 13f; setTextColor(onDark[i]) }, LinearLayout.LayoutParams(0, -2, 1f))
                addView(TextView(context).apply {
                    text = "${fmt(g)} g"; textSize = 13f; setTextColor(c(R.color.brand_cream))
                    typeface = Typeface.create("sans-serif-black", Typeface.NORMAL)
                })
            })
        }
    }

    private fun fmt(v: Float) = if (v >= 10f) v.roundToInt().toString() else String.format(Locale.US, "%.1f", v).replace('.', ',').removeSuffix(",0")

    // ── Suroviny ────────────────────────────────────────────────────────────

    private var catalogJob: kotlinx.coroutines.Job? = null

    /** Vlastní surovina – ručně nebo z fotky nutriční tabulky (docs/adr/0156). */
    private fun openCustom(name: String?) {
        if (childFragmentManager.findFragmentByTag(IngredientFormSheet.TAG) != null) return
        IngredientFormSheet.newInstance(name).show(childFragmentManager, IngredientFormSheet.TAG)
    }

    private fun addCustom(b: Bundle) {
        val name = b.getString(IngredientFormSheet.NAME) ?: return
        val grams = b.getFloat(IngredientFormSheet.GRAMS)
        val v = b.getFloatArray(IngredientFormSheet.PER100) ?: return
        fun opt(i: Int) = v[i].takeIf { !it.isNaN() }
        val kj = v[0] * FoodEnergy.KJ_PER_KCAL.toFloat()
        ingredients += Ingredient(name, grams, v[1] / 100f, v[2] / 100f, v[3] / 100f, v[4] / 100f, kj / 100f,
            listOf(opt(5), opt(6), opt(7)).map { it?.div(100f) },
            unit = Amounts.unitFor(name),
            presets = Amounts.presets(FoodCategory.of(name, "${grams}g"), Amounts.unitFor(name), grams, "porce"))
        showPantry(false)
        view?.findViewById<EditText>(R.id.etPantrySearch)?.setText("")
        renderIngredients()
        if (b.getBoolean(IngredientFormSheet.SAVE)) {
            val snack = SnackEntity(name = name, weight = "100g", p = v[1], s = v[2], t = v[3], isPre = isPreSelected,
                energyKj = kj, fiber = v[4], sugar = opt(5), satFat = opt(6), salt = opt(7))
            val app = requireContext().applicationContext
            lifecycleScope.launch(Dispatchers.IO) {
                val id = db.snackDao().insertSnackGetId(snack).toInt()
                runCatching { cz.uhk.macroflow.data.FirebaseRepository.uploadCustomSnack(snack.copy(id = id)) }
                withContext(Dispatchers.Main) { cz.uhk.macroflow.pokemon.skills.ui.GameToast.say(app, "$name je i ve špajzce", skin = cz.uhk.macroflow.pokemon.skills.ui.GameToast.Skin.PAPER) }
            }
        }
    }

    private fun addSnackAsIngredient(snack: SnackEntity) {
        val grams = SnackCatalog.portionGrams(snack.weight).takeIf { it > 0f } ?: 100f
        val kjPerGram = if (snack.energyKj > 0.1f) snack.energyKj / grams
            else FoodEnergy.kj(snack.p, snack.s, snack.t, snack.fiber) / grams
        // balení z katalogu („balení 140 g“), u špajzky uložená porce (docs/adr/0165)
        val food = if (snack.id == 0) catalogFoods[snack.name] else null
        val unit = if (food?.liquid == true) "ml" else Amounts.unitFor(snack.name, snack.weight)
        val presets = if (food?.packageG != null) Amounts.presets(SnackCatalog.categoryOf(snack), unit, food.packageG, "balení")
            else Amounts.presets(SnackCatalog.categoryOf(snack), unit, grams, if (food != null) "porce" else "balení")
        ingredients += Ingredient(snack.name, grams, snack.p / grams, snack.s / grams, snack.t / grams, snack.fiber / grams, kjPerGram,
            listOf(snack.sugar, snack.satFat, snack.salt).map { it?.div(grams) }, unit, presets)
        renderIngredients()
    }

    private fun scan() {
        GmsBarcodeScanning.getClient(requireContext()).startScan().addOnSuccessListener { barcode ->
            val code = barcode.rawValue ?: return@addOnSuccessListener
            lifecycleScope.launch {
                val product = BarcodeProductLookup.lookup(db, code, context?.applicationContext)
                if (product == null) {
                    context?.let { cz.uhk.macroflow.pokemon.skills.ui.GameToast.say(it, "Produkt $code se nepodařilo dohledat", skin = cz.uhk.macroflow.pokemon.skills.ui.GameToast.Skin.PAPER) }
                    return@launch
                }
                val unit = if (product.liquid) "ml" else Amounts.unitFor(product.name)
                val amount = Amounts.default(product.packageG, product.liquid, null)
                ingredients += Ingredient(product.name, amount, product.proteins100g / 100f, product.carbs100g / 100f,
                    product.fat100g / 100f, product.fiber100g / 100f, product.energyKj100g / 100f,
                    listOf(product.sugars100g, product.satFat100g, product.salt100g).map { it?.div(100f) }, unit,
                    Amounts.presets(FoodCategory.of(product.name, "100$unit"), unit, product.packageG, "balení"))
                renderIngredients()
            }
        }
    }

    private fun saveFinalMeal(root: View) {
        val mealName = root.findViewById<EditText>(R.id.etMealName).text.toString().trim()
        if (mealName.isEmpty()) { cz.uhk.macroflow.pokemon.skills.ui.GameToast.say(requireContext(), "Pojmenuj jídlo", skin = cz.uhk.macroflow.pokemon.skills.ui.GameToast.Skin.PAPER); return }
        if (ingredients.isEmpty()) { cz.uhk.macroflow.pokemon.skills.ui.GameToast.say(requireContext(), "Přidej aspoň jednu surovinu", skin = cz.uhk.macroflow.pokemon.skills.ui.GameToast.Skin.PAPER); return }
        val t = totals()
        if (staple) {
            cz.uhk.macroflow.nutrition.plan.DailyStaples.add(requireContext(),
                MealRepeat.Item(mealName, t.p, t.s, t.t, t.kcal, t.kj, t.fiber, "", t.sugar, t.satFat, t.salt))
            root.performHapticFeedback(cz.uhk.macroflow.common.Haptics.CONFIRM)
            parentFragmentManager.setFragmentResult(cz.uhk.macroflow.nutrition.plan.DayPlanSheet.REFRESH, Bundle())
            dismiss(); return
        }
        val entity = ConsumedSnackEntity(
            date = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()),
            time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()),
            name = mealName,
            p = t.p, s = t.s, t = t.t, fiber = t.fiber, energyKj = t.kj,
            calories = t.kcal, sugar = t.sugar, satFat = t.satFat, salt = t.salt,
            grams = t.g,
            // suroviny ve snědeném množství – „Zopakovat jídlo“ je pak ukáže a dovolí upravit (docs/adr/0156)
            parts = MealRepeat.encodeParts(ingredients.map { ing ->
                val g = ing.weight * portion
                MealRepeat.Part(ing.name, g, ing.perGramP * g, ing.perGramS * g, ing.perGramT * g, ing.perGramFiber * g,
                    ing.perGramKj * g, ing.perGramKj * g / 4.184f,
                    ing.perGramDetail[0]?.times(g), ing.perGramDetail[1]?.times(g), ing.perGramDetail[2]?.times(g))
            }),
            mealContext = if (isPreSelected) "PRE_WORKOUT" else "POST_WORKOUT"
        )
        root.performHapticFeedback(cz.uhk.macroflow.common.Haptics.CONFIRM)
        val app = requireContext().applicationContext
        lifecycleScope.launch(Dispatchers.IO) {
            FoodLog.insert(app, entity)   // lokálně i do cloudu
            withContext(Dispatchers.Main) {
                cz.uhk.macroflow.pokemon.skills.ui.GameToast.say(app, "$mealName · ${t.kcal} kcal zapsáno", skin = cz.uhk.macroflow.pokemon.skills.ui.GameToast.Skin.PAPER)
                if (isAdded) dismiss()
            }
        }
    }

    // ── Spíž ────────────────────────────────────────────────────────────────

    private inner class PantryAdapter(private val onSelect: (SnackEntity) -> Unit) : RecyclerView.Adapter<PantryAdapter.VH>() {
        private val list = mutableListOf<SnackEntity>()
        fun updateList(newList: List<SnackEntity>) { list.clear(); list.addAll(newList); notifyDataSetChanged() }
        inner class VH(v: View) : RecyclerView.ViewHolder(v)
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
            VH(LayoutInflater.from(parent.context).inflate(R.layout.item_snack_row, parent, false))
        override fun onBindViewHolder(h: VH, pos: Int) {
            // Stejný řádek jako ve Snacích; klepnutí i „+“ přidá surovinu do jídla
            SnackRowBinder.bind(h.itemView, list[pos], onClick = onSelect, onQuickAdd = onSelect,
                onFavorite = { s ->
                    val app = requireContext().applicationContext
                    viewLifecycleOwner.lifecycleScope.launch {
                        val u = Favorites.toggle(app, s)
                        val i = list.indexOf(s)
                        if (i >= 0) { list[i] = u; notifyItemChanged(i) }
                    }
                })
        }
        override fun getItemCount() = list.size
    }
}
