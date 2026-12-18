package cz.uhk.macroflow.training.log

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import cz.uhk.macroflow.R

/**
 * Graf síly u cviku (docs/adr/0204): pásmo nejistoty, čára odhadu 1RM a bod za každý trénink.
 * Data skládá [StrengthChart]; tady je jen kreslení.
 */
class StrengthChartView @JvmOverloads constructor(ctx: Context, attrs: AttributeSet? = null) : View(ctx, attrs) {

    var data: StrengthChart.Data? = null
        set(v) { field = v; contentDescription = v?.summary; invalidate() }

    private val dp = resources.displayMetrics.density
    private fun c(id: Int) = ContextCompat.getColor(context, id)

    private val band = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = c(R.color.brand_primary_alpha20); style = Paint.Style.FILL }
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = c(R.color.brand_dark); style = Paint.Style.STROKE; strokeWidth = 2.2f * dp
        strokeJoin = Paint.Join.ROUND; strokeCap = Paint.Cap.ROUND
    }
    private val grid = Paint().apply { color = c(R.color.brand_dark_alpha10); strokeWidth = 1f * dp }
    private val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = c(R.color.brand_accent_deep) }
    private val dotRing = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = c(R.color.brand_cream) }
    private val label = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = c(R.color.brand_dark); alpha = 150; textSize = 10.5f * dp; typeface = Typeface.DEFAULT
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        setMeasuredDimension(w, resolveSize((150 * dp).toInt(), heightMeasureSpec))
    }

    override fun onDraw(canvas: Canvas) {
        val d = data ?: return
        val left = label.measureText("000") + 8 * dp
        val right = width - 6 * dp
        val top = 8 * dp
        val bottom = height - 20 * dp
        val span = (d.toDay - d.fromDay).coerceAtLeast(1).toFloat()
        fun x(day: Int) = left + (day - d.fromDay) / span * (right - left)
        fun y(v: Double) = (bottom - (v - d.yMin) / (d.yMax - d.yMin) * (bottom - top)).toFloat()

        // mřížka a kg vlevo
        label.textAlign = Paint.Align.RIGHT
        d.yTicks.forEach { t ->
            val yy = y(t)
            canvas.drawLine(left, yy, right, yy, grid)
            canvas.drawText(LogSetSheet.kg(t), left - 6 * dp, yy + label.textSize / 3, label)
        }

        // pásmo nejistoty
        val p = Path()
        d.line.forEachIndexed { i, s -> if (i == 0) p.moveTo(x(s.day), y(s.upper)) else p.lineTo(x(s.day), y(s.upper)) }
        d.line.asReversed().forEach { s -> p.lineTo(x(s.day), y(s.lower)) }
        p.close()
        canvas.drawPath(p, band)

        // odhad 1RM
        val l = Path()
        d.line.forEachIndexed { i, s -> if (i == 0) l.moveTo(x(s.day), y(s.e1rm)) else l.lineTo(x(s.day), y(s.e1rm)) }
        canvas.drawPath(l, line)

        // tréninky
        d.sessions.forEach { o ->
            canvas.drawCircle(x(o.day), y(o.e1rm), 4.6f * dp, dotRing)
            canvas.drawCircle(x(o.day), y(o.e1rm), 3.4f * dp, dot)
        }

        // datum od – dnes
        val by = height - 5 * dp
        label.textAlign = Paint.Align.LEFT
        canvas.drawText(StrengthChart.date(d.fromDay), left, by, label)
        label.textAlign = Paint.Align.RIGHT
        canvas.drawText("dnes", right, by, label)
    }
}
