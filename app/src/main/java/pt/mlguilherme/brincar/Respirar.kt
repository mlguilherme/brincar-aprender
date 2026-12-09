package pt.mlguilherme.brincar

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import kotlin.math.ceil
import kotlin.math.min

/** Cantinho da calma: cheirar a flor (inspirar) e soprar a vela (expirar). */
class Respirar(act: MainActivity) : Jogo(act, "respirar", "Respirar", 0xFFB3E5FC.toInt(), 5) {

    private class Bolha(ctx: Context) : View(ctx) {
        var escala = 0.4f
            set(v) { field = v; invalidate() }
        var emoji = "🌸"
        var conta = ""
        var corA = 0xFFB3E5FC.toInt()
        var corB = 0xFF4FC3F7.toInt()
        private val pc = Paint(Paint.ANTI_ALIAS_FLAG)
        private val guia = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = 0x554FC3F7
        }
        private val pt = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
        private val pn = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            color = Color.WHITE
            typeface = Estilo.negrito
        }

        override fun onDraw(c: Canvas) {
            val cx = width / 2f
            val cy = height / 2f
            val rMax = min(width, height) / 2f * 0.92f
            guia.strokeWidth = rMax * 0.02f
            c.drawCircle(cx, cy, rMax, guia)
            val r = rMax * escala
            pc.shader = RadialGradient(cx - r * 0.3f, cy - r * 0.3f, r * 1.3f, corA, corB, Shader.TileMode.CLAMP)
            c.drawCircle(cx, cy, r, pc)
            pt.textSize = r * 0.55f
            c.drawText(emoji, cx, cy - r * 0.05f, pt)
            pn.textSize = r * 0.32f
            c.drawText(conta, cx, cy + r * 0.55f, pn)
        }
    }

    private var anim: ValueAnimator? = null
    private lateinit var bolha: Bolha

    override fun novaRonda() {
        if (ronda == 0) {
            bolha = Bolha(act)
            colocar(bolha)
            bolha.escala = 0.4f
            instruir("Vamos respirar devagar, comigo. Cheira a flor e sopra a vela.") { atrasar(400) { ciclo() } }
        } else {
            ciclo()
        }
    }

    private fun ciclo() {
        bolha.emoji = "🌸"
        bolha.corA = 0xFFE1F5FE.toInt()
        bolha.corB = 0xFF4FC3F7.toInt()
        mostrar("Inspira devagar… cheira a flor 🌸")
        falar("Inspira devagar.")
        animar(0.4f, 1f, 4000) {
            bolha.emoji = "🕯️"
            bolha.corA = 0xFFF3E5F5.toInt()
            bolha.corB = 0xFFBA68C8.toInt()
            mostrar("Expira devagar… sopra a vela 🕯️")
            falar("Expira devagar.")
            animar(1f, 0.4f, 5000) { avancar() }
        }
    }

    private fun animar(de: Float, ate: Float, ms: Long, fim: () -> Unit) {
        // Com as animações do sistema desligadas (acessibilidade), mantém o ritmo com temporizador.
        if (!ValueAnimator.areAnimatorsEnabled()) {
            bolha.escala = ate
            bolha.conta = ""
            atrasar(ms) { fim() }
            return
        }
        val segs = (ms / 1000).toInt()
        anim = ValueAnimator.ofFloat(de, ate).apply {
            duration = ms
            interpolator = AccelerateDecelerateInterpolator()
            addUpdateListener {
                bolha.conta = ceil(it.animatedFraction * segs).toInt().coerceIn(1, segs).toString()
                bolha.escala = it.animatedValue as Float
            }
            addListener(object : AnimatorListenerAdapter() {
                private var cancelado = false
                override fun onAnimationCancel(animation: Animator) { cancelado = true }
                override fun onAnimationEnd(animation: Animator) { if (!cancelado && ativo) fim() }
            })
            start()
        }
    }

    override fun sair() {
        super.sair()
        anim?.cancel()
    }
}
