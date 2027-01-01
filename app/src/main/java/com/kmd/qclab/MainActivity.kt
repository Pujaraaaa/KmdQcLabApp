package com.kmd.qclab

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Environment
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.TooltipCompat
import androidx.core.widget.doAfterTextChanged
import java.io.File
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.roundToInt

class MainActivity : AppCompatActivity() {

    private lateinit var spTestType: Spinner
    private lateinit var container: LinearLayout
    private lateinit var btnExportCsv: Button
    private lateinit var tvResult: TextView
    private lateinit var resultCard: LinearLayout
    private lateinit var scrollView: ScrollView

    private val inputs = mutableListOf<EditText>()
    private var currentTest = "Moisture Content (QC13)"
    private var lastCsvRow = ""

    private data class FieldSpec(val label: String, val tip: String)

    private val tests = listOf(
        "Moisture Content (QC13)",
        "20mm Aggregate (QC18)",
        "10mm Aggregate",
        "Fine Aggregate - Zone II (QC17)",
        "Silt & Clay Content (QC14)",
        "Field Density Test - FDD (QC07)"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        spTestType = findViewById(R.id.spTestType)
        container = findViewById(R.id.layoutInputs)
        btnExportCsv = findViewById(R.id.btnExportCsv)
        tvResult = findViewById(R.id.tvResult)

        scrollView = container.parent as? ScrollView
            ?: (container.parent as? ViewGroup)?.parent as? ScrollView
            ?: ScrollView(this)

        setupResultCardAtTop()
        styleSpinnerAndButton()

        spTestType.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, tests)
        spTestType.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                currentTest = tests[pos]
                renderForm(currentTest)
            }
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }

        btnExportCsv.setOnClickListener {
            exportCsv()
            highlightResultCard()
        }

        renderForm(currentTest)
    }

    private fun styleSpinnerAndButton() {
        spTestType.background = GradientDrawable().apply {
            setColor(Color.parseColor("#1D192B"))
            cornerRadius = 24f
            setStroke(2, Color.parseColor("#49454F"))
        }
        spTestType.setPadding(24, 20, 24, 20)

        btnExportCsv.background = GradientDrawable().apply {
            setColor(Color.parseColor("#D0BCFF"))
            cornerRadius = 48f
        }
        btnExportCsv.setTextColor(Color.parseColor("#1D192B"))
        btnExportCsv.setTypeface(btnExportCsv.typeface, Typeface.BOLD)
    }

    private fun setupResultCardAtTop() {
        (tvResult.parent as? ViewGroup)?.removeView(tvResult)

        resultCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 22, 28, 22)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#241E36"))
                cornerRadius = 28f
                setStroke(3, Color.parseColor("#B69DF8"))
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 20
            }
        }

        val titleTv = TextView(this).apply {
            text = "LIVE REPORT"
            textSize = 11f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(Color.parseColor("#D0BCFF"))
            letterSpacing = 0.12f
        }

        tvResult.apply {
            text = "Enter values to see live report"
            textSize = 15f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(Color.parseColor("#F5EFF7"))
            setPadding(0, 6, 0, 0)
        }

        resultCard.addView(titleTv)
        resultCard.addView(tvResult)

        val rootParent = container.parent as? ViewGroup
        rootParent?.addView(resultCard, 0)
    }

    private fun highlightResultCard() {
        val pulse = GradientDrawable().apply {
            setColor(Color.parseColor("#352A54"))
            cornerRadius = 28f
            setStroke(4, Color.parseColor("#EADDFF"))
        }
        val normal = GradientDrawable().apply {
            setColor(Color.parseColor("#241E36"))
            cornerRadius = 28f
            setStroke(3, Color.parseColor("#B69DF8"))
        }
        resultCard.background = pulse
        resultCard.postDelayed({ resultCard.background = normal }, 550)
        scrollView.post { scrollView.smoothScrollTo(0, 0) }
    }

    private fun addSectionHeader(title: String) {
        val card = TextView(this).apply {
            text = title
            textSize = 13f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(Color.parseColor("#EADDFF"))
            setPadding(24, 18, 24, 18)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#1B1726"))
                cornerRadius = 20f
                setStroke(2, Color.parseColor("#3B354A"))
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 18 }
        }
        container.addView(card)
    }

    private fun renderForm(type: String) {
        container.removeAllViews()
        inputs.clear()
        lastCsvRow = ""
        tvResult.text = "Enter values to see live report"

        val specs = when (type) {
            "Moisture Content (QC13)" -> {
                addSectionHeader("IS 2720 Part-II | Sample-01 & Sample-02")
                listOf(
                    FieldSpec("20mm: W1 Wet (g)", "Weight of wet sample"),
                    FieldSpec("20mm: W2 Dry (g)", "Weight of dry sample"),
                    FieldSpec("10mm: W1 Wet (g)", "Weight of wet sample"),
                    FieldSpec("10mm: W2 Dry (g)", "Weight of dry sample"),
                    FieldSpec("Sand: W1 Wet (g)", "Crushed sand wet wt"),
                    FieldSpec("Sand: W2 Dry (g)", "Crushed sand dry wt")
                )
            }
            "20mm Aggregate (QC18)" -> {
                addSectionHeader("IS 383-2016 Table-07 | 40=100, 20=85-100, 10=0-20, 4.75=0-5")
                listOf(
                    FieldSpec("Total Sample Wt (g)", "Wt of sample"),
                    FieldSpec("Retained 40mm (g)", "IS limit: 100% passing"),
                    FieldSpec("Retained 20mm (g)", "IS limit: 85-100% passing"),
                    FieldSpec("Retained 10mm (g)", "IS limit: 0-20% passing"),
                    FieldSpec("Retained 4.75mm (g)", "IS limit: 0-5% passing")
                )
            }
            "10mm Aggregate" -> {
                addSectionHeader("IS 383-2016 Table-07 | 12.5=100, 10=85-100, 4.75=0-20, 2.36=0-5")
                listOf(
                    FieldSpec("Total Sample Wt (g)", "Wt of sample"),
                    FieldSpec("Retained 12.5mm (g)", "IS limit: 100% passing"),
                    FieldSpec("Retained 10mm (g)", "IS limit: 85-100% passing"),
                    FieldSpec("Retained 4.75mm (g)", "IS limit: 0-20% passing"),
                    FieldSpec("Retained 2.36mm (g)", "IS limit: 0-5% passing")
                )
            }
            "Fine Aggregate - Zone II (QC17)" -> {
                addSectionHeader("IS 383-2016 Table-09 | Zone II Limits")
                listOf(
                    FieldSpec("Total Sample Wt (g)", "Wt of fine aggregate"),
                    FieldSpec("Retained 10 mm (g)", "Zone II: 100%"),
                    FieldSpec("Retained 4.75 mm (g)", "Zone II: 90-100%"),
                    FieldSpec("Retained 2.36 mm (g)", "Zone II: 75-100%"),
                    FieldSpec("Retained 1.18 mm (g)", "Zone II: 55-90%"),
                    FieldSpec("Retained 600 mic (g)", "Zone II: 35-59%"),
                    FieldSpec("Retained 300 mic (g)", "Zone II: 8-35%"),
                    FieldSpec("Retained 150 mic (g)", "Zone II: 0-20%")
                )
            }
            "Silt & Clay Content (QC14)" -> {
                addSectionHeader("IS 2386 Part-I | C = A - B | Silt% = (C / A) x 100")
                listOf(
                    FieldSpec("A - Dry Wt Total (g)", "Dry wt of total sample"),
                    FieldSpec("B - Dry Wt Retained 75um (g)", "After wet sieving")
                )
            }
            else -> {
                addSectionHeader("IS 2720 Part-28 | Enter Field Readings")
                listOf(
                    FieldSpec("Ww - Wet Soil in Hole (g)", "Excavated wet material"),
                    FieldSpec("W1 - Cylinder Before (g)", "Sheet ref: 16500 g"),
                    FieldSpec("W2 - Cylinder After (g)", "Hole 1 ref: 9869, Hole 2: 9956"),
                    FieldSpec("W3 - Cone Sand (g)", "Sheet ref: 1065 g"),
                    FieldSpec("Sand Density ys (gm/cc)", "Use ~1.386 or 1.421"),
                    FieldSpec("MDD ydMax (gm/cc)", "Sheet ref: 2.290"),
                    FieldSpec("Moisture w (%)", "OMC ref: 6.930%")
                )
            }
        }

        for (spec in specs) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(20, 10, 16, 10)
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#16131F"))
                    cornerRadius = 22f
                    setStroke(1, Color.parseColor("#322E3D"))
                }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = 14 }
            }

            val edit = EditText(this).apply {
                hint = spec.label
                setHintTextColor(Color.parseColor("#938F99"))
                setTextColor(Color.parseColor("#FFFFFF"))
                background = null
                textSize = 15f
                inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                doAfterTextChanged {
                    calculate(type)
                    highlightResultCard()
                }
            }

            val tipBtn = TextView(this).apply {
                text = "∆"
                gravity = Gravity.CENTER
                textSize = 14f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(Color.parseColor("#D0BCFF"))
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(Color.parseColor("#2B253A"))
                    setStroke(1, Color.parseColor("#625B71"))
                }
                val size = (34 * resources.displayMetrics.density).roundToInt()
                layoutParams = LinearLayout.LayoutParams(size, size).apply { leftMargin = 12 }
                TooltipCompat.setTooltipText(this, spec.tip)
                setOnClickListener {
                    Toast.makeText(this@MainActivity, "${spec.label}: ${spec.tip}", Toast.LENGTH_LONG).show()
                }
            }

            row.addView(edit)
            row.addView(tipBtn)
            container.addView(row)
            inputs.add(edit)
        }

        val instructionsText = when (type) {
            "Moisture Content (QC13)" -> """
                Instructions (DOC: MMRDA/RPPL/MML05/CA-151/QC13):
                • W3 (Water) = W1 - W2 | MC% = (W3 / W2) x 100
                • App calculates 20mm, 10mm & Crushed Sand MC% + Avg.
            """.trimIndent()
            "20mm Aggregate (QC18)" -> """
                Instructions (DOC: MMRDA/RPPL/MML05/CA-151/QC18):
                • Single-sized graded IS 383-2016 Table-07
                • Passing limits: 40=100 | 20=85-100 | 10=0-20 | 4.75=0-5
            """.trimIndent()
            "10mm Aggregate" -> """
                Instructions (IS 383-2016 Table-07):
                • Passing limits: 12.5=100 | 10=85-100 | 4.75=0-20 | 2.36=0-5
            """.trimIndent()
            "Fine Aggregate - Zone II (QC17)" -> """
                Instructions (DOC: MMRDA/RPPL/MML05/CA-151/QC17):
                • Zone II % Passing: 10mm=100, 4.75=90-100, 2.36=75-100, 1.18=55-90, 600mic=35-59, 300mic=8-35, 150mic=0-20
            """.trimIndent()
            "Silt & Clay Content (QC14)" -> """
                Instructions (DOC: MMRDA/RPPL/MML05/CA-151/QC14):
                • C = A - B (Material finer than 75 micron)
                • Silt & Clay % = (C / A) x 100
            """.trimIndent()
            else -> """
                Instructions & Calibration (DOC: MMRDA/RPPL/MML05/CA-151/QC07, IS 2720 Part-28):
                • Sheet Defaults: ys = 1.386 gm/cc | W1 = 16500 g | W3 = 1065 g | MDD = 2.290 gm/cc | OMC = 6.930%
                • Hole 1 Ref: W2 = 9869 g, W4 = 5566 g (gb = 2.436, gd = 2.266)
                • Hole 2 Ref: W2 = 9956 g, W4 = 5479 g (gb = 2.425, gd = 2.266)
                • Formulas: W4 = W1 - W2 - W3 | gb = (Ww / W4) x ys | gd = 100 x gb / (100 + w) | Comp% = 100 x gd / MDD
            """.trimIndent()
        }

        val infoBox = TextView(this).apply {
            text = instructionsText
            textSize = 12f
            setTextColor(Color.parseColor("#CFC9DC"))
            setPadding(24, 20, 24, 20)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#181422"))
                cornerRadius = 22f
                setStroke(1, Color.parseColor("#352F45"))
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 8; bottomMargin = 16 }
        }
        container.addView(infoBox)
    }

    private fun v(i: Int) = inputs.getOrNull(i)?.text?.toString()?.trim()?.toDoubleOrNull() ?: 0.0

    private fun calcMc(wet: Double, dry: Double): Double =
        if (dry > 0.0) ((wet - dry) / dry) * 100.0 else 0.0

    private fun calculate(type: String) {
        if (inputs.all { it.text.isNullOrBlank() }) {
            tvResult.text = "Enter values to see live report"
            lastCsvRow = ""
            return
        }

        when (type) {
            "Moisture Content (QC13)" -> {
                val mc20 = calcMc(v(0), v(1))
                val mc10 = calcMc(v(2), v(3))
                val mcSand = calcMc(v(4), v(5))
                val avg = (mc20 + mc10 + mcSand) / 3.0
                tvResult.text = String.format(
                    Locale.US,
                    "20mm: %.2f%% | 10mm: %.2f%% | Sand: %.2f%%\nAvg: %.2f%%",
                    mc20, mc10, mcSand, avg
                )
                lastCsvRow = "${v(0)},${v(1)},${String.format(Locale.US, "%.2f", mc20)},${v(2)},${v(3)},${String.format(Locale.US, "%.2f", mc10)},${v(4)},${v(5)},${String.format(Locale.US, "%.2f", mcSand)},${String.format(Locale.US, "%.2f", avg)}"
            }

            "20mm Aggregate (QC18)", "10mm Aggregate" -> {
                val t = v(0).coerceAtLeast(1.0)
                val r1 = v(1); val r2 = v(2); val r3 = v(3); val r4 = v(4)
                val pan = (t - (r1 + r2 + r3 + r4)).coerceAtLeast(0.0).roundToInt()
                val p1 = (t - r1) / t * 100.0
                val p2 = (t - (r1 + r2)) / t * 100.0
                val p3 = (t - (r1 + r2 + r3)) / t * 100.0
                val p4 = (t - (r1 + r2 + r3 + r4)) / t * 100.0
                tvResult.text = String.format(
                    Locale.US,
                    "Pan: %dg\nPassing: %.1f%% | %.1f%% | %.1f%% | %.1f%%",
                    pan, p1, p2, p3, p4
                )
                lastCsvRow = "${t.roundToInt()},${r1.roundToInt()},${r2.roundToInt()},${r3.roundToInt()},${r4.roundToInt()},$pan"
            }

            "Fine Aggregate - Zone II (QC17)" -> {
                val t = v(0).coerceAtLeast(1.0)
                val r = (1..7).map { v(it) }
                val sumR = r.sum()
                val pan = (t - sumR).coerceAtLeast(0.0).roundToInt()
                val cumPct = (1..7).map { idx -> r.take(idx).sum() / t * 100.0 }
                val fm = (cumPct[1] + cumPct[2] + cumPct[3] + cumPct[4] + cumPct[5] + cumPct[6]) / 100.0
                val p475 = 100.0 - cumPct[1]
                val p600 = 100.0 - cumPct[4]
                val p150 = 100.0 - cumPct[6]
                val zoneOk = (p475 in 90.0..100.0) && (p600 in 35.0..59.0) && (p150 in 0.0..20.0)
                val status = if (zoneOk) "Zone II OK" else "Check Zone II"
                val warn = if (sumR > t) " (Ret>Tot)" else ""
                tvResult.text = String.format(
                    Locale.US,
                    "Pan: %dg | FM: %.2f\n%s%s",
                    pan, fm, status, warn
                )
                lastCsvRow = "${t.roundToInt()},$pan,${String.format(Locale.US, "%.2f", fm)},$status"
            }

            "Silt & Clay Content (QC14)" -> {
                val a = v(0).coerceAtLeast(1.0)
                val b = v(1)
                val c = (a - b).coerceAtLeast(0.0)
                val pct = (c / a) * 100.0
                tvResult.text = String.format(
                    Locale.US,
                    "C (A-B): %dg\nSilt & Clay: %.2f%%",
                    c.roundToInt(), pct
                )
                lastCsvRow = "${a.roundToInt()},${b.roundToInt()},${c.roundToInt()},${String.format(Locale.US, "%.2f", pct)}"
            }

            else -> {
                val ww = v(0)
                val w1 = v(1).takeIf { it > 0.0 } ?: 16500.0
                val w2 = v(2)
                val w3 = v(3).takeIf { it > 0.0 } ?: 1065.0
                val ysRaw = v(4)
                val ys = if (ysRaw > 0.0) ysRaw else 1.386
                val mdd = v(5).takeIf { it > 0.0 } ?: 2.290
                val mc = v(6)

                val w4 = (w1 - w2 - w3).coerceAtLeast(1.0)
                val gb = (ww / w4) * ys
                val gd = (100.0 * gb) / (100.0 + mc)
                val comp = (100.0 * gd) / mdd
                val ysNote = if (ysRaw > 10.0) " (Check ys!)" else ""
                tvResult.text = String.format(
                    Locale.US,
                    "W4: %dg | gb: %.3f | gd: %.3f\nComp: %.2f%%%s",
                    w4.roundToInt(), gb, gd, comp, ysNote
                )
                lastCsvRow = "${ww.roundToInt()},${w1.roundToInt()},${w2.roundToInt()},${w3.roundToInt()},${w4.roundToInt()},$ys,$mdd,$mc,${String.format(Locale.US, "%.3f", gb)},${String.format(Locale.US, "%.3f", gd)},${String.format(Locale.US, "%.2f", comp)}"
            }
        }
    }

    private fun exportCsv() {
        if (lastCsvRow.isEmpty()) {
            Toast.makeText(this, "Pehle values daalo", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), "QC_Logs")
            if (!dir.exists()) dir.mkdirs()
            val name = when (currentTest) {
                "Moisture Content (QC13)" -> "moisture_qc13_log.csv"
                "20mm Aggregate (QC18)" -> "sieve_20mm_qc18_log.csv"
                "10mm Aggregate" -> "sieve_10mm_log.csv"
                "Fine Aggregate - Zone II (QC17)" -> "sieve_zone2_qc17_log.csv"
                "Silt & Clay Content (QC14)" -> "silt_qc14_log.csv"
                else -> "fdd_qc07_log.csv"
            }
            val ts = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
            File(dir, name).appendText("$ts,$lastCsvRow\n")
            Toast.makeText(this, "Saved: $name", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }
}
