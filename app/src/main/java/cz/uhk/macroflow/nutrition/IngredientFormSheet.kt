package cz.uhk.macroflow.nutrition

import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.core.os.bundleOf
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.checkbox.MaterialCheckBox
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import cz.uhk.macroflow.R
import cz.uhk.macroflow.common.Premium
import cz.uhk.macroflow.common.SheetChrome
import cz.uhk.macroflow.energy.FoodEnergy
import java.io.File
import java.util.Locale

/**
 * Vlastní surovina do „Složit jídlo“ (docs/adr/0156): název, kolik gramů jde do jídla a hodnoty
 * na 100 g – opsané ručně, nebo přečtené z fotky nutriční tabulky (ML Kit na telefonu, bez internetu,
 * hodnoty vybere [LabelOcr]). Výsledek jde rodiči přes Fragment Result [RESULT].
 */
class IngredientFormSheet : BottomSheetDialogFragment() {

    companion object {
        const val RESULT = "ingredient_form"
        const val NAME = "name"; const val GRAMS = "grams"; const val PER100 = "per100"; const val SAVE = "save"
        /** Pořadí hodnot v [PER100]: kcal, B, S, T, vláknina, cukry, nasycené, sůl (NaN = neznámé). */
        const val TAG = "IngredientForm"
        private const val ARG_NAME = "arg_name"
        private const val ARG_LOG = "arg_log"

        fun newInstance(name: String? = null) = IngredientFormSheet().apply { arguments = bundleOf(ARG_NAME to name) }

        /** Nová potravina rovnou do deníku (rychlé přidání – tyčinka koupená cestou z gymu, docs/adr/0166). */
        fun forLog(name: String? = null) = IngredientFormSheet().apply { arguments = bundleOf(ARG_NAME to name, ARG_LOG to true) }
    }

    private var photoUri: Uri? = null
    private lateinit var root: View

