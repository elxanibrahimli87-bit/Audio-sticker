package com.sesli.sticker

import android.app.AlertDialog
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.media.MediaMetadataRetriever
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.GridView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import android.widget.VideoView
import androidx.activity.ComponentActivity
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import java.io.File

class PackActivity : ComponentActivity() {
    private lateinit var pack: File
    private lateinit var grid: GridView
    private lateinit var status: TextView
    private lateinit var addBtn: Button
    private var items: List<Pair<File, Bitmap?>> = emptyList()

    private val picker = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@registerForActivityResult
        if (Store.stickers(pack).size >= Store.MAX_STICKERS) {
            Toast.makeText(this, "Pakette en fazla ${Store.MAX_STICKERS} sticker olur", Toast.LENGTH_SHORT).show()
            return@registerForActivityResult
        }
        addBtn.isEnabled = false
        status.text = "Çevriliyor, bekle..."
        val out = File(pack, "s_${System.currentTimeMillis()}.mp4")
        Converter.convert(this, uri, out) { err ->
            addBtn.isEnabled = true
            if (err != null) { out.delete(); status.text = "Hata: $err" }
            else { status.text = "Eklendi ✅"; refresh() }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pack = File(Store.root(this), intent.getStringExtra("pack") ?: "")
        val pad = (16 * resources.displayMetrics.density).toInt()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad * 2, pad, pad)
        }
        root.addView(TextView(this).apply { text = "📦 ${pack.name}"; textSize = 22f; gravity = Gravity.CENTER })
        addBtn = Button(this).apply {
            text = "+ Video ekle (sesli sticker yap)"
            setOnClickListener { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) }
        }
        root.addView(addBtn)
        root.addView(Button(this).apply { text = "Hepsini galeriye kaydet"; setOnClickListener { saveAll() } })
        status = TextView(this).apply {
            text = "Stickera dokun: sesli dinle, galeriye kaydet, paylaş."
            setPadding(0, pad / 2, 0, pad / 2)
        }
        root.addView(status)
        grid = GridView(this).apply { numColumns = 3; horizontalSpacing = 8; verticalSpacing = 8 }
        root.addView(grid, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    override fun onResume() { super.onResume(); refresh() }

    private fun refresh() {
        Thread {
            val list = Store.stickers(pack).map { f ->
                val bmp = try {
                    MediaMetadataRetriever().run {
                        setDataSource(f.absolutePath)
                        val b = getFrameAtTime(0)
                        release(); b
                    }
                } catch (e: Exception) { null }
                f to bmp
            }
            runOnUiThread { items = list; grid.adapter = adapter }
        }.start()
    }

    private val adapter = object : BaseAdapter() {
        override fun getCount() = items.size
        override fun getItem(i: Int) = items[i]
        override fun getItemId(i: Int) = i.toLong()
        override fun getView(i: Int, v: View?, p: ViewGroup?): View {
            val size = (resources.displayMetrics.widthPixels - 80) / 3
            return ImageView(this@PackActivity).apply {
                layoutParams = AbsListViewParams(size)
                scaleType = ImageView.ScaleType.CENTER_CROP
                setBackgroundColor(Color.LTGRAY)
                setImageBitmap(items[i].second)
                setOnClickListener { open(items[i].first) }
            }
        }
    }

    @Suppress("FunctionName")
    private fun AbsListViewParams(size: Int) = android.widget.AbsListView.LayoutParams(size, size)

    private fun open(f: File) {
        val dp = resources.displayMetrics.density
        val video = VideoView(this).apply {
            setVideoPath(f.absolutePath)
            setOnPreparedListener { it.isLooping = true; start() }
        }
        val box = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            addView(video, LinearLayout.LayoutParams((280 * dp).toInt(), (280 * dp).toInt()))
        }
        AlertDialog.Builder(this).setView(box)
            .setPositiveButton("Galeriye kaydet") { _, _ ->
                val ok = Store.saveToGallery(this, f, pack.name) != null
                Toast.makeText(this, if (ok) "Kaydedildi: Movies/SesliSticker/${pack.name}" else "Kaydedilemedi", Toast.LENGTH_LONG).show()
            }
            .setNeutralButton("WhatsApp'a gönder") { _, _ ->
                val uri = Store.saveToGallery(this, f, pack.name) ?: return@setNeutralButton
                try {
                    startActivity(Intent(Intent.ACTION_SEND).apply {
                        type = "video/mp4"; putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION); setPackage("com.whatsapp")
                    })
                } catch (e: Exception) {
                    Toast.makeText(this, "WhatsApp bulunamadı", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Sil") { _, _ -> f.delete(); refresh() }
            .show()
    }

    private fun saveAll() {
        val files = Store.stickers(pack)
        files.forEach { Store.saveToGallery(this, it, pack.name) }
        Toast.makeText(this, "${files.size} sticker galeriye kaydedildi (Movies/SesliSticker/${pack.name})", Toast.LENGTH_LONG).show()
    }
}
