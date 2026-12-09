package pt.mlguilherme.brincar

class Contar(act: MainActivity) : Jogo(act, "contar", "Contar", 0xFFEDD3A3.toInt(), 6) {

    private class Obj(val emoji: String, val sing: String, val plural: String, val fem: Boolean)

    private val objs = listOf(
        Obj("🍎", "maçã", "maçãs", true), Obj("⚽", "bola", "bolas", true),
        Obj("⭐", "estrela", "estrelas", true), Obj("🐟", "peixe", "peixes", false),
        Obj("🚗", "carro", "carros", false), Obj("🌸", "flor", "flores", true),
        Obj("🐤", "pintainho", "pintainhos", false), Obj("🍪", "bolacha", "bolachas", true),
        Obj("🎈", "balão", "balões", false), Obj("🦋", "borboleta", "borboletas", true),
    )
    private val numeros = listOf("zero", "um", "dois", "três", "quatro", "cinco", "seis", "sete", "oito", "nove", "dez")
    private val faixas = listOf(1..3, 2..4, 2..5, 3..6, 4..8, 5..10)
    private var sessao: List<Obj> = emptyList()
    private var erros = 0

    private fun num(n: Int, fem: Boolean) = when {
        fem && n == 1 -> "uma"
        fem && n == 2 -> "duas"
        else -> numeros[n]
    }

    override fun preparar() {
        sessao = objs.shuffled().take(totalRondas)
    }

    override fun novaRonda() {
        erros = 0
        val o = sessao[ronda]
        val n = faixas[ronda].random()
        val cada = if (o.fem) "uma" else "um"
        val itens = List(n) { Cartao(act, textoAuto(act, o.emoji), " ", tamLegenda = 20f) }
        val marcado = BooleanArray(n)
        var contados = 0

        fun limpar() {
            contados = 0
            marcado.fill(false)
            itens.forEach { it.txtLegenda?.text = " "; it.normal() }
        }

        itens.forEachIndexed { i, c ->
            c.setOnClickListener {
                if (bloqueado || marcado[i]) return@setOnClickListener
                marcado[i] = true
                contados++
                c.txtLegenda?.text = contados.toString()
                c.destacar(Cores.LARANJA)
                c.pulsar()
                sons.tocar(Som.TOQUE)
                falar(num(contados, o.fem).replaceFirstChar { it.uppercase() })
            }
        }

        val opcoes = (maxOf(1, n - 2)..minOf(10, n + 2)).filter { it != n }.shuffled().take(2).plus(n).sorted()
        val botoes = opcoes.map { Cartao(act, textoAuto(act, it.toString(), 120, Cores.TITULO, true), null, 0xFFF6E3D6.toInt()) }
        val certo = botoes[opcoes.indexOf(n)]
        botoes.forEachIndexed { k, b ->
            b.setOnClickListener {
                if (bloqueado) return@setOnClickListener
                if (opcoes[k] == n) {
                    b.destacar()
                    b.pulsar()
                    acertou(
                        if (n == 1) "Isso mesmo! Há ${num(1, o.fem)} ${o.sing}."
                        else "Isso mesmo! Há ${num(n, o.fem)} ${o.plural}."
                    )
                } else {
                    erros++
                    b.abanar()
                    limpar()
                    if (erros >= 2) certo.destacar()
                    tentar("Ainda não. Vamos contar juntos. Toca em cada $cada.")
                }
            }
        }

        val numerosGrelha = Grelha(act, 1.2f).com(botoes).apply { maxColunas = 3 }
        colocar(Painel(act).juntar(Grelha(act).com(itens), 1.7f).juntar(numerosGrelha, 0.75f))
        instruir("${if (o.fem) "Quantas" else "Quantos"} ${o.plural} há? Toca em cada $cada para contar.")
    }
}
