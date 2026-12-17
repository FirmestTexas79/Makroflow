package cz.uhk.macroflow.nutrition

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.view.LayoutInflater
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import cz.uhk.macroflow.R
import cz.uhk.macroflow.common.SheetChrome
import cz.uhk.macroflow.data.AppDatabase
import cz.uhk.macroflow.data.ConsumedSnackEntity
import cz.uhk.macroflow.data.FirebaseRepository
import cz.uhk.macroflow.data.MealTemplateEntity
import cz.uhk.macroflow.nutrition.MealRepeat.Item
import cz.uhk.macroflow.nutrition.MealRepeat.Kind
import kotlinx.coroutines.flow.first
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.TextStyle
import java.util.Locale

/** Data pro „Zopakovat jídlo“ – převod mezi záznamy a [MealRepeat.Item], zápis a šablony. */
object MealRepeatRepository {

    private fun db(ctx: Context) = AppDatabase.getDatabase(ctx)

    fun toItem(e: ConsumedSnackEntity) = Item(e.name, e.p, e.s, e.t, e.calories, e.energyKj, e.fiber, e.time, e.sugar, e.satFat, e.salt, e.grams, e.parts)

    /** Moje jídla – složená jídla se surovinami, každé v poslední podobě (docs/adr/0164). */
    suspend fun myMeals(ctx: Context): List<MealRepeat.MyMeal> = withContext(Dispatchers.IO) {
        mine(db(ctx).consumedSnackDao().composedMeals().first(), db(ctx).mealTemplateDao().allSync())
    }

    /** Moje jídla ze zápisů a uložených jídel (šablony MEAL, docs/adr/0166). */
    fun mine(composed: List<ConsumedSnackEntity>, templates: List<MealTemplateEntity>): List<MealRepeat.MyMeal> =
        MealRepeat.myMeals(composed.map { it.date to toItem(it) },
            templates.filter { it.kind == Kind.MEAL.name }.map { t ->
                MealRepeat.savedMeal(t.name, MealRepeat.decode(t.items), t.lastUsedAt, t.createdAt)
            }.filter { it.items.isNotEmpty() })

    suspend fun itemsFor(ctx: Context, date: LocalDate): List<Item> = withContext(Dispatchers.IO) {
        db(ctx).consumedSnackDao().getConsumedByDateSync(date.toString()).map(::toItem)
    }

    /** Zapíše položky na dnešek; vrací timestampy (pro „Zpět“). */
    suspend fun log(ctx: Context, items: List<Item>, keepTimes: Boolean): List<Long> = withContext(Dispatchers.IO) {
        val now = LocalTime.now()
        val nowTime = String.format(Locale.US, "%02d:%02d", now.hour, now.minute)
        val base = System.currentTimeMillis()
        MealRepeat.relog(items, nowTime, keepTimes).mapIndexed { i, it ->
            val e = ConsumedSnackEntity(
                timestamp = base + i, date = LocalDate.now().toString(), time = it.time, name = it.name,
                p = it.p, s = it.s, t = it.t, calories = it.calories, energyKj = it.energyKj, fiber = it.fiber,
                sugar = it.sugar, satFat = it.satFat, salt = it.salt, grams = it.grams, parts = it.parts
            )
            FoodLog.insert(ctx, e)
            e.timestamp
        }
    }

    suspend fun undo(ctx: Context, timestamps: List<Long>) = timestamps.forEach { FoodLog.remove(ctx, it) }

    suspend fun templates(ctx: Context): List<MealTemplateEntity> = withContext(Dispatchers.IO) {
        db(ctx).mealTemplateDao().allSync().sortedWith(compareByDescending<MealTemplateEntity> { it.lastUsedAt }.thenByDescending { it.createdAt })
    }

    suspend fun saveTemplate(ctx: Context, name: String, kind: Kind, items: List<Item>) = withContext(Dispatchers.IO) {
        val t = MealTemplateEntity(createdAt = System.currentTimeMillis(), name = name, kind = kind.name, items = MealRepeat.encode(items))
        db(ctx).mealTemplateDao().upsert(t)
        runCatching { FirebaseRepository.uploadMealTemplate(t) }
    }

    suspend fun updateTemplate(ctx: Context, t: MealTemplateEntity, name: String, items: List<Item>) = withContext(Dispatchers.IO) {
        val u = t.copy(name = name, items = MealRepeat.encode(items))
        db(ctx).mealTemplateDao().upsert(u)
        runCatching { FirebaseRepository.uploadMealTemplate(u) }
    }

