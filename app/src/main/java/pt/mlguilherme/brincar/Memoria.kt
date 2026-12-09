package pt.mlguilherme.brincar

import android.graphics.Color

class Memoria(act: MainActivity) : Jogo(act, "pares", "Pares", 0xFFB2EBF2.toInt(), 3) {

    private class Item(val emoji: String, val nome: String)
    private class Tema(val nome: String, val itens: List<Item>)

    private val temas = listOf(
        Tema("animais", listOf(
            Item("🐶", "cão"), Item("🐱", "gato"), Item("🐮", "vaca"), Item("🐷", "porco"),
            Item("🐸", "sapo"), Item("🐵", "macaco"), Item("🦁", "leão"), Item("🐟", "peixe"),
            Item("🐰", "coelho"), Item("🐻", "urso"), Item("🐔", "galinha"), Item("🐘", "elefante"),
        )),
        Tema("fruta", listOf(
            Item("🍎", "maçã"), Item("🍌", "banana"), Item("🍇", "uvas"), Item("🍓", "morango"),
            Item("🍊", "laranja"), Item("🍐", "pera"), Item("🍉", "melancia"), Item("🍒", "cerejas"),
            Item("🍍", "ananás"), Item("🍋", "limão"), Item("🥝", "kiwi"), Item("🍑", "pêssego"),
        )),
        Tema("transportes", listOf(
            Item("🚗", "carro"), Item("🚌", "autocarro"), Item("🚂", "comboio"), Item("✈️", "avião"),
            Item("🚲", "bicicleta"), Item("🚀", "foguetão"), Item("🚁", "helicóptero"), Item("⛵", "barco"),
            Item("🚒", "carro dos bombeiros"), Item("🚑", "ambulância"), Item("🚜", "trator"), Item("🏍️", "mota"),
        )),
    )
    private val corVerso = 0xFF4DB6AC.toInt()
    private var ordemTemas: List<Tema> = emptyList()

    override fun preparar() {
        ordemTemas = temas.shuffled()
    }

    override fun novaRonda() {
        val tema = ordemTemas[ronda % ordemTemas.size]
        val pares = listOf(3, 4, 6)[ronda]
        val baralho = tema.itens.shuffled().take(pares).let { (it + it).shuffled() }
        val virada = BooleanArray(baralho.size)
        var aberta = -1
        var encontrados = 0
        var espera = false
        val faces = baralho.map { textoAuto(act, "?", 120, Color.WHITE, true) }
        val cartoes = faces.map { Cartao(act, it, null, corVerso) }
        val dist = 8000 * resources.displayMetrics.density
        cartoes.forEach { it.cameraDistance = dist }

        fun virar(i: Int, cima: Boolean) {
            virada[i] = cima
            val c = cartoes[i]
            c.animate().rotationY(90f).setDuration(140).withEndAction {
                faces[i].text = if (cima) baralho[i].emoji else "?"
                c.pintar(if (cima) Color.WHITE else corVerso)
                c.rotationY = -90f
                c.animate().rotationY(0f).setDuration(140).start()
            }.start()
        }

        cartoes.forEachIndexed { i, c ->
            c.setOnClickListener {
                if (bloqueado || espera || virada[i]) return@setOnClickListener
                sons.tocar(Som.VIRAR)
                virar(i, true)
                falar(baralho[i].nome)
                if (aberta < 0) {
                    aberta = i
                    return@setOnClickListener
                }
                val j = aberta
                aberta = -1
                if (baralho[i] === baralho[j]) {
                    cartoes[i].destacar()
                    cartoes[j].destacar()
                    encontrados++
                    if (encontrados == pares) {
                        espera = true
                        atrasar(900) { acertou("Encontraste todos os pares!") }
                    } else {
                        sons.tocar(Som.CERTO)
                        mascote.feliz()
                        falar("São iguais!", fila = true)
                    }
                } else {
                    espera = true
                    atrasar(1400) {
                        virar(i, false)
                        virar(j, false)
                        espera = false
                    }
                }
            }
        }
        colocar(Grelha(act, 0.85f).com(cartoes))
        instruir(
            if (ronda == 0) "Vira duas cartas de cada vez e encontra os pares de ${tema.nome}."
            else "Agora encontra os pares de ${tema.nome}."
        )
    }
}
