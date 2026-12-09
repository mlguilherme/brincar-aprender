package pt.mlguilherme.brincar

import android.view.View

class Rotinas(act: MainActivity) : Jogo(act, "rotinas", "Rotinas", 0xFFC8E6C9.toInt(), 5) {

    private class Passo(val emoji: String, val texto: String, val fala: String)
    private class Rotina(val nome: String, val passos: List<Passo>)

    private val curtas = listOf(
        Rotina("para a escola", listOf(
            Passo("🎒", "pegar na mochila", "pegamos na mochila"),
            Passo("🚌", "apanhar o autocarro", "apanhamos o autocarro"),
            Passo("🏫", "chegar à escola", "chegamos à escola"),
        )),
        Rotina("fazer um desenho", listOf(
            Passo("📄", "pegar numa folha", "pegamos numa folha"),
            Passo("🖍️", "desenhar", "desenhamos"),
            Passo("🖼️", "mostrar o desenho", "mostramos o desenho"),
        )),
    )
    private val medias = listOf(
        Rotina("lavar as mãos", listOf(
            Passo("🚰", "molhar as mãos", "molhamos as mãos"),
            Passo("🧼", "pôr sabão", "pomos sabão"),
            Passo("👐", "esfregar as mãos", "esfregamos as mãos"),
            Passo("💦", "passar as mãos por água", "passamos as mãos por água"),
        )),
        Rotina("plantar uma flor", listOf(
            Passo("🌰", "pôr a semente na terra", "pomos a semente na terra"),
            Passo("💧", "regar a terra", "regamos a terra"),
            Passo("🌱", "nasce uma plantinha", "nasce uma plantinha"),
            Passo("🌻", "cresce uma flor", "cresce uma flor"),
        )),
        Rotina("à casa de banho", listOf(
            Passo("🚽", "usar a sanita", "usamos a sanita"),
            Passo("🧻", "limpar com papel higiénico", "limpamo-nos com papel higiénico"),
            Passo("💦", "puxar o autoclismo", "puxamos o autoclismo"),
            Passo("🧼", "lavar as mãos", "lavamos as mãos"),
        )),
        Rotina("fazer um bolo", listOf(
            Passo("🥚", "partir os ovos", "partimos os ovos"),
            Passo("🥄", "mexer a massa", "mexemos a massa"),
            Passo("🎂", "o bolo fica pronto", "o bolo fica pronto"),
            Passo("😋", "comer uma fatia", "comemos uma fatia"),
        )),
    )
    private val longas = listOf(
        Rotina("começar o dia", listOf(
            Passo("⏰", "acordar", "acordamos"),
            Passo("🚿", "tomar banho", "tomamos banho"),
            Passo("👕", "vestir a roupa", "vestimos a roupa"),
            Passo("🥣", "tomar o pequeno-almoço", "tomamos o pequeno-almoço"),
            Passo("🎒", "ir para a escola", "vamos para a escola"),
        )),
        Rotina("preparar-nos para dormir", listOf(
            Passo("🍽️", "jantar", "jantamos"),
            Passo("🛁", "tomar banho", "tomamos banho"),
            Passo("📖", "ouvir uma história", "ouvimos uma história"),
            Passo("💡", "apagar a luz", "apagamos a luz"),
            Passo("😴", "dormir", "dormimos"),
        )),
    )
    private var sessao: List<Rotina> = emptyList()
    private var erros = 0

    override fun preparar() {
        sessao = listOf(curtas.random()) + medias.shuffled().take(2) + longas.shuffled()
    }

    override fun novaRonda() {
        erros = 0
        val r = sessao[ronda]
        val n = r.passos.size
        var prox = 0

        val slotsTxt = List(n) { textoAuto(act, "${it + 1}", 60, Cores.CINZA, true) }
        val slots = slotsTxt.map { Cartao(act, it, " ", 0xFFF1F8E9.toInt(), 13f) }

        val certa = r.passos.indices.toList()
        var ordem = certa.shuffled()
        while (ordem == certa) ordem = certa.shuffled()
        val cartoes = ordem.map { k -> Cartao(act, textoAuto(act, r.passos[k].emoji), r.passos[k].texto, tamLegenda = 15f) }

        cartoes.forEachIndexed { pos, c ->
            c.setOnClickListener {
                if (bloqueado) return@setOnClickListener
                val k = ordem[pos]
                if (k == prox) {
                    val p = r.passos[k]
                    slotsTxt[k].text = p.emoji
                    slots[k].txtLegenda?.text = p.texto
                    slots[k].pintar(0xFFFFFFFF.toInt())
                    slots[k].destacar()
                    slots[k].pulsar()
                    c.visibility = View.INVISIBLE
                    cartoes.forEach { if (it.visibility == View.VISIBLE) it.normal() }
                    erros = 0
                    prox++
                    sons.tocar(Som.TOQUE)
                    when {
                        prox == n -> acertou("No fim, ${p.fala}. Muito bem! Fizeste tudo pela ordem certa.")
                        prox == 1 -> falar("Primeiro, ${p.fala}. E depois?")
                        else -> falar("Depois, ${p.fala}. E a seguir?")
                    }
                } else {
                    erros++
                    c.abanar()
                    if (erros >= 2) cartoes[ordem.indexOf(prox)].destacar()
                    tentar(if (prox == 0) "Ainda não. O que vem primeiro?" else "Ainda não. O que vem a seguir?")
                }
            }
        }

        val sequencia = Grelha(act, 0.8f, act.dpE(3)).com(slots)
        colocar(Painel(act).juntar(sequencia, 0.9f).juntar(Grelha(act, 0.9f).com(cartoes), 1.6f))
        instruir("Vamos ${r.nome}. O que vem primeiro?")
    }
}
