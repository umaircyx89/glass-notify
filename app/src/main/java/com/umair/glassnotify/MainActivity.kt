package com.umair.glassnotify

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.widget.*

class MainActivity : Activity() {
    private var query = ""
    private lateinit var list: LinearLayout
    private lateinit var wall: Bitmap

    override fun onResume() {
        super.onResume()
        build()
    }

    private fun button(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun build() {
        wall = Wall.load(this)
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val scroll = ScrollView(this)
        scroll.addView(list)
        scroll.setOnScrollChangeListener { _, _, _, _, _ ->
            for (i in 0 until list.childCount) list.getChildAt(i).invalidate()
        }
        val search = EditText(this)
        search.hint = "Search"
        search.setText(query)
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) {
                query = s.toString()
                show()
            }
        })
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.background = BitmapDrawable(resources, wall)
        root.setPadding(0, 120, 0, 80)
        root.addView(button("Notification access") { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) })
        root.addView(button("Lock screen access") { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) })
        root.addView(button("Wallpaper chunein") {
            startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE), 1)
        })
        root.addView(search)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        show()
    }

    private fun show() {
        list.removeAllViews()
        Store.all(this).filter { "${it.app} ${it.title} ${it.text}".contains(query, true) }.take(50).forEach {
            list.addView(GlassCard(this, wall, "${it.app}: ${it.title}", it.text), cardParams())
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        val uri = data?.data ?: return
        contentResolver.openInputStream(uri)?.use { input -> Wall.file(this).outputStream().use { input.copyTo(it) } }
    }
}
