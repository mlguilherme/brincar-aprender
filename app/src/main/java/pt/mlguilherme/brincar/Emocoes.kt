package pt.mlguilherme.brincar

class Emocoes(act: MainActivity) : Jogo(act, "emocoes", "Emoções", 0xFFFFD8A8.toInt(), 6) {

    private class Emo(val emoji: String, val m: String, val f: String, val positiva: Boolean)
    private class Sit(val cena: String, val texto: String, val nome: String, val fem: Boolean, val emo: Int)

    private val emos = listOf(
        Emo("😊", "feliz", "feliz", true),
        Emo("😢", "triste", "triste", false),
        Emo("😠", "zangado", "zangada", false),
        Emo("😮", "surpreendido", "surpreendida", true),
        Emo("😨", "assustado", "assustada", false),
        Emo("😌", "calmo", "calma", true),
    )

    private val sits = listOf(
        Sit("🎁", "O Tomás recebeu um presente.", "o Tomás", false, 0),
        Sit("🎂", "Hoje é o aniversário do Pedro.", "o Pedro", false, 0),
        Sit("🏖️", "A Beatriz está a brincar na praia.", "a Beatriz", true, 0),
        Sit("🍦", "O gelado da Maria caiu ao chão.", "a Maria", true, 1),
        Sit("🎈", "O balão da Inês voou para longe.", "a Inês", true, 1),
        Sit("🧸", "O ursinho do Duarte rasgou-se.", "o Duarte", false, 1),
        Sit("🚂", "Um menino tirou o comboio ao Rui sem pedir.", "o Rui", false, 2),
        Sit("🧩", "Um menino desmanchou o puzzle da Carolina de propósito.", "a Carolina", true, 2),
        Sit("🌈", "A Ana viu um arco-íris enorme no céu!", "a Ana", true, 3),
        Sit("🎩", "O Gonçalo viu um coelho sair de um chapéu!", "o Gonçalo", false, 3),
        Sit("⛈️", "O João ouviu um trovão muito forte.", "o João", false, 4),
        Sit("🐕", "Um cão grande ladrou muito alto ao pé da Leonor.", "a Leonor", true, 4),
        Sit("🛁", "A Sofia está num banho quentinho e tranquilo.", "a Sofia", true, 5),
        Sit("🎶", "O Martim está deitado a ouvir uma música suave.", "o Martim", false, 5),
    )

    private var erros = 0
    private var alvosRec: List<Int> = emptyList()
    private var sitsSessao: List<Sit> = emptyList()

    override fun preparar() {
        alvosRec = emos.indices.shuffled().take(3)
        sitsSessao = sits.shuffled().take(3)
    }

    override fun novaRonda() {
        erros = 0
        val alvo: Int
        val topo: String
        val pergunta: String
        val sucesso: String
        val dica: String
        val opcoes: List<Int>
        if (ronda < 3) {
            alvo = alvosRec[ronda]
            val e = emos[alvo]
            topo = e.f
            pergunta = "Toca na cara ${e.f}."
            sucesso = "Muito bem! Esta cara está ${e.f}."
            dica = "Olha bem para a cara. Tenta outra vez."
            val n = ronda + 2
            opcoes = (listOf(alvo) + emos.indices.filter { it != alvo }.shuffled().take(n - 1)).shuffled()
        } else {
            val s = sitsSessao[ronda - 3]
            alvo = s.emo
            val e = emos[alvo]
            topo = s.cena
            pergunta = "${s.texto} Como se sente ${s.nome}?"
            sucesso = "Isso! ${s.nome.replaceFirstChar { it.uppercase() }} está ${if (s.fem) e.f else e.m}."
            dica = "Pensa: como te sentirias tu? Tenta outra vez."
            // Distratores com sentimento oposto, para não haver respostas ambíguas.
            opcoes = (listOf(alvo) + emos.indices.filter { emos[it].positiva != e.positiva }.shuffled().take(2)).shuffled()
        }

        val cartoes = opcoes.map { Cartao(act, textoAuto(act, emos[it].emoji), " ") }
        val certo = cartoes[opcoes.indexOf(alvo)]
        cartoes.forEachIndexed { k, c ->
            c.setOnClickListener {
                if (bloqueado) return@setOnClickListener
                if (opcoes[k] == alvo) {
                    c.destacar()
                    c.pulsar()
                    c.txtLegenda?.text = emos[alvo].f
                    cartoes.filter { it !== c }.forEach { it.alpha = 0.35f }
                    acertou(sucesso)
                } else {
                    erros++
                    c.abanar()
                    if (erros >= 2) certo.destacar()
                    tentar(dica)
                }
            }
        }

        val cena = textoAuto(act, topo, 110, escurecer(corTema, 0.55f), true)
        colocar(Painel(act).juntar(cena, 0.7f).juntar(Grelha(act, 0.9f).com(cartoes), 1.5f))
        instruir(pergunta)
    }
}
