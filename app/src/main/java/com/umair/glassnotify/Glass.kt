package com.umair.glassnotify

import android.content.Context
import android.graphics.*
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import java.io.File

object Wall {
    fun file(c: Context) = File(c.filesDir, "wall")
    fun load(c: Context): Bitmap {
        val b = c.getSystemService(WindowManager::class.java).maximumWindowMetrics.bounds
        val out = Bitmap.createBitmap(b.width(), b.height(), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val src = runCatching {
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(file(c))) { d, info, _ ->
                d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                d.setTargetSampleSize(maxOf(1, info.size.width / out.width))
            }
        }.getOrNull()
        if (src != null) {
            val s = maxOf(out.width / src.width.toFloat(), out.height / src.height.toFloat())
            val w = src.width * s
            val h = src.height * s
            canvas.drawBitmap(src, null, RectF((out.width - w) / 2, (out.height - h) / 2, (out.width + w) / 2, (out.height + h) / 2), Paint(Paint.FILTER_BITMAP_FLAG))
        } else {
            val p = Paint()
            p.shader = LinearGradient(0f, 0f, out.width.toFloat(), out.height.toFloat(),
                intArrayOf(0xFF0B3D91.toInt(), 0xFF8E2DE2.toInt(), 0xFFFF7A59.toInt()), null, Shader.TileMode.CLAMP)
            canvas.drawPaint(p)
        }
        return out
    }
}

private const val LENS = """
uniform shader img;
uniform float2 size;
uniform float2 origin;
uniform float radius;
float sd(float2 p) {
    float2 q = abs(p - size * 0.5) - size * 0.5 + radius;
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - radius;
}
half4 main(float2 p) {
    float d = sd(p);
    if (d > 0.0) return half4(0.0);
    float2 n = normalize(float2(sd(p + float2(1.0, 0.0)) - sd(p - float2(1.0, 0.0)),
                                sd(p + float2(0.0, 1.0)) - sd(p - float2(0.0, 1.0))) + 0.0001);
    float e = 1.0 - clamp(-d / 60.0, 0.0, 1.0);
    float2 at = origin + p - n * e * e * 70.0;
    half3 c = half3(0.0);
    for (int x = -2; x <= 2; x++) {
        for (int y = -2; y <= 2; y++) {
            c += img.eval(at + float2(float(x), float(y)) * 4.0).rgb;
        }
    }
    c /= 25.0;
    c.r = mix(c.r, img.eval(at - n * e * 8.0).r, e * 0.6);
    c.b = mix(c.b, img.eval(at + n * e * 8.0).b, e * 0.6);
    c *= 0.8;
    float rim = smoothstep(-4.0, 0.0, d) * (0.25 + 0.75 * abs(dot(n, float2(0.707, 0.707))));
    c += half3(rim * 0.6);
    return half4(c, 1.0);
}
"""

class GlassCard(c: Context, wall: Bitmap, title: String, body: String) : LinearLayout(c) {
    private val lens = RuntimeShader(LENS).apply {
        setInputShader("img", BitmapShader(wall, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP))
    }
    private val paint = Paint().also { it.shader = lens }
    private val loc = IntArray(2)

    init {
        orientation = VERTICAL
        setPadding(56, 40, 56, 40)
        setWillNotDraw(false)
        addView(line(title, 15f, Typeface.DEFAULT_BOLD))
        addView(line(body, 14f, Typeface.DEFAULT))
    }

    private fun line(s: String, sp: Float, face: Typeface) = TextView(context).apply {
        text = s
        textSize = sp
        typeface = face
        maxLines = 3
        setTextColor(Color.WHITE)
        setShadowLayer(6f, 0f, 1f, Color.BLACK)
    }

    override fun onDraw(canvas: Canvas) {
        getLocationOnScreen(loc)
        lens.setFloatUniform("size", width.toFloat(), height.toFloat())
        lens.setFloatUniform("origin", loc[0].toFloat(), loc[1].toFloat())
        lens.setFloatUniform("radius", 64f)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
    }
}

fun cardParams() = LinearLayout.LayoutParams(-1, -2).apply { setMargins(40, 14, 40, 14) }
