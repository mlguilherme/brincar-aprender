package pt.mlguilherme.brincar

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView

/**
 * Estrutura comum e previsível: barra (casa, título, progresso), a mascote com
 * o balão da instrução (toque para repetir) e a área do jogo. Sem tempo limite.
 */
abstract class Jogo(
    protected val act: MainActivity,
    private val chave: String,
    titulo: String,
    protected val corTema: Int,
    protected val totalRondas: Int,
) : FrameLayout(act) {
    protected val voz: Voz get() = act.voz
    protected val sons: Sons get() = act.sons
    protected val prefs: Prefs get() = act.prefs
    protected val area = FrameLayout(act)
    protected val mascote = Mascote(act)
    private val conteudo = LinearLayout(act)
    private val txtBalao = texto(act, "", 21f, true)
    private val progresso = ProgressoView(act, corTema)
    private val handler = Handler(Looper.getMainLooper())
    private var instrucao = ""
    private var geracao = 0
    protected var ronda = 0
    protected var bloqueado = false
    protected var ativo = false
        private set

    init {
        background = fundoApp()
        conteudo.orientation = LinearLayout.VERTICAL
        addView(conteudo)

        val barra = LinearLayout(act).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            val r = act.dpE(24).toFloat()
            background = GradientDrawable().apply {
                setColor(corTema)
                cornerRadii = floatArrayOf(0f, 0f, 0f, 0f, r, r, r, r)
            }
            setPadding(act.dpE(10), act.dpE(8), act.dpE(14), act.dpE(8))
            elevation = act.dp(3).toFloat()
        }
        barra.addView(botaoRedondo(act, "🏠") { act.mostrarMenu() })
        val col = LinearLayout(act).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(act.dpE(12), 0, 0, 0)
        }
        col.addView(texto(act, titulo, 22f, true))
        col.addView(progresso, lp(WRAP_CONTENT, WRAP_CONTENT).apply { topMargin = act.dp(4) })
        barra.addView(col, lp(0, WRAP_CONTENT, 1f))
        conteudo.addView(barra, lp(MATCH_PARENT, WRAP_CONTENT))

        val linha = LinearLayout(act).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(act.dpE(8), act.dpE(8), act.dpE(12), act.dpE(4))
        }
        mascote.setOnClickListener { repetir() }
        linha.addView(mascote, lp(act.dpE(78), act.dpE(78)))
        val balao = LinearLayout(act).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = fundoRedondo(Color.WHITE, act.dpE(22).toFloat(), act.dp(2), Cores.BORDA)
            elevation = act.dp(2).toFloat()
            setPadding(act.dpE(16), act.dpE(10), act.dpE(10), act.dpE(10))
            isClickable = true
            contentDescription = "Repetir instrução"
            setOnClickListener { repetir() }
        }
        txtBalao.minLines = 2
        txtBalao.setLineSpacing(0f, 1.1f)
        balao.addView(txtBalao, lp(0, WRAP_CONTENT, 1f))
        balao.addView(texto(act, "🔊", 22f))
        linha.addView(balao, lp(0, WRAP_CONTENT, 1f).apply { leftMargin = act.dpE(6) })
        conteudo.addView(linha, lp(MATCH_PARENT, WRAP_CONTENT))

        area.setPadding(act.dpE(8), act.dpE(4), act.dpE(8), act.dpE(12))
        conteudo.addView(area, lp(MATCH_PARENT, 0, 1f))
    }

    private fun repetir() {
        mascote.pulsar()
        voz.falar(instrucao)
    }

    fun comecar() {
        while (childCount > 1) removeViewAt(1)
        geracao++
        ativo = true
        ronda = 0
        bloqueado = false
        voz.aoFalar = { mascote.falando = it }
        progresso.total = totalRondas
        progresso.feito = 0
        preparar()
        novaRonda()
    }

    open fun sair() {
        ativo = false
        geracao++
        handler.removeCallbacksAndMessages(null)
        voz.parar()
        voz.aoFalar = null
    }

    protected open fun preparar() {}

    protected abstract fun novaRonda()

    /** Substitui o conteúdo da área de jogo. */
    protected fun colocar(v: View) {
        area.removeAllViews()
        area.addView(v)
    }

    protected fun instruir(t: String, depois: (() -> Unit)? = null) {
        mostrar(t)
        falar(t, false, depois)
    }

    /** Mostra no balão (e passa a ser o que se repete) sem falar. */
    protected fun mostrar(t: String) {
        instrucao = t
        txtBalao.text = t
    }

    protected fun falar(t: String, fila: Boolean = false, depois: (() -> Unit)? = null) {
        val g = geracao
        voz.falar(t, fila, depois?.let { f -> { if (ativo && g == geracao) f() } })
    }

    protected fun atrasar(ms: Long, f: () -> Unit) {
        val g = geracao
        handler.postDelayed({ if (ativo && g == geracao) f() }, ms)
    }

    protected fun acertou(frase: String) {
        bloqueado = true
        sons.tocar(Som.CERTO)
        mascote.feliz()
        mostrar(frase)
        falar(frase) { atrasar(400) { avancar() } }
    }

    /** Resposta calma quando ainda não é a certa. */
    protected fun tentar(frase: String) {
        sons.tocar(Som.TENTA)
        mascote.pensar()
        falar(frase)
    }

    protected fun avancar() {
        ronda++
        progresso.feito = ronda
        if (ronda >= totalRondas) concluir() else {
            bloqueado = false
            novaRonda()
        }
    }

    private fun concluir() {
        bloqueado = true
        val total = prefs.ganharEstrela(chave)
        val premio = Autocolantes.para(total)
        sons.tocar(Som.ESTRELA)
        mascote.feliz()
        mostrar("Muito bem!")

        val veu = FrameLayout(act).apply {
            setBackgroundColor(0xC7FBF2EA.toInt())
            isClickable = true
        }
        val cartao = LinearLayout(act).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            background = fundoRedondo(Color.WHITE, act.dpE(30).toFloat(), act.dp(3), Cores.BORDA)
            elevation = act.dp(8).toFloat()
            val p = act.dpE(22)
            setPadding(p, p, p, p)
        }
        cartao.addView(Mascote(act).apply { cara = Mascote.Cara.FELIZ }, lp(act.dpE(110), act.dpE(110)))
        cartao.addView(texto(act, "Muito bem!", 34f, true, Cores.TERRA))
        cartao.addView(texto(act, "Ganhaste um autocolante:", 19f, false, Cores.TEXTO_SUAVE),
            lp(WRAP_CONTENT, WRAP_CONTENT).apply { topMargin = act.dp(6) })
        val stk = texto(act, premio.emoji, 70f)
        cartao.addView(stk)
        cartao.addView(texto(act, premio.nome.replaceFirstChar { it.uppercase() }, 21f, true))
        val m = act.dpE(6)
        cartao.addView(botao(act, "🔁  Jogar outra vez", Cores.TERRA) { comecar() },
            lp(MATCH_PARENT, WRAP_CONTENT).apply { setMargins(m, m * 3, m, m) })
        cartao.addView(botao(act, "🎮  Escolher outro jogo", 0xFFF3E4D8.toInt()) { act.mostrarMenu() },
            lp(MATCH_PARENT, WRAP_CONTENT).apply { setMargins(m, m, m, m) })
        val rolar = ScrollView(act).apply { isFillViewport = true }
        val centro = FrameLayout(act).apply { setPadding(m * 2, m * 2, m * 2, m * 2) }
        centro.addView(cartao, LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.CENTER))
        rolar.addView(centro)
        veu.addView(rolar)
        addView(veu)

        stk.scaleX = 0.2f
        stk.scaleY = 0.2f
        stk.animate().scaleX(1f).scaleY(1f).setDuration(700).setInterpolator(OvershootInterpolator()).start()
        if (prefs.celebracoes) {
            val c = Confetes(act)
            addView(c)
            c.lancar()
        }
        falar("Muito bem! Ganhaste um autocolante: ${premio.nome}!")
    }
}