    suspend fun deleteTemplate(ctx: Context, t: MealTemplateEntity) = withContext(Dispatchers.IO) {
        db(ctx).mealTemplateDao().delete(t.createdAt)
        runCatching { FirebaseRepository.deleteMealTemplate(t.createdAt) }
    }

    suspend fun markUsed(ctx: Context, t: MealTemplateEntity) = withContext(Dispatchers.IO) {
        val used = t.copy(lastUsedAt = System.currentTimeMillis())
        db(ctx).mealTemplateDao().upsert(used)
        runCatching { FirebaseRepository.uploadMealTemplate(used) }
    }
}

/**
 * Panel „Zopakovat jídlo“ (docs/adr/0027, vzhled a úprava 0156): uložené šablony a jídla
 * za posledních 7 dní, po dnech v kartách. Klepnutí otevře [RepeatEditSheet] – jídlo rozepsané
 * na suroviny a váhy, které jde před zápisem upravit. Záložka uloží šablonu.
 * [onLogged] dostane popis a timestampy nových záznamů (Snackbar se „Zpět“).
 */
class MealRepeatSheet(
    private val fragment: Fragment,
    /** true = jen „Moje jídla“ (karta ve Snackách, docs/adr/0164). */
    private val mineOnly: Boolean = false,
    private val onLogged: (label: String, kcal: Int, timestamps: List<Long>) -> Unit
) {
    private val ctx: Context get() = fragment.requireContext()
    private val app: Context get() = ctx.applicationContext
    private lateinit var dialog: BottomSheetDialog
    private lateinit var content: LinearLayout

    fun show() {
        dialog = BottomSheetDialog(ctx)
        val v = LayoutInflater.from(ctx).inflate(R.layout.sheet_meal_repeat, null)
        content = v.findViewById(R.id.llRepeatContent)
        dialog.setContentView(v)
        SheetChrome.expand(dialog)
        if (mineOnly) SheetChrome.header(v, "Moje jídla", "Klepni na jídlo, uprav váhy surovin a přidej na dnešek") { dialog.dismiss() }
        else SheetChrome.header(v, "Zopakovat jídlo", "Vyber jídlo – před přidáním ho můžeš upravit") { dialog.dismiss() }
        dialog.show()
        reload()
    }

    private fun reload() {
        fragment.viewLifecycleOwner.lifecycleScope.launch {
            if (mineOnly) { renderMine(MealRepeatRepository.myMeals(app)); return@launch }
            val templates = MealRepeatRepository.templates(app)
            val today = LocalDate.now()
            val days = (0..7).map { today.minusDays(it.toLong()) }.map { it to MealRepeatRepository.itemsFor(app, it) }
            render(templates, days)
        }
    }

    private fun c(id: Int) = ctx.getColor(id)

    private fun render(templates: List<MealTemplateEntity>, days: List<Pair<LocalDate, List<Item>>>) {
        content.removeAllViews()
        val inflater = LayoutInflater.from(ctx)

        // ── Šablony ──
        section(inflater, "ULOŽENÁ JÍDLA", null, null)
        if (templates.isEmpty()) {
            content.addView(note("Zatím žádná. Ulož si jídlo nebo celý den záložkou u něj níže – pak ho tu najdeš navrchu."))
        } else {
            val card = card()
            templates.forEachIndexed { i, t ->
                val items = MealRepeat.decode(t.items)
                val isDay = t.kind == Kind.DAY.name
                row(inflater, card, i > 0, if (isDay) "📅" else "⭐", R.color.brand_accent_warm_alpha30,
                    t.name + if (isDay) "  · celý den" else "", items, onSave = null,
                    onEdit = { editTemplate(t, items, isDay) },
                    onClick = { edit(t.name, items, keepTimes = isDay) { MealRepeatRepository.markUsed(app, t) } },
                    onLongClick = { confirmDelete(t) })
            }
            content.addView(card)
            content.addView(note("Tužkou šablonu upravíš, podržením ji smažeš"))
        }

        // ── Posledních 7 dní ──
        val saved = templates.map { it.kind to it.items }.toSet()
        val nonEmpty = days.filter { it.second.isNotEmpty() }
        if (nonEmpty.isEmpty()) content.addView(note("Za posledních 7 dní nic zapsaného."))
        nonEmpty.forEach { (date, items) ->
            val label = dayLabel(date) + " · ${MealRepeat.totalKcal(items)} kcal"
            section(inflater, label,
                onAddDay = null,                       // tlačítko „Celý den“ zrušeno (21/12/10); celý den jde uložit záložkou
                onSaveDay = if ((Kind.DAY.name to MealRepeat.encode(items)) in saved) null else { { askName(Kind.DAY, MealRepeat.defaultName(Kind.DAY, null, date.dayOfMonth, date.monthValue), items) } })
            val card = card()
            MealRepeat.meals(items).forEachIndexed { i, meal ->
                row(inflater, card, i > 0, meal.time.ifEmpty { "–" }, slotColor(meal.time), meal.label, meal.items,
                    onSave = if ((Kind.MEAL.name to MealRepeat.encode(meal.items)) in saved) null else
                        { { askName(Kind.MEAL, MealRepeat.defaultName(Kind.MEAL, meal.label, date.dayOfMonth, date.monthValue), meal.items) } },
                    onClick = { edit(meal.label, meal.items, keepTimes = false) },
                    onLongClick = null)
            }
            content.addView(card)
        }
    }

    /** Moje jídla: složená jídla se surovinami, klepnutí = úprava vah a zápis (docs/adr/0164). */
    private fun renderMine(meals: List<MealRepeat.MyMeal>) {
        content.removeAllViews()
        val inflater = LayoutInflater.from(ctx)
        if (meals.isEmpty()) {
            content.addView(note("Zatím žádné. Jídlo složené ve „Složit jídlo“ se tu objeví i se surovinami a váhami – " +
                "příště ho jen klepneš, upravíš a přidáš."))
            return
        }
        section(inflater, "SLOŽENÁ JÍDLA · ${meals.size}", null, null)
        val card = card()
        meals.forEachIndexed { i, m ->
            val items = m.items
            val d = runCatching { LocalDate.parse(m.lastDate) }.getOrNull()
            val last = d?.let { (if (m.saved) "uloženo " else "naposledy ") + dayLabel(it).lowercase(Locale("cs")) + if (m.times > 1) " · ${m.times}×" else "" }
            val n = items.singleOrNull()?.let { MealRepeat.decodeParts(it.parts).size }?.takeIf { it > 0 } ?: items.size
            val stats = "$n " + (when (n) { 1 -> "surovina"; in 2..4 -> "suroviny"; else -> "surovin" }) +
                " · ${m.kcal} kcal · ${items.sumOf { it.p.toDouble() }.roundToInt()} g B" + (last?.let { " · $it" } ?: "")
            row(inflater, card, i > 0, if (m.saved) "⭐" else "🍲", if (m.saved) R.color.brand_accent_warm_alpha30 else R.color.brand_primary_alpha20,
                m.name, items,
                onSave = if (m.saved) null else { { askName(Kind.MEAL, m.name, items) } },
                onClick = { edit(m.name, items, keepTimes = false) },
                onLongClick = null,
                itemsText = MealRepeat.mealText(m), statsText = stats)
        }
        content.addView(card)
        content.addView(note("Jídlo z lednice (uvařené dopředu)? Otevři ho a nahoře zvol, kolik z něj sníš – celé, ½, ⅓, ¼. " +
            "Starší jídla zapsaná bez surovin tu nejsou – stačí je jednou složit znovu nebo uložit záložkou."))
    }

    /** Barva dlaždice s časem podle denní doby (ráno světlá, večer tmavší). */
    private fun slotColor(time: String): Int {
        val m = MealRepeat.minutes(time) ?: return R.color.brand_dark_alpha10
        return when (MealRepeat.slotOf(m)) {
            MealRepeat.Slot.BREAKFAST, MealRepeat.Slot.SNACK_AM -> R.color.brand_accent_warm_alpha30
            MealRepeat.Slot.LUNCH, MealRepeat.Slot.SNACK_PM -> R.color.brand_primary_alpha20
            else -> R.color.brand_dark_alpha20
        }
    }

    private fun note(text: String) = TextView(ctx).apply {
        this.text = text
        textSize = 12f; alpha = 0.65f; setTextColor(c(R.color.brand_dark))
        setPadding(dp(6), dp(6), dp(6), dp(2))
    }

    private fun card() = LinearLayout(ctx).apply {
        orientation = LinearLayout.VERTICAL
        background = GradientDrawable().apply {
            cornerRadius = dp(22).toFloat(); setColor(c(R.color.profile_card)); setStroke(dp(1), c(R.color.brand_dark_alpha12))
        }
        clipToOutline = true
    }

    private fun section(inflater: LayoutInflater, title: String, onAddDay: (() -> Unit)?, onSaveDay: (() -> Unit)?) {
        val h = inflater.inflate(R.layout.item_repeat_day, content, false)
        h.findViewById<TextView>(R.id.tvRepeatDay).text = title.uppercase(Locale("cs"))
        h.findViewById<View>(R.id.btnRepeatDayAdd).apply {
            visibility = if (onAddDay != null) View.VISIBLE else View.GONE
            setOnClickListener { onAddDay?.invoke() }
        }
        h.findViewById<View>(R.id.btnRepeatDaySave).apply {
            visibility = if (onSaveDay != null) View.VISIBLE else View.GONE
            setOnClickListener { onSaveDay?.invoke() }
        }
        content.addView(h)
    }

    private fun row(
        inflater: LayoutInflater, card: LinearLayout, divider: Boolean, badge: String, badgeColor: Int,
        title: String, items: List<Item>,
        onSave: (() -> Unit)?, onClick: () -> Unit, onLongClick: (() -> Unit)?,
        itemsText: String? = null, statsText: String? = null,
        onEdit: (() -> Unit)? = null
    ) {
        if (divider) card.addView(View(ctx).apply {
            setBackgroundColor(c(R.color.brand_dark_alpha10))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1)).apply { marginStart = dp(74) }
        })
        val r = inflater.inflate(R.layout.item_repeat_meal, card, false)
        r.findViewById<TextView>(R.id.tvRepeatBadge).apply {
            text = badge
            backgroundTintList = android.content.res.ColorStateList.valueOf(c(badgeColor))
        }
        r.findViewById<TextView>(R.id.tvRepeatTitle).text = title
        r.findViewById<TextView>(R.id.tvRepeatItems).text = itemsText ?: items.joinToString(", ") { it.name }
        r.findViewById<TextView>(R.id.tvRepeatStats).text = statsText ?: MealRepeat.describe(items)
        r.findViewById<android.widget.ImageButton>(R.id.btnRepeatSave).apply {
            visibility = if (onSave != null || onEdit != null) View.VISIBLE else View.GONE
            if (onEdit != null) { setImageResource(R.drawable.ic_line_pencil); contentDescription = "Upravit šablonu" }
            setOnClickListener { (onEdit ?: onSave)?.invoke() }
        }
        r.setOnClickListener { onClick() }
        onLongClick?.let { l -> r.setOnLongClickListener { l(); true } }
        r.contentDescription = "$title, ${MealRepeat.describe(items)}. Klepnutím otevřeš úpravu před přidáním."
        card.addView(r)
    }

    /** Úprava surovin a vah před zápisem; [before] se zavolá při zápisu (např. označení šablony). */
    private fun edit(label: String, items: List<Item>, keepTimes: Boolean, before: (suspend () -> Unit)? = null) {
        if (items.isEmpty()) return
        RepeatEditSheet(ctx, label, items) { edited ->
            fragment.viewLifecycleOwner.lifecycleScope.launch {
                before?.invoke()
                val ts = MealRepeatRepository.log(app, edited, keepTimes)
                dialog.dismiss()
                onLogged(label, MealRepeat.totalKcal(edited), ts)
            }
        }.show()
    }

    /** Úprava uložené šablony: suroviny a váhy se mění v panelu, název se zeptá při uložení. */
    private fun editTemplate(t: MealTemplateEntity, items: List<Item>, isDay: Boolean) {
        if (items.isEmpty()) return
        RepeatEditSheet(ctx, t.name, items, onDeleteTemplate = { confirmDelete(t) }, onSaveTemplate = { edited ->
            val input = EditText(ctx).apply {
                setText(t.name); setSelection(text.length)
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                maxLines = 1
            }
            val box = FrameLayout(ctx).apply { setPadding(dp(20), dp(8), dp(20), 0); addView(input) }
            MaterialAlertDialogBuilder(ctx)
                .setTitle("Uložit změny šablony")
                .setMessage(MealRepeat.describe(edited))
                .setView(box)
                .setPositiveButton("Uložit") { _, _ ->
                    val name = input.text.toString().trim().ifEmpty { t.name }
                    fragment.viewLifecycleOwner.lifecycleScope.launch {
                        MealRepeatRepository.updateTemplate(app, t, name, edited)
                        cz.uhk.macroflow.pokemon.skills.ui.GameToast.say(app, "Šablona „$name“ upravena", skin = cz.uhk.macroflow.pokemon.skills.ui.GameToast.Skin.PAPER)
                        reload()
                    }
                }
                .setNeutralButton("Jako novou") { _, _ ->
                    val typed = input.text.toString().trim().ifEmpty { t.name }
                    val name = if (typed.equals(t.name, ignoreCase = true)) "$typed (kopie)" else typed
                    fragment.viewLifecycleOwner.lifecycleScope.launch {
                        MealRepeatRepository.saveTemplate(app, name, if (isDay) Kind.DAY else Kind.MEAL, edited)
                        cz.uhk.macroflow.pokemon.skills.ui.GameToast.say(app, "Uložena nová šablona „$name“", skin = cz.uhk.macroflow.pokemon.skills.ui.GameToast.Skin.PAPER)
                        reload()
                    }
                }
                .setNegativeButton("Zrušit", null)
                .show()
        }) { edited ->
            fragment.viewLifecycleOwner.lifecycleScope.launch {
                MealRepeatRepository.markUsed(app, t)
                val ts = MealRepeatRepository.log(app, edited, isDay)
                dialog.dismiss()
                onLogged(t.name, MealRepeat.totalKcal(edited), ts)
            }
        }.show()
    }

    private fun askName(kind: Kind, suggestion: String, items: List<Item>) {
        val input = EditText(ctx).apply {
            setText(suggestion); setSelection(text.length)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            maxLines = 1
        }
        val box = FrameLayout(ctx).apply { setPadding(dp(20), dp(8), dp(20), 0); addView(input) }
        MaterialAlertDialogBuilder(ctx)
            .setTitle(if (kind == Kind.DAY) "Uložit celý den" else "Uložit jídlo")
            .setMessage(MealRepeat.describe(items))
            .setView(box)
            .setPositiveButton("Uložit") { _, _ ->
                val name = input.text.toString().trim().ifEmpty { suggestion }
                fragment.viewLifecycleOwner.lifecycleScope.launch {
                    // stejný název a druh = přepsat, ne zakládat druhou kopii
                    val same = MealRepeatRepository.templates(app).firstOrNull { it.kind == kind.name && it.name.equals(name, ignoreCase = true) }
                    if (same == null) {
                        MealRepeatRepository.saveTemplate(app, name, kind, items)
                        cz.uhk.macroflow.pokemon.skills.ui.GameToast.say(app, "Šablona „$name“ uložena", skin = cz.uhk.macroflow.pokemon.skills.ui.GameToast.Skin.PAPER)
                        reload()
                    } else MaterialAlertDialogBuilder(ctx)
                        .setTitle("Šablona „${same.name}“ už existuje")
                        .setMessage("Přepsat ji tímhle jídlem?")
                        .setPositiveButton("Přepsat") { _, _ ->
                            fragment.viewLifecycleOwner.lifecycleScope.launch {
                                MealRepeatRepository.updateTemplate(app, same, same.name, items)
                                cz.uhk.macroflow.pokemon.skills.ui.GameToast.say(app, "Šablona „${same.name}“ přepsána", skin = cz.uhk.macroflow.pokemon.skills.ui.GameToast.Skin.PAPER)
                                reload()
                            }
                        }
                        .setNegativeButton("Zrušit", null)
                        .show()
                }
            }
            .setNegativeButton("Zrušit", null)
            .show()
    }

    private fun confirmDelete(t: MealTemplateEntity) {
        MaterialAlertDialogBuilder(ctx)
            .setTitle("Smazat šablonu „${t.name}“?")
            .setMessage("Zapsaná jídla zůstanou, smaže se jen šablona.")
            .setPositiveButton("Smazat") { _, _ ->
                fragment.viewLifecycleOwner.lifecycleScope.launch { MealRepeatRepository.deleteTemplate(app, t); reload() }
            }
            .setNegativeButton("Zrušit", null)
            .show()
    }

    private fun dayLabel(d: LocalDate): String {
        val today = LocalDate.now()
        return when (d) {
            today -> "Dnes"
            today.minusDays(1) -> "Včera"
            today.minusDays(2) -> "Předevčírem"
            else -> d.dayOfWeek.getDisplayName(TextStyle.FULL, Locale("cs")).replaceFirstChar { it.uppercase() } +
                " ${d.dayOfMonth}. ${d.monthValue}."
        }
    }

    private fun dp(v: Int) = (v * ctx.resources.displayMetrics.density).toInt()
}
