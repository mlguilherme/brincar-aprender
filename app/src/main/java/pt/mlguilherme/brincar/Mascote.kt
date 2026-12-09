package pt.mlguilherme.brincar

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.View
import android.view.ViewGroup
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/** O Lumi: mascote que "fala" as instruções e reage com calma. */
class Mascote(ctx: Context) : View(ctx) {
    enum class Cara { NORMAL, FELIZ, PENSAR }

    var cara = Cara.NORMAL
        set(v) { field = v; invalidate() }

    var falando = false
        set(v) {
            if (field == v) return
            field = v
            removeCallbacks(bocaRun)
            if (v) post(bocaRun) else { boca = 0f; invalidate() }
        }

    private var olhos = 1f
    private var boca = 0f
    private val aa = Paint.ANTI_ALIAS_FLAG
    private val corpo = Paint(aa).apply { color = 0xFFD9775F.toInt() }
    private val barriga = Paint(aa).apply { color = 0xFFF8E1D6.toInt() }
    private val branco = Paint(aa).apply { color = Color.WHITE }
    private val escuro = Paint(aa).apply { color = 0xFF3B2420.toInt() }
    private val bochecha = Paint(aa).apply { color = 0x99FFC4B4.toInt() }
    private val folha = Paint(aa).apply { color = 0xFF8FAE7E.toInt() }
    private val linha = Paint(aa).apply {
        color = 0xFF3B2420.toInt()
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val rect = RectF()
    private val path = Path()

    private val piscarRun = object : Runnable {
        override fun run() {
            olhos = 0.12f
            invalidate()
            postDelayed({ olhos = 1f; invalidate() }, 150)
            postDelayed(this, 2600L + Random.nextLong(3000))
        }
    }

    private val bocaRun = object : Runnable {
        override fun run() {
            if (!falando) return
            boca = 0.25f + Random.nextFloat() * 0.75f
            invalidate()
            postDelayed(this, 130)
        }
    }

    init {
        contentDescription = "Lumi"
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        postDelayed(piscarRun, 2000)
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(piscarRun)
        removeCallbacks(bocaRun)
        super.onDetachedFromWindow()
    }

    fun feliz() {
        cara = Cara.FELIZ
        animate().translationY(-height * 0.12f).setDuration(180).withEndAction {
            animate().translationY(0f).setDuration(220).start()
        }.start()
        postDelayed({ if (cara == Cara.FELIZ) cara = Cara.NORMAL }, 2200)
    }

    fun pensar() {
        cara = Cara.PENSAR
        animate().rotation(-8f).setDuration(200).withEndAction {
            animate().rotation(0f).setDuration(300).start()
        }.start()
        postDelayed({ if (cara == Cara.PENSAR) cara = Cara.NORMAL }, 1800)
    }

    override fun onDraw(c: Canvas) {
        val s = min(width, height).toFloat()
        val cx = width / 2f
        val r = s * 0.38f
        val cy = height / 2f + s * 0.07f

        c.save()
        c.rotate(-25f, cx, cy - r)
        rect.set(cx - r * 0.13f, cy - r * 1.4f, cx + r * 0.13f, cy - r * 0.92f)
        c.drawOval(rect, folha)
        c.restore()
        c.save()
        c.rotate(30f, cx, cy - r)
        rect.set(cx - r * 0.11f, cy - r * 1.3f, cx + r * 0.11f, cy - r * 0.92f)
        c.drawOval(rect, folha)
        c.restore()

        c.drawCircle(cx, cy, r, corpo)
        rect.set(cx - r * 0.6f, cy + r * 0.05f, cx + r * 0.6f, cy + r * 0.95f)
        c.drawOval(rect, barriga)

        val ex = r * 0.36f
        val ey = cy - r * 0.2f
        val er = r * 0.22f
        for (sx in floatArrayOf(-1f, 1f)) {
            val x = cx + sx * ex
            rect.set(x - er, ey - er * olhos, x + er, ey + er * olhos)
            c.drawOval(rect, branco)
            if (olhos > 0.5f) {
                val px = if (cara == Cara.PENSAR) x + er * 0.25f else x
                val py = if (cara == Cara.PENSAR) ey - er * 0.35f else ey + er * 0.1f
                c.drawCircle(px, py, er * 0.55f, escuro)
                c.drawCircle(px + er * 0.2f, py - er * 0.2f, er * 0.18f, branco)
            }
        }
        c.drawCircle(cx - r * 0.62f, cy + r * 0.12f, r * 0.13f, bochecha)
        c.drawCircle(cx + r * 0.62f, cy + r * 0.12f, r * 0.13f, bochecha)

        val my = cy + r * 0.2f
        linha.strokeWidth = r * 0.07f
        when {
            falando -> {
                rect.set(cx - r * 0.14f, my - r * 0.03f, cx + r * 0.14f, my + r * 0.06f + r * 0.2f * boca)
                c.drawOval(rect, escuro)
            }
            cara == Cara.FELIZ -> {
                path.reset()
                path.moveTo(cx - r * 0.28f, my)
                path.quadTo(cx, my + r * 0.45f, cx + r * 0.28f, my)
                path.close()
                c.drawPath(path, escuro)
            }
            cara == Cara.PENSAR -> c.drawCircle(cx + r * 0.05f, my + r * 0.08f, r * 0.07f, escuro)
            else -> {
                rect.set(cx - r * 0.22f, my - r * 0.15f, cx + r * 0.22f, my + r * 0.18f)
                c.drawArc(rect, 20f, 140f, false, linha)
            }
        }
    }
}

/** Celebração suave: poucos confetes, cores pastel, queda lenta. */
class Confetes(ctx: Context) : View(ctx) {
    private class P(val x: Float, val y: Float, val vy: Float, val fase: Float, val cor: Int, val tam: Float, val rot: Float)