    private val takePhoto = registerForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val uri = photoUri
        if (ok && uri != null) recognize(uri) else status("Fotka se nepořídila – zkus to znovu")
    }
    private val pickPhoto = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) recognize(uri, temp = false)
    }
    private val cameraPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) launchCamera() else status("Fotoaparát není povolený – povol ho v nastavení telefonu")
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        inflater.inflate(R.layout.sheet_ingredient_form, container, false).also { root = it }

    override fun onStart() {
        super.onStart()
        (dialog as? BottomSheetDialog)?.let { SheetChrome.expand(it, draggable = false) }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val forLog = arguments?.getBoolean(ARG_LOG) == true
        if (forLog) {
            SheetChrome.header(view, "Nová potravina", "Koupil jsi něco nového? Vyfoť tabulku nebo opiš hodnoty z obalu.", "PŘIDAT JÍDLO") { dismiss() }
            (et(R.id.etIngGrams).parent?.parent as? com.google.android.material.textfield.TextInputLayout)?.hint = "Kolik jsi snědl (třeba celé balení)"
            view.findViewById<MaterialCheckBox>(R.id.cbIngSave).apply { isChecked = true; text = "Uložit do špajzky – příště ji najdeš i s balením" }
            view.findViewById<android.widget.TextView>(R.id.btnIngAdd).text = "Přidat do deníku"
        } else
        SheetChrome.header(view, "Vlastní surovina", "Není ve špajzce ani v katalogu? Opiš ji z obalu.", "SLOŽIT JÍDLO") { dismiss() }
        arguments?.getString(ARG_NAME)?.let { et(R.id.etIngName).setText(it) }
        if (!Premium.has(Premium.Feature.LABEL_DETAIL)) {
            view.findViewById<View>(R.id.llIngDetail).visibility = View.GONE
            (et(R.id.etIngSugar).parent?.parent as? View)?.visibility = View.GONE
        }
        view.findViewById<View>(R.id.btnPhotoLabel).setOnClickListener { photo() }
        view.findViewById<View>(R.id.btnPickLabel).setOnClickListener {
            pickPhoto.launch(androidx.activity.result.PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
        view.findViewById<View>(R.id.btnIngAdd).setOnClickListener { submit() }
    }

    private fun et(id: Int) = root.findViewById<EditText>(id)
    private fun num(id: Int): Float? = et(id).text?.toString()?.trim()?.replace(',', '.')?.toFloatOrNull()?.takeIf { it >= 0f }
    private fun status(text: String) { root.findViewById<TextView>(R.id.tvOcrStatus)?.text = text }

    // ── Fotka tabulky ───────────────────────────────────────────────────────

    private fun photo() {
        val ctx = requireContext()
        if (ctx.checkSelfPermission(android.Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) launchCamera()
        else cameraPermission.launch(android.Manifest.permission.CAMERA)
    }

    private fun launchCamera() {
        try {
            val ctx = requireContext()
            val file = File.createTempFile("label_${System.currentTimeMillis()}", ".jpg", ctx.cacheDir)
            val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
            photoUri = uri
            takePhoto.launch(uri)
        } catch (e: Exception) {
            status("Fotoaparát nejde spustit: ${e.message}")
        }
    }

    private fun recognize(uri: Uri, temp: Boolean = true) {
        status("Čtu tabulku…")
        val image = try { InputImage.fromFilePath(requireContext(), uri) } catch (e: Exception) { status("Fotku nejde načíst"); return }
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS).process(image)
            .addOnSuccessListener { text ->
                if (!isAdded) return@addOnSuccessListener
                val lines = text.textBlocks.flatMap { it.lines }.mapNotNull { l ->
                    val b = l.boundingBox ?: return@mapNotNull null
                    LabelOcr.Line(l.text, b.left, b.top, b.right, b.bottom, l.angle)
                }
                fill(LabelOcr.parse(lines))
            }
            .addOnFailureListener { if (isAdded) status("Tabulku se nepodařilo přečíst – zkus ostřejší fotku") }
            .addOnCompleteListener { if (temp) runCatching { uri.path?.let { File(requireContext().cacheDir, File(it).name).delete() } } }
    }

    private fun fill(r: LabelOcr.Result) {
        if (r.found == 0) {
            status("V tabulce jsem nic nenašel – vyfoť ji zblízka a rovně")
            return
        }
        fun set(id: Int, v: Float?) { if (v != null) et(id).setText(fmt(v)) }
        set(R.id.etIngKcal, r.kcal); set(R.id.etIngP, r.protein); set(R.id.etIngC, r.carbs); set(R.id.etIngF, r.fat)
        set(R.id.etIngFiber, r.fiber); set(R.id.etIngSugar, r.sugar); set(R.id.etIngSat, r.satFat); set(R.id.etIngSalt, r.salt)
        status(if (r.usable) "Přečteno ${r.found} z 8 hodnot – zkontroluj je" else "Přečetl jsem jen ${r.found} hodnot – doplň zbytek ručně")
        if (et(R.id.etIngName).text.isNullOrBlank()) et(R.id.etIngName).requestFocus()
    }

    private fun fmt(v: Float): String =
        if (v % 1f == 0f) v.toInt().toString() else String.format(Locale.US, "%.2f", v).trimEnd('0').trimEnd('.')

    // ── Odeslání ────────────────────────────────────────────────────────────

    private fun submit() {
        val name = et(R.id.etIngName).text?.toString()?.trim().orEmpty()
        if (name.isEmpty()) { toast("Napiš název suroviny"); return }
        val grams = num(R.id.etIngGrams)?.takeIf { it > 0f } ?: run {
            toast(if (arguments?.getBoolean(ARG_LOG) == true) "Kolik gramů jsi snědl?" else "Kolik gramů dáváš do jídla?"); return
        }
        val p = num(R.id.etIngP); val c = num(R.id.etIngC); val f = num(R.id.etIngF)
        var kcal = num(R.id.etIngKcal)
        if (kcal == null) {
            if (p == null && c == null && f == null) { toast("Vyplň aspoň energii nebo makra"); return }
            kcal = FoodEnergy.kj(p ?: 0f, c ?: 0f, f ?: 0f, num(R.id.etIngFiber) ?: 0f) / FoodEnergy.KJ_PER_KCAL.toFloat()
        }
        if (kcal > 950f || (p ?: 0f) + (c ?: 0f) + (f ?: 0f) > 105f) { toast("Hodnoty jsou na 100 g – zkontroluj je"); return }
        cz.uhk.macroflow.energy.MacroSanity.problem(c ?: Float.NaN, f ?: Float.NaN, num(R.id.etIngSugar) ?: Float.NaN, num(R.id.etIngSat) ?: Float.NaN, num(R.id.etIngSalt) ?: Float.NaN)
            ?.let { toast(it); return }
        val per100 = floatArrayOf(kcal, p ?: 0f, c ?: 0f, f ?: 0f, num(R.id.etIngFiber) ?: 0f,
            num(R.id.etIngSugar) ?: Float.NaN, num(R.id.etIngSat) ?: Float.NaN, num(R.id.etIngSalt) ?: Float.NaN)
        parentFragmentManager.setFragmentResult(RESULT, bundleOf(
            NAME to name, GRAMS to grams, PER100 to per100,
            SAVE to root.findViewById<MaterialCheckBox>(R.id.cbIngSave).isChecked
        ))
        dismiss()
    }

    private fun toast(msg: String) = cz.uhk.macroflow.pokemon.skills.ui.GameToast.say(requireContext(), msg, skin = cz.uhk.macroflow.pokemon.skills.ui.GameToast.Skin.PAPER)
}
