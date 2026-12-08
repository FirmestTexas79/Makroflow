package cz.uhk.macroflow.common

import android.graphics.Color
import android.view.View
import android.widget.TextView
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import cz.uhk.macroflow.R

/**
 * Jednotný vzhled spodních panelů (docs/adr/0156): hlavička `include_sheet_header` s titulkem
 * a kulatým křížkem, průhledné okolí (krémové pozadí s oblými rohy kreslí layout), rovnou roztažené.
 */
object SheetChrome {

    /**
     * [draggable] = false: panel nejde stáhnout tahem ani zavřít klepnutím vedle – pro panely,
     * kde by se ztratila rozdělaná práce (zavírá se jen křížkem / zpět).
     */
    fun expand(dialog: BottomSheetDialog, draggable: Boolean = true) {
        val apply = {
            dialog.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)?.setBackgroundColor(Color.TRANSPARENT)
            dialog.behavior.skipCollapsed = true
            dialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED
            dialog.behavior.isDraggable = draggable
            if (!draggable) dialog.setCanceledOnTouchOutside(false)
        }
        if (dialog.isShowing) apply() else dialog.setOnShowListener { apply() }
    }

    /** Vyplní hlavičku; [onClose] = co udělá křížek (výchozí zavření řeší volající). */
    fun header(root: View, title: String, sub: String? = null, kicker: String? = null, onClose: () -> Unit) {
        root.findViewById<TextView>(R.id.tvSheetTitle)?.text = title
        root.findViewById<TextView>(R.id.tvSheetSub)?.apply {
            text = sub.orEmpty(); visibility = if (sub.isNullOrBlank()) View.GONE else View.VISIBLE
        }
        root.findViewById<TextView>(R.id.tvSheetKicker)?.apply {
            text = kicker.orEmpty(); visibility = if (kicker.isNullOrBlank()) View.GONE else View.VISIBLE
        }
        root.findViewById<View>(R.id.btnSheetClose)?.setOnClickListener { onClose() }
    }
}
