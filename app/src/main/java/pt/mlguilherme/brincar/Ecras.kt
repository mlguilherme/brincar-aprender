package pt.mlguilherme.brincar

import android.app.AlertDialog
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.speech.tts.Voice
import android.view.Gravity
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class Autocolante(val emoji: String, val nome: String)

object Autocolantes {
    val lista = listOf(
        Autocolante("🦊", "uma raposa"), Autocolante("🐼", "um panda"), Autocolante("🐨", "um coala"),
        Autocolante("🦄", "um unicórnio"), Autocolante("🐙", "um polvo"), Autocolante("🦋", "uma borboleta"),
        Autocolante("🐢", "uma tartaruga"), Autocolante("🦉", "um mocho"), Autocolante("🐧", "um pinguim"),
        Autocolante("🐬", "um golfinho"), Autocolante("🦒", "uma girafa"), Autocolante("🐝", "uma abelha"),
        Autocolante("🐞", "uma joaninha"), Autocolante("🦀", "um caranguejo"), Autocolante("🐳", "uma baleia"),
        Autocolante("🦁", "um leão"), Autocolante("🐿️", "um esquilo"), Autocolante("🦔", "um ouriço"),
        Autocolante("🐠", "um peixe tropical"), Autocolante("🦓", "uma zebra"), Autocolante("🐲", "um dragão"),
        Autocolante("🌈", "um arco-íris"), Autocolante("🚀", "um foguetão"), Autocolante("🌟", "uma estrela brilhante"),
        Autocolante("🌻", "um girassol"), Autocolante("🍓", "um morango"), Autocolante("🎈", "um balão"),
        Autocolante("🎨", "uma paleta de tintas"), Autocolante("🚂", "um comboio"), Autocolante("⚽", "uma bola"),
    )

    /** O autocolante ganho com a estrela número [n] (1, 2, 3…). */
    fun para(n: Int) = lista[(n - 1).mod(lista.size)]
}

private fun barraEcra(act: MainActivity, titulo: String, cor: Int) = LinearLayout(act).apply {
    orientation = LinearLayout.HORIZONTAL
    gravity = Gravity.CENTER_VERTICAL
    val r = act.dpE(24).toFloat()
    background = GradientDrawable().apply {
        setColor(cor)
        cornerRadii = floatArrayOf(0f, 0f, 0f, 0f, r, r, r, r)
    }
    setPadding(act.dpE(10), act.dpE(8), act.dpE(14), act.dpE(8))
    elevation = act.dp(3).toFloat()
    addView(botaoRedondo(act, "🏠") { act.mostrarMenu() })
    addView(texto(act, titulo, 22f, true).apply { setPadding(act.dpE(12), 0, 0, 0) }, lp(0, WRAP_CONTENT, 1f))
}

/** Caderneta de autocolantes: cada estrela ganha desbloqueia um. */
class Premios(act: MainActivity) : FrameLayout(act) {
    init {
        background = fundoApp()
        val col = LinearLayout(act).apply { orientation = LinearLayout.VERTICAL }
        addView(col)
        col.addView(barraEcra(act, "Os meus autocolantes", 0xFFF3DFCB.toInt()), lp(MATCH_PARENT, WRAP_CONTENT))
        val total = act.prefs.estrelas
        val ganhos = minOf(total, Autocolantes.lista.size)
        val msg = when (total) {
            0 -> "Ainda não tens autocolantes. Joga um jogo até ao fim para ganhares o primeiro!"
            1 -> "Tens 1 estrela e 1 autocolante. Continua!"
            else -> "Tens $total estrelas e $ganhos autocolantes. Fantástico!"
        }
        col.addView(texto(act, msg, 19f, true).apply {
            gravity = Gravity.CENTER
            setPadding(act.dpE(16), act.dpE(12), act.dpE(16), act.dpE(4))
        }, lp(MATCH_PARENT, WRAP_CONTENT))

        val cartoes = Autocolantes.lista.mapIndexed { i, a ->
            if (i < ganhos) {
                Cartao(act, textoAuto(act, a.emoji)).apply {
                    contentDescription = a.nome
                    setOnClickListener {
                        pulsar()
                        act.sons.tocar(Som.TOQUE)
                        act.voz.falar(a.nome.replaceFirstChar { it.uppercase() } + "!")
                    }
                }
            } else {
                Cartao(act, textoAuto(act, "?", 80, Color.WHITE, true), null, 0xFFDCC6BA.toInt()).apply { alpha = 0.7f }
            }
        }
        val g = Grelha(act, 1f, act.dpE(4)).com(cartoes)
        g.setPadding(act.dpE(6), act.dpE(6), act.dpE(6), act.dpE(10))
        col.addView(g, lp(MATCH_PARENT, 0, 1f))
        post { act.voz.falar(msg) }
    }
}

