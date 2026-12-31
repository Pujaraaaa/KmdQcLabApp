package com.kmd.qclab

import android.os.Bundle
import android.os.Environment
import android.text.InputType
import android.view.View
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

    private val inputs = mutableListOf<EditText>()
    private var currentTest = "20mm Sieve"
    private var lastCsvRow = ""

    private data class FieldSpec(val label: String, val tip: String)

    private val tests = listOf(
        "20mm Sieve", "10mm Sieve", "Sand Analysis",
        "Moisture Content", "Silt Content", "FDD (Compaction)"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        spTestType = findViewById(R.id.spTestType)
        container = findViewById(R.id.layoutInputs)
        btnExportCsv = findViewById(R.id.btnExportCsv)
        tvResult = findViewById(R.id.tvResult)

        spTestType.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, tests)
        spTestType.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                currentTest = tests[pos]
                renderForm(currentTest)
            }
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }

        btnExportCsv.setOnClickListener { exportCsv() }
        renderForm(currentTest)
    }

    private fun renderForm(type: String) {
        container.removeAllViews()
        inputs.clear()
        tvResult.text = ""
        lastCsvRow = ""

        val specs = when (type) {
            "20mm Sieve" -> listOf(
                FieldSpec("Total Weight (g)", "Whole sample wt"),
                FieldSpec("Retained 20mm (g)", "20mm retained"),
                FieldSpec("Retained 10mm (g)", "10mm retained"),
                FieldSpec("Retained 4.75mm (g)", "4.75mm retained"),
                FieldSpec("Retained 2.36mm (g)", "2.36mm retained")
            )
            "10mm Sieve" -> listOf(
                FieldSpec("Total Weight (g)", "Whole sample wt"),
                FieldSpec("Retained 10mm (g)", "10mm retained"),
                FieldSpec("Retained 4.75mm (g)", "4.75mm retained"),
                FieldSpec("Retained 2.36mm (g)", "2.36mm retained"),
                FieldSpec("Retained 1.18mm (g)", "1.18mm retained")
            )
            "Sand Analysis" -> listOf(
                FieldSpec("Total Weight (g)", "Whole sand wt"),
                FieldSpec("Retained 4.75mm (g)", "4.75mm retained"),
                FieldSpec("Retained 2.36mm (g)", "2.36mm retained"),
                FieldSpec("Retained 1.18mm (g)", "1.18mm retained"),
                FieldSpec("Retained 600um (g)", "600um retained"),
                FieldSpec("Retained 300um (g)", "300um retained"),
                FieldSpec("Retained 150um (g)", "150um retained")
            )
            "Moisture Content" -> listOf(
                FieldSpec("Wet Weight (g)", "Before drying"),
                FieldSpec("Dry Weight (g)", "After drying")
            )
            "Silt Content" -> listOf(
                FieldSpec("A - Total Sample (g)", "Initial sand wt"),
                FieldSpec("B - Washed/Retained (g)", "After washing")
            )
            else -> listOf(
                FieldSpec("W1 Initial Cylinder (g)", "Ref: 16500 g"),
                FieldSpec("W2 After Pouring (g)", "H1: 9869, H2: 9956"),
                FieldSpec("W3 Cone Sand (g)", "Ref: 1065 g"),
                FieldSpec("W4 Wet Soil (g)", "H1: 5566, H2: 5479"),
                FieldSpec("Sand Density (gm/cc)", "Ref: 1.421"),
                FieldSpec("MDD (gm/cc)", "Ref: 2.290"),
                FieldSpec("Moisture %", "OMC ref: 6.930%")
            )
        }

        for (spec in specs) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = 14 }
            }
            val edit = EditText(this).apply {
                hint = spec.label
                inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                doAfterTextChanged { calculate(type) }
            }
            val tipBtn = Button(this).apply {
                text = "?"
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

        if (type == "FDD (Compaction)") {
            val refText = TextView(this).apply {
                text = "Instructions (IS 2720 Part 28):\nSand Density = 1.421 gm/cc | W3 = 1065 g | W1 = 16500 g\nMDD = 2.290 gm/cc | OMC = 6.930%\nHole 1: W2=9869, W4=5566 (gb=2.436, gd=2.266)\nHole 2: W2=9956, W4=5479 (gb=2.425, gd=2.266)"
                textSize = 12f
                setPadding(0, 14, 0, 8)
            }
            container.addView(refText)
        }
    }

    private fun v(i: Int) = inputs.getOrNull(i)?.text?.toString()?.trim()?.toDoubleOrNull() ?: 0.0

    private fun calculate(type: String) {
        if (inputs.all { it.text.isNullOrBlank() }) {
            tvResult.text = ""
            lastCsvRow = ""
            return
        }
        when (type) {
            "20mm Sieve", "10mm Sieve" -> {
                val t = v(0).coerceAtLeast(1.0)
                val r1 = v(1); val r2 = v(2); val r3 = v(3); val r4 = v(4)
                val pan = (t - (r1 + r2 + r3 + r4)).coerceAtLeast(0.0).roundToInt()
                val p1 = (t - r1) / t * 100.0
                val p2 = (t - (r1 + r2)) / t * 100.0
                val p3 = (t - (r1 + r2 + r3)) / t * 100.0
                val p4 = (t - (r1 + r2 + r3 + r4)) / t * 100.0
                tvResult.text = String.format(Locale.US, "Pan: %dg | Passing: %.1f%% | %.1f%% | %.1f%% | %.1f%%", pan, p1, p2, p3, p4)
                lastCsvRow = "${t.roundToInt()},${r1.roundToInt()},${r2.roundToInt()},${r3.roundToInt()},${r4.roundToInt()},$pan"
            }
            "Sand Analysis" -> {
                val t = v(0).coerceAtLeast(1.0)
                val r = (1..6).map { v(it) }
                val sumR = r.sum()
                val pan = (t - sumR).coerceAtLeast(0.0).roundToInt()
                val cum = (1..6).map { idx -> r.take(idx).sum() / t * 100.0 }
                val fm = cum.sum() / 100.0
                val warn = if (sumR > t) " (Retained > Total)" else ""
                tvResult.text = String.format(Locale.US, "Pan: %dg | FM: %.2f%s", pan, fm, warn)
                lastCsvRow = "${t.roundToInt()},$pan,${String.format(Locale.US, "%.2f", fm)}"
            }
            "Moisture Content" -> {
                val wet = v(0); val dry = v(1).coerceAtLeast(1.0)
                val mc = (wet - dry) / dry * 100.0
                tvResult.text = String.format(Locale.US, "Moisture: %.2f%%", mc)
                lastCsvRow = "${wet.roundToInt()},${dry.roundToInt()},${String.format(Locale.US, "%.2f", mc)}"
            }
            "Silt Content" -> {
                val a = v(0).coerceAtLeast(1.0); val b = v(1)
                val c = (a - b).coerceAtLeast(0.0)
                val pct = c / a * 100.0
                tvResult.text = String.format(Locale.US, "C (A-B): %dg | Silt: %.2f%%", c.roundToInt(), pct)
                lastCsvRow = "${a.roundToInt()},${b.roundToInt()},${c.roundToInt()},${String.format(Locale.US, "%.2f", pct)}"
            }
            else -> {
                val w1 = v(0); val w2 = v(1); val w3 = v(2); val w4 = v(3)
                val sd = v(4).takeIf { it > 0.0 } ?: 1.421
                val mdd = v(5).takeIf { it > 0.0 } ?: 2.290
                val mc = v(6)
                val sandHole = (w1 - w2 - w3).coerceAtLeast(1.0)
                val gb = w4 / (sandHole / sd)
                val gd = gb / (1.0 + mc / 100.0)
                val comp = gd / mdd * 100.0
                tvResult.text = String.format(Locale.US, "Sand: %dg | gb: %.3f | gd: %.3f | Comp: %.2f%%", sandHole.roundToInt(), gb, gd, comp)
                lastCsvRow = "${w1.roundToInt()},${w2.roundToInt()},${w3.roundToInt()},${w4.roundToInt()},$sd,$mdd,$mc,${String.format(Locale.US, "%.3f", gb)},${String.format(Locale.US, "%.3f", gd)},${String.format(Locale.US, "%.2f", comp)}"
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
                "20mm Sieve" -> "sieve_20mm_log.csv"
                "10mm Sieve" -> "sieve_10mm_log.csv"
                "Sand Analysis" -> "sand_analysis_log.csv"
                "Moisture Content" -> "moisture_log.csv"
                "Silt Content" -> "silt_log.csv"
                else -> "fdd_log.csv"
            }
            val ts = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
            File(dir, name).appendText("$ts,$lastCsvRow\n")
            Toast.makeText(this, "Saved: $name", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }
}