    private val ps = ArrayList<P>()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()
    private var t = 0f
    private val cores = listOf(0xFFCA6249, 0xFFE5A99B, 0xFFC98B55, 0xFFEAD7C3, 0xFF8FA88A, 0xFFF2C9A0).map { it.toInt() }
    private val dur = 3.2f

    fun lancar() {
        post {
            val w = width.toFloat()
            val h = height.toFloat()
            if (w <= 0f || !ValueAnimator.areAnimatorsEnabled()) {
                (parent as? ViewGroup)?.removeView(this)
                return@post
            }
            val d = resources.displayMetrics.density
            repeat(45) {
                ps.add(P(Random.nextFloat() * w, -Random.nextFloat() * h * 0.5f, h * (0.25f + Random.nextFloat() * 0.2f),
                    Random.nextFloat() * 6.28f, cores.random(), d * (6 + Random.nextFloat() * 8), Random.nextFloat() * 360f))
            }
            ValueAnimator.ofFloat(0f, 1f).apply {
                duration = (dur * 1000).toLong()
                addUpdateListener { t = it.animatedValue as Float; invalidate() }
                addListener(object : AnimatorListenerAdapter() {
                    override fun onAnimationEnd(animation: Animator) {
                        (parent as? ViewGroup)?.removeView(this@Confetes)
                    }
                })
                start()
            }
        }
    }

    override fun onDraw(c: Canvas) {
        val d = resources.displayMetrics.density
        val alfa = if (t > 0.75f) ((1f - t) / 0.25f * 255).toInt() else 255
        for (p in ps) {
            val y = p.y + p.vy * t * dur
            val x = p.x + sin(p.fase + t * 8f) * d * 14f
            paint.color = p.cor
            paint.alpha = alfa
            c.save()
            c.rotate(p.rot + t * 200f, x, y)
            rect.set(x - p.tam / 2, y - p.tam / 4, x + p.tam / 2, y + p.tam / 4)
            c.drawRoundRect(rect, p.tam / 6, p.tam / 6, paint)
            c.restore()
        }
    }
}

/** Bolinhas de progresso: quantas rondas já foram feitas e quantas faltam. */
class ProgressoView(ctx: Context, cor: Int) : View(ctx) {
    var total = 0
        set(v) { field = v; requestLayout(); invalidate() }
    var feito = 0
        set(v) { field = v; invalidate() }

    private val cheio = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = escurecer(cor, 0.7f) }
    private val vazio = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    private val contorno = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = escurecer(cor, 0.7f)
        style = Paint.Style.STROKE
        strokeWidth = ctx.dp(2).toFloat()
    }

    override fun onMeasure(wSpec: Int, hSpec: Int) {
        val h = context.dpE(18)
        setMeasuredDimension((h * 1.3f * total).toInt(), h)
    }

    override fun onDraw(c: Canvas) {
        val h = height.toFloat()
        val r = h * 0.36f
        for (i in 0 until total) {
            val x = h * 1.3f * i + h * 0.65f
            if (i < feito) c.drawCircle(x, h / 2, r, cheio)
            else {
                c.drawCircle(x, h / 2, r, vazio)
                c.drawCircle(x, h / 2, r, contorno)
            }
        }
    }
}
