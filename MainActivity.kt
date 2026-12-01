package com.sesli.sticker

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import androidx.activity.ComponentActivity
import java.io.File

class MainActivity : ComponentActivity() {
    private lateinit var list: ListView
    private lateinit var empty: TextView
    private var packs: List<File> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pad = (16 * resources.displayMetrics.density).toInt()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad * 2, pad, pad)
        }
        root.addView(TextView(this).apply { text = "🔊 Sesli Sticker Paketleri"; textSize = 24f; gravity = Gravity.CENTER })
        root.addView(Button(this).apply { text = "+ Yeni paket"; setOnClickListener { newPack() } })
        empty = TextView(this).apply {
            text = "Henüz paket yok. \"Yeni paket\" ile başla, sonra içine video ekle."
            setPadding(0, pad, 0, pad)
        }
        root.addView(empty)
        list = ListView(this)
        root.addView(list, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        list.setOnItemClickListener { _, _, i, _ ->
            startActivity(Intent(this, PackActivity::class.java).putExtra("pack", packs[i].name))
        }
        list.setOnItemLongClickListener { _, _, i, _ ->
            AlertDialog.Builder(this).setMessage("\"${packs[i].name}\" paketi silinsin mi?")
                .setPositiveButton("Sil") { _, _ -> packs[i].deleteRecursively(); refresh() }
                .setNegativeButton("Vazgeç", null).show()
            true
        }
    }

    override fun onResume() { super.onResume(); refresh() }

    private fun refresh() {
        packs = Store.packs(this)
        empty.visibility = if (packs.isEmpty()) android.view.View.VISIBLE else android.view.View.GONE
        list.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1,
            packs.map { "📦 ${it.name}  (${Store.stickers(it).size}/${Store.MAX_STICKERS})" })
    }

    private fun newPack() {
        val input = EditText(this).apply { hint = "Paket adı" }
        AlertDialog.Builder(this).setTitle("Yeni paket").setView(input)
            .setPositiveButton("Oluştur") { _, _ ->
                Store.create(this, input.text.toString())
                refresh()
            }
            .setNegativeButton("Vazgeç", null).show()
    }
}