/** Área dos pais: voz, velocidade, sons, género da criança e progresso. */
class Definicoes(private val act: MainActivity) : FrameLayout(act) {
    private val txtEstadoVoz = texto(act, "", 16f)
    private val listaVozes = LinearLayout(act).apply { orientation = LinearLayout.VERTICAL }

    init {
        background = fundoApp()
        val raiz = LinearLayout(act).apply { orientation = LinearLayout.VERTICAL }
        addView(raiz)
        raiz.addView(barraEcra(act, "Área dos pais", 0xFFEFE2D8.toInt()), lp(MATCH_PARENT, WRAP_CONTENT))
        val rolar = ScrollView(act)
        raiz.addView(rolar, lp(MATCH_PARENT, 0, 1f))
        val col = LinearLayout(act).apply {
            orientation = LinearLayout.VERTICAL
            val p = act.dpE(16)
            setPadding(p, p / 2, p, p * 2)
        }
        rolar.addView(col)

        col.addView(titulo("🗣️ Voz (português de Portugal)"))
        col.addView(txtEstadoVoz)
        col.addView(listaVozes)
        atualizarVozes()
        col.addView(botao(act, "⬇️  Instalar ou atualizar vozes", Cores.NEUTRO, 17f) { act.abrirDefinicoesVoz() }, margem())

        col.addView(titulo("🐢 Velocidade da voz"))
        val vels = listOf(0.7f, 0.85f, 1.0f)
        val atual = vels.indexOfFirst { kotlin.math.abs(it - act.prefs.velocidade) < 0.01f }.coerceAtLeast(1)
        col.addView(segmento(act, listOf("Lenta", "Normal", "Rápida"), atual) {
            act.voz.definirVelocidade(vels[it])
            act.voz.falar("Vou falar a esta velocidade.")
        })

        col.addView(titulo("🧒 A criança é"))
        col.addView(segmento(act, listOf("👦 Menino", "👧 Menina"), if (act.prefs.menina) 1 else 0) {
            act.prefs.menina = it == 1
        })
        col.addView(nota("Usado no jogo «Falar» (ex.: «Estou cansado» / «Estou cansada»)."))

        col.addView(titulo("🔈 Voz, sons e animações"))
        col.addView(linhaSimNao("Voz", act.prefs.voz) {
            act.prefs.voz = it
            if (it) act.voz.falar("Voz ligada.") else act.voz.parar()
        })
        col.addView(linhaSimNao("Sons", act.prefs.sons) {
            act.prefs.sons = it
            act.sons.tocar(Som.TOQUE)
        })
        col.addView(linhaSimNao("Confetes", act.prefs.celebracoes) { act.prefs.celebracoes = it })
        col.addView(nota("Se a criança for sensível a estímulos visuais, pode desligar os confetes."))

        col.addView(titulo("⭐ Progresso"))
        val txtEstrelas = texto(act, "Estrelas ganhas: ${act.prefs.estrelas}", 17f)
        col.addView(txtEstrelas)
        col.addView(botao(act, "Repor estrelas e autocolantes", 0xFFF4CFC5.toInt(), 17f) {
            AlertDialog.Builder(act)
                .setTitle("Repor progresso?")
                .setMessage("As estrelas e os autocolantes vão voltar a zero.")
                .setPositiveButton("Repor") { _, _ ->
                    act.prefs.reporEstrelas()
                    txtEstrelas.text = "Estrelas ganhas: 0"
                }
                .setNegativeButton("Cancelar", null)
                .show()
        }, margem())

        col.addView(titulo("ℹ️ Sobre esta aplicação"))
        col.addView(logo(act, 70), lp(WRAP_CONTENT, WRAP_CONTENT).apply { setMargins(0, act.dpE(2), 0, act.dpE(8)) })
        col.addView(texto(act,
            "Pensada para crianças no espetro do autismo:\n\n" +
                "• Sem limite de tempo, sem pontos perdidos e sem sons de erro.\n" +
                "• Instruções sempre faladas e escritas. Toque no Lumi ou no balão para repetir.\n" +
                "• Depois de duas tentativas, a resposta certa fica destacada a verde (aprendizagem sem erro).\n" +
                "• Poucas rondas por jogo, mostradas pelas bolinhas no topo, para a criança saber quando acaba.\n" +
                "• Cada jogo terminado dá uma estrela e um autocolante para a caderneta.\n\n" +
                "😊 Emoções – reconhecer expressões e sentimentos em situações do dia a dia.\n" +
                "👂 Ouvir e encontrar – compreensão de palavras (vocabulário recetivo).\n" +
                "🔺 Cores e formas – atenção e conceitos básicos.\n" +
                "🐶 Pares – memória e vocabulário.\n" +
                "🍎 Contar – contagem um a um.\n" +
                "🎒 Rotinas – sequências do dia a dia (antecipação e autonomia).\n" +
                "💬 Falar – quadro de comunicação para pedir e dizer o que sente.\n" +
                "🌸 Respirar – exercício para acalmar.\n\n" +
                "Esta aplicação não substitui o acompanhamento por terapeutas.\n" +
                "Letra: Andika (SIL Open Font License).",
            16f), margem())
    }

