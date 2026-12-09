package pt.mlguilherme.brincar

/** Ouvir e encontrar: compreensão de palavras (vocabulário recetivo). */
class Palavras(act: MainActivity) : Jogo(act, "palavras", "Ouvir e encontrar", 0xFFFFCDD2.toInt(), 6) {

    private class P(val emoji: String, val nome: String, val fem: Boolean) {
        val art get() = if (fem) "a" else "o"
    }

    private val categorias = listOf(
        listOf(
            P("🍎", "maçã", true), P("🍌", "banana", true), P("🍓", "morango", false), P("🍊", "laranja", true),
            P("🍐", "pera", true), P("🍉", "melancia", true), P("🍍", "ananás", false), P("🍋", "limão", false),
            P("🥕", "cenoura", true), P("🥦", "brócolo", false),
        ),
        listOf(
            P("🐶", "cão", false), P("🐱", "gato", false), P("🐮", "vaca", true), P("🐷", "porco", false),
            P("🐴", "cavalo", false), P("🐑", "ovelha", true), P("🦆", "pato", false), P("🐔", "galinha", true),
            P("🐭", "rato", false), P("🐸", "sapo", false),
        ),
        listOf(
            P("👕", "camisola", true), P("👗", "vestido", false), P("🧢", "boné", false), P("👒", "chapéu", false),
            P("🧦", "meia", true), P("🧣", "cachecol", false), P("👞", "sapato", false), P("🎒", "mochila", true),
        ),
        listOf(
            P("🚗", "carro", false), P("🚌", "autocarro", false), P("🚂", "comboio", false), P("✈️", "avião", false),
            P("🚲", "bicicleta", true), P("⛵", "barco", false), P("🚁", "helicóptero", false), P("🚜", "trator", false),
        ),
        listOf(
            P("🛏️", "cama", true), P("🚪", "porta", true), P("📺", "televisão", true), P("🔑", "chave", true),
            P("📕", "livro", false), P("⏰", "relógio", false), P("☂️", "guarda-chuva", false), P("✏️", "lápis", false),
            P("✂️", "tesoura", true), P("🥄", "colher", true),
        ),
    )
    private val nOpcoes = listOf(2, 3, 3, 4, 4, 6)
    private var erros = 0
    private var ordemCat: List<List<P>> = emptyList()

    override fun preparar() {
        ordemCat = categorias.shuffled()
    }

    override fun novaRonda() {
        erros = 0
        val cat = ordemCat[ronda % ordemCat.size]
        val opcoes = cat.shuffled().take(nOpcoes[ronda])
        val alvo = opcoes.random()
        val cartoes = opcoes.map { Cartao(act, textoAuto(act, it.emoji), " ") }
        val certo = cartoes[opcoes.indexOf(alvo)]
        cartoes.forEachIndexed { k, c ->
            c.setOnClickListener {
                if (bloqueado) return@setOnClickListener
                val p = opcoes[k]
                if (p === alvo) {
                    c.destacar()
                    c.pulsar()
                    c.txtLegenda?.text = p.nome
                    cartoes.filter { it !== c }.forEach { it.alpha = 0.35f }
                    acertou("Muito bem! É ${p.art} ${p.nome}.")
                } else {
                    erros++
                    c.abanar()
                    c.txtLegenda?.text = p.nome
                    if (erros >= 2) certo.destacar()
                    tentar("Isto é ${if (p.fem) "uma" else "um"} ${p.nome}. Onde está ${alvo.art} ${alvo.nome}?")
                }
            }
        }
        colocar(Grelha(act, 0.95f).com(cartoes))
        instruir("Onde está ${alvo.art} ${alvo.nome}?")
    }
}
