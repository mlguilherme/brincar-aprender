package pt.mlguilherme.brincar

import android.annotation.SuppressLint
import android.view.Gravity
import android.view.MotionEvent
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.Toast

class MenuView(private val act: MainActivity) : FrameLayout(act) {

    private class Opcao(val chave: String, val emoji: String, val nome: String, val cor: Int, val criar: () -> Jogo)

    private val mascote = Mascote(act)

    init {
        background = fundoApp()
        val col = LinearLayout(act).apply { orientation = LinearLayout.VERTICAL }
        addView(col)

        val topo = LinearLayout(act).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(act.dpE(10), act.dpE(10), act.dpE(12), act.dpE(6))
        }
        mascote.setOnClickListener {
            mascote.feliz()
            act.voz.falar("Olá! Eu sou o Lumi. Escolhe um jogo.")
        }
        topo.addView(mascote, lp(act.dpE(84), act.dpE(84)))
        val titulos = LinearLayout(act).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(act.dpE(6), 0, act.dpE(6), 0)
        }
        titulos.addView(texto(act, "Olá! Vamos brincar?", 17f, false, Cores.TEXTO_SUAVE))
        titulos.addView(texto(act, "Brincar e Aprender", 27f, true, Cores.TITULO).apply { maxLines = 2 })
        topo.addView(titulos, lp(0, WRAP_CONTENT, 1f))

        val premios = botao(act, "⭐ ${act.prefs.estrelas}", 0xFFF3DFCB.toInt(), 20f) { act.mostrarEcra(Premios(act)) }
        premios.contentDescription = "Os meus autocolantes"
        topo.addView(premios, lp(WRAP_CONTENT, WRAP_CONTENT).apply { rightMargin = act.dpE(8) })
        topo.addView(botaoPais())
        col.addView(topo, lp(MATCH_PARENT, WRAP_CONTENT))

        val opcoes = listOf(
            Opcao("emocoes", "😊", "Emoções", 0xFFF6D5C7.toInt()) { Emocoes(act) },
            Opcao("palavras", "👂", "Ouvir e encontrar", 0xFFF2CFCB.toInt()) { Palavras(act) },
            Opcao("formas", "🔺", "Cores e formas", 0xFFEEDCC4.toInt()) { CoresFormas(act) },
            Opcao("pares", "🐶", "Pares", 0xFFE9D5CC.toInt()) { Memoria(act) },
            Opcao("contar", "🍎", "Contar", 0xFFF4E2C2.toInt()) { Contar(act) },
            Opcao("rotinas", "🎒", "Rotinas", 0xFFDCE3D3.toInt()) { Rotinas(act) },
            Opcao("falar", "💬", "Falar", 0xFFEBD3D6.toInt()) { Comunicar(act) },
            Opcao("respirar", "🌸", "Respirar", 0xFFE6DDD8.toInt()) { Respirar(act) },
        )
        val cartoes = opcoes.map { o ->
            Cartao(act, textoAuto(act, o.emoji), o.nome, o.cor, 19f).apply {
                val n = act.prefs.estrelasDe(o.chave)
                addView(texto(act, if (n > 0) "⭐ $n" else " ", 14f, true, escurecer(o.cor, 0.55f)).apply {
                    gravity = Gravity.CENTER
                }, lp(MATCH_PARENT, WRAP_CONTENT))
                setOnClickListener {
                    act.sons.tocar(Som.TOQUE)
                    act.abrir(o.criar())
                }
            }
        }
        val grelha = Grelha(act, 1.05f).com(cartoes)
        grelha.setPadding(act.dpE(6), 0, act.dpE(6), act.dpE(10))
        col.addView(grelha, lp(MATCH_PARENT, 0, 1f))
        col.addView(logo(act, 46), lp(WRAP_CONTENT, WRAP_CONTENT).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            setMargins(0, act.dpE(2), 0, act.dpE(8))
        })

        act.voz.aoFalar = { mascote.falando = it }
    }

    fun saudar() {
        mascote.feliz()
        act.voz.falar("Olá! Eu sou o Lumi. Escolhe um jogo.")
    }

    /** Área dos pais: é preciso manter premido, para as crianças não mudarem as definições sem querer. */
    @SuppressLint("ClickableViewAccessibility")
    private fun botaoPais() = botaoRedondo(act, "⚙️") {}.apply {
        contentDescription = "Área dos pais"
        var abriu = false
        val abrir = Runnable {
            abriu = true
            act.mostrarEcra(Definicoes(act))
        }
        setOnTouchListener { v, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    abriu = false
                    v.animate().scaleX(0.9f).scaleY(0.9f).setDuration(1500).start()
                    v.postDelayed(abrir, 1500)
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    v.removeCallbacks(abrir)
                    v.animate().cancel()
                    v.scaleX = 1f
                    v.scaleY = 1f
                    if (!abriu && e.actionMasked == MotionEvent.ACTION_UP) {
                        Toast.makeText(act, "Área dos pais: mantenha premido", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            true
        }
    }
}
