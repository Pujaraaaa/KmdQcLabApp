package com.kmd.qclab

import android.os.Bundle
import android.os.Environment
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val etTotal = findViewById<EditText>(R.id.etTotal)
        val et40 = findViewById<EditText>(R.id.et40)
        val et20 = findViewById<EditText>(R.id.et20)
        val et10 = findViewById<EditText>(R.id.et10)
        val et475 = findViewById<EditText>(R.id.et475)
        val btn = findViewById<Button>(R.id.btnCalcExport)
        val tvResult = findViewById<TextView>(R.id.tvResult)

        btn.setOnClickListener {
            val total = etTotal.text.toString().toIntOrNull() ?: 0
            val r40 = et40.text.toString().toIntOrNull() ?: 0
            val r20 = et20.text.toString().toIntOrNull() ?: 0
            val r10 = et10.text.toString().toIntOrNull() ?: 0
            val r475 = et475.text.toString().toIntOrNull() ?: 0

            if (total <= 0) {
                tvResult.text = "Total weight daalo"
                return@setOnClickListener
            }

            val pan = (total - (r40 + r20 + r10 + r475)).coerceAtLeast(0)
            val p40 = 100.0 - (r40 * 100.0 / total)
            val p20 = 100.0 - ((r40 + r20) * 100.0 / total)
            val p10 = 100.0 - ((r40 + r20 + r10) * 100.0 / total)
            val p475 = 100.0 - ((r40 + r20 + r10 + r475) * 100.0 / total)

            val summary = "Pan: ${pan}g | Pass 40mm: ${"%.1f".format(p40)}% | 20mm: ${"%.1f".format(p20)}% | 10mm: ${"%.1f".format(p10)}% | 4.75mm: ${"%.1f".format(p475)}%"

            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), "QC_Logs")
            dir.mkdirs()
            val file = File(dir, "sieve_20mm_log.csv")
            val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
            if (!file.exists()) {
                file.writeText("timestamp,total_g,r40_g,r20_g,r10_g,r475_g,pan_g,pass40,pass20,pass10,pass475\n")
            }
            file.appendText("$stamp,$total,$r40,$r20,$r10,$r475,$pan,${"%.1f".format(p40)},${"%.1f".format(p20)},${"%.1f".format(p10)},${"%.1f".format(p475)}\n")

            tvResult.text = "$summary\nSaved: ${file.absolutePath}"
        }
    }
}
