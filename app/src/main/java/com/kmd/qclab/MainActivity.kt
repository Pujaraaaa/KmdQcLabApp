package com.pujaraaaa.kmdqclabapp

import android.os.Bundle
import android.os.Environment
import android.text.InputType
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

class MainActivity : AppCompatActivity() {

    private lateinit var container: LinearLayout
    private lateinit var tvResult: TextView
    private var currentTest = "20MM"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val spinner = findViewById<Spinner>(R.id.spTestType)
        container = findViewById(R.id.layoutInputs)
        tvResult = findViewById(R.id.tvResult)
        val btnExport = findViewById<Button>(R.id.btnExportCsv)

        val tests = listOf(
            "20MM" to "20mm Sieve",
            "10MM" to "10mm Sieve",
            "SAND" to "Sand Analysis",
            "MOISTURE" to "Moisture Content",
            "SILT" to "Silt Content",
            "FDD" to "FDD (Compaction)"
        )

        spinner.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            tests.map { it.second }
        )

        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(
                parent: AdapterView<*>?,
                view: View?,
                position: Int,
                id: Long
            ) {
                currentTest = tests[position].first
                renderForm(currentTest)
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        btnExport.setOnClickListener { exportCurrentCsv() }
        renderForm("20MM")
    }

    private fun renderForm(type: String) {
        container.removeAllViews()
        tvResult.text = ""

        val fields = when (type) {
            "20MM" -> listOf("Total", "40mm", "20mm", "10mm", "4.75mm")
            "10MM" -> listOf("Total", "20mm", "10mm", "4.75mm", "2.36mm")
            "SAND" -> listOf("Total", "4.75mm", "2.36mm", "1.18mm", "600um", "300um", "150um")
            "MOISTURE" -> listOf("Wet Wt (g)", "Dry Wt (g)")
            "SILT" -> listOf("Sample (g)", "Silt (g)")
            "FDD" -> listOf(
                "W1 Total (g)",
                "W2 Wet Hole (g)",
                "W3 Cone (g)",
                "W4 Balance (g)",
                "Sand Density",
                "MDD",
                "Moisture %"
            )
            else -> emptyList()
        }

        val inputs = fields.map { hint ->
            EditText(this).apply {
                this.hint = hint
                inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
                doAfterTextChanged { calculate(type, container) }
                container.addView(this)
            }
        }
        container.tag = inputs
    }

    private fun valOf(et: EditText): Double =
        et.text.toString().trim().toDoubleOrNull() ?: 0.0

    private fun calculate(type: String, box: LinearLayout) {
        @Suppress("UNCHECKED_CAST")
        val ets = box.tag as? List<EditText> ?: return
        if (ets.all { it.text.isNullOrBlank() }) {
            tvResult.text = ""
            return
        }

        tvResult.text = when (type) {
            "20MM", "10MM" -> {
                val total = valOf(ets[0]).roundToInt()
                val retained = ets.drop(1).map { valOf(it).roundToInt() }
                val pan = (total - retained.sum()).coerceAtLeast(0)
                var cum = 0
                val passing = retained.map { r ->
                    cum += r
                    val pct = if (total > 0) ((total - cum) * 100.0 / total) else 0.0
                    String.format(Locale.US, "%.1f%%", pct)
                }
                "Pan: ${pan}g | Passing: ${passing.joinToString(" | ")}"
            }
            "SAND" -> {
                val total = valOf(ets[0]).roundToInt()
                val retained = ets.drop(1).map { valOf(it).roundToInt() }
                val pan = (total - retained.sum()).coerceAtLeast(0)
                var cum = 0
                val cumPct = retained.map { r ->
                    cum += r
                    if (total > 0) (cum * 100.0 / total) else 0.0
                }
                val fm = cumPct.sum() / 100.0
                String.format(Locale.US, "Pan: %dg | FM: %.2f", pan, fm)
            }
            "MOISTURE" -> {
                val wet = valOf(ets[0])
                val dry = valOf(ets[1])
                val m = if (dry > 0) ((wet - dry) / dry) * 100.0 else 0.0
                String.format(Locale.US, "Moisture: %.2f%%", m)
            }
            "SILT" -> {
                val sample = valOf(ets[0])
                val silt = valOf(ets[1])
                val pct = if (sample > 0) (silt / sample) * 100.0 else 0.0
                String.format(Locale.US, "Silt: %.2f%%", pct)
            }
            "FDD" -> {
                val w1 = valOf(ets[0]).roundToInt()
                val w2 = valOf(ets[1]).roundToInt()
                val w3 = valOf(ets[2]).roundToInt()
                val w4 = valOf(ets[3]).roundToInt()
                val sandDen = valOf(ets[4])
                val mdd = valOf(ets[5])
                val mc = valOf(ets[6])
                val sandUsed = (w1 - w2 - w3).coerceAtLeast(1)
                val holeVol = sandUsed / sandDen.coerceAtLeast(0.01)
                val bulkDen = w4 / holeVol
                val dryDen = bulkDen / (1.0 + mc / 100.0)
                val comp = if (mdd > 0) (dryDen / mdd) * 100.0 else 0.0
                String.format(
                    Locale.US,
                    "γb: %.3f | γd: %.3f | Comp: %.2f%%",
                    bulkDen,
                    dryDen,
                    comp
                )
            }
            else -> ""
        }
    }

    private fun exportCurrentCsv() {
        val dir = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS),
            "QC_Logs"
        )
        if (!dir.exists()) dir.mkdirs()

        val fileName = when (currentTest) {
            "20MM" -> "sieve_20mm_log.csv"
            "10MM" -> "sieve_10mm_log.csv"
            "SAND" -> "sand_analysis_log.csv"
            "MOISTURE" -> "moisture_log.csv"
            "SILT" -> "silt_log.csv"
            "FDD" -> "fdd_log.csv"
            else -> "qc_log.csv"
        }
        val file = File(dir, fileName)
        val ts = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())

        @Suppress("UNCHECKED_CAST")
        val ets = (container.tag as? List<EditText>).orEmpty()
        val rawVals = ets.joinToString(",") { it.text.toString().trim() }
        val line = "$ts,$currentTest,$rawVals,\"${tvResult.text}\"\n"

        if (!file.exists()) {
            file.writeText("timestamp,test,inputs,summary\n")
        }
        file.appendText(line)
        Toast.makeText(this, "Saved: ${file.absolutePath}", Toast.LENGTH_LONG).show()
    }
}
