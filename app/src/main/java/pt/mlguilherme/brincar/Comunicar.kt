package pt.mlguilherme.brincar

import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.FrameLayout
import android.widget.LinearLayout

/** Quadro de comunicação: tocar num cartão diz a frase em voz alta. */
class Comunicar(act: MainActivity) : Jogo(act, "falar", "Falar", 0xFFE1BEE7.toInt(), 0) {

    private class Item(val emoji: String, val rotM: String, val rotF: String, val fraseM: String, val fraseF: String)
    private class Aba(val nome: String, val cor: Int, val itens: List<Item>)

    private fun i(e: String, r: String, f: String) = Item(e, r, r, f, f)

    private val abas = listOf(
        Aba("🙋 Quero", 0xFFE3F2FD.toInt(), listOf(
            i("💧", "Água", "Quero água, por favor."),
            i("🍎", "Comer", "Tenho fome."),
            i("⚽", "Brincar", "Quero brincar."),
            i("🤗", "Abraço", "Quero um abraço."),
            i("🚽", "Casa de banho", "Quero ir à casa de banho."),
            i("🎵", "Música", "Quero ouvir música."),
            i("📖", "Livro", "Quero ler um livro."),
            i("🌳", "Lá fora", "Quero ir lá para fora."),
            i("🏠", "Casa", "Quero ir para casa."),
        )),
        Aba("💛 Sinto", 0xFFFFF8E1.toInt(), listOf(
            i("😊", "Feliz", "Estou feliz."),
            i("😢", "Triste", "Estou triste."),
            Item("😠", "Zangado", "Zangada", "Estou zangado.", "Estou zangada."),
            Item("😴", "Cansado", "Cansada", "Estou cansado.", "Estou cansada."),
            Item("😨", "Assustado", "Assustada", "Estou assustado.", "Estou assustada."),
            i("🤕", "Dói-me", "Dói-me. Estou com dores."),
            i("🥶", "Frio", "Tenho frio."),
            i("🥵", "Calor", "Tenho calor."),
            i("🙉", "Barulho", "Há muito barulho."),
        )),
        Aba("💬 Preciso", 0xFFF3E5F5.toInt(), listOf(
            i("🆘", "Ajuda", "Preciso de ajuda, por favor."),
            i("✋", "Pausa", "Preciso de uma pausa."),
            i("👍", "Sim", "Sim."),
            i("👎", "Não", "Não."),
            i("➕", "Mais", "Quero mais, por favor."),
            i("🏁", "Acabei", "Já acabei."),
            i("⏳", "Espera", "Espera um bocadinho, por favor."),
            i("🙅", "Não gosto", "Não gosto disto."),
            Item("🙏", "Obrigado", "Obrigada", "Obrigado.", "Obrigada."),
        )),
    )
    private var aba = 0
    private var zonaGrelha = FrameLayout(act)

    override fun novaRonda() {
        zonaGrelha = FrameLayout(act)
        val col = LinearLayout(act).apply { orientation = LinearLayout.VERTICAL }
        col.addView(segmento(act, abas.map { it.nome }, aba) {
            aba = it
            sons.tocar(Som.TOQUE)
            mostrarAba()
        }, lp(MATCH_PARENT, WRAP_CONTENT))
        col.addView(zonaGrelha, lp(MATCH_PARENT, 0, 1f))
        colocar(col)
        mostrarAba()
        instruir("Toca num cartão para dizer o que sentes ou o que queres.")
    }

    private fun mostrarAba() {
        val a = abas[aba]
        val menina = prefs.menina
        val cartoes = a.itens.map { x ->
            Cartao(act, textoAuto(act, x.emoji), if (menina) x.rotF else x.rotM, a.cor, 16f).apply {
                setOnClickListener {
                    pulsar()
                    instruir(if (menina) x.fraseF else x.fraseM)
                }
            }
        }
        zonaGrelha.removeAllViews()
        zonaGrelha.addView(Grelha(act, 0.95f, act.dpE(5)).com(cartoes))
    }
}