    private fun atualizarVozes() {
        listaVozes.removeAllViews()
        val v = act.voz
        txtEstadoVoz.text = if (v.temPtPT)
            "✅ A voz em português de Portugal está ativa."
        else
            "⚠️ Não há voz em português de Portugal instalada. Toque em «Instalar ou atualizar vozes», " +
                "escolha «Serviços de voz da Google» › ⚙️ › «Instalar dados de voz» › «Português (Portugal)»."
        val atual = v.vozAtual()
        v.vozes.forEachIndexed { i, voice: Voice ->
            val extra = buildString {
                if (voice.quality >= Voice.QUALITY_HIGH) append(" · alta qualidade")
                if (voice.isNetworkConnectionRequired) append(" · precisa de internet")
            }
            val escolhida = voice.name == atual
            listaVozes.addView(botao(act, (if (escolhida) "🔘 " else "⚪ ") + "Voz ${i + 1}$extra",
                if (escolhida) Cores.SELECIONADO else Cores.NEUTRO, 17f) {
                v.usarVoz(voice)
                v.falar("Olá! Eu sou o Lumi. Vamos brincar e aprender.")
                atualizarVozes()
            }.apply { gravity = Gravity.CENTER_VERTICAL or Gravity.START }, margem())
        }
    }

    private fun titulo(t: String) = texto(act, t, 20f, true, Cores.TITULO).apply {
        setPadding(0, act.dpE(18), 0, act.dpE(6))
    }

    private fun nota(t: String) = texto(act, t, 14f, false, Cores.TEXTO_SUAVE).apply {
        setPadding(act.dp(4), act.dp(2), act.dp(4), act.dp(4))
    }

    private fun margem() = lp(MATCH_PARENT, WRAP_CONTENT).apply { setMargins(0, act.dp(4), 0, act.dp(4)) }

    private fun linhaSimNao(rotulo: String, valor: Boolean, aoMudar: (Boolean) -> Unit) = LinearLayout(act).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        addView(TextView(act).apply {
            text = rotulo
            textSize = 18f * Estilo.escala
            typeface = Estilo.normal
            setTextColor(Cores.TEXTO)
        }, lp(0, WRAP_CONTENT, 1f))
        addView(segmento(act, listOf("Ligado", "Desligado"), if (valor) 0 else 1) { aoMudar(it == 0) },
            lp(0, WRAP_CONTENT, 1.4f))
    }
}
