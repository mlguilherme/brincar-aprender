package pt.mlguilherme.brincar

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.view.View
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

class FormaView(ctx: Context, private val forma: Int, cor: Int) : View(ctx) {
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cor }
    private val traco = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = escurecer(cor, 0.75f)
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
    }
    private val path = Path()

    override fun onDraw(c: Canvas) {
        val cx = width / 2f
        val cy = height / 2f
        val r = min(width, height) * 0.4f
        traco.strokeWidth = r * 0.06f
        path.reset()
        when (forma) {
            0 -> path.addCircle(cx, cy, r, Path.Direction.CW)
            1 -> path.addRoundRect(cx - r * 0.85f, cy - r * 0.85f, cx + r * 0.85f, cy + r * 0.85f, r * 0.12f, r * 0.12f, Path.Direction.CW)
            2 -> {
                path.moveTo(cx, cy - r)
                path.lineTo(cx + r * 0.95f, cy + r * 0.75f)
                path.lineTo(cx - r * 0.95f, cy + r * 0.75f)
                path.close()
            }
            3 -> {
                for (i in 0 until 10) {
                    val raio = if (i % 2 == 0) r else r * 0.45f
                    val a = -PI / 2 + i * PI / 5
                    val x = cx + (raio * cos(a)).toFloat()
                    val y = cy + (raio * sin(a)).toFloat()
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
            }
            4 -> {
                path.moveTo(cx, cy + r * 0.85f)
                path.cubicTo(cx - r * 1.3f, cy - r * 0.1f, cx - r * 0.6f, cy - r, cx, cy - r * 0.35f)
                path.cubicTo(cx + r * 0.6f, cy - r, cx + r * 1.3f, cy - r * 0.1f, cx, cy + r * 0.85f)
                path.close()
            }
            else -> {
                path.moveTo(cx, cy - r)
                path.lineTo(cx + r * 0.7f, cy)
                path.lineTo(cx, cy + r)
                path.lineTo(cx - r * 0.7f, cy)
                path.close()
            }
        }
        c.drawPath(path, fill)
        c.drawPath(path, traco)
    }
}

class CoresFormas(act: MainActivity) : Jogo(act, "formas", "Cores e formas", 0xFFBBDEFB.toInt(), 6) {

    private class Forma(val nome: String, val fem: Boolean) {
        val art get() = if (fem) "a" else "o"
        val um get() = if (fem) "uma" else "um"
        val esse get() = if (fem) "Essa" else "Esse"
    }

    private class CorN(val cor: Int, val m: String, val f: String)

    private val formas = listOf(
        Forma("círculo", false), Forma("quadrado", false), Forma("triângulo", false),
        Forma("estrela", true), Forma("coração", false), Forma("losango", false),
    )
    private val cores = listOf(
        CorN(0xFFEF5350.toInt(), "vermelho", "vermelha"),
        CorN(0xFF42A5F5.toInt(), "azul", "azul"),
        CorN(0xFFFFCA28.toInt(), "amarelo", "amarela"),
        CorN(0xFF66BB6A.toInt(), "verde", "verde"),
        CorN(0xFFAB47BC.toInt(), "roxo", "roxa"),
        CorN(0xFFFFA726.toInt(), "laranja", "laranja"),
    )
    private var erros = 0

    private fun adj(f: Forma, c: CorN) = if (f.fem) c.f else c.m

    override fun novaRonda() {
        erros = 0
        val modo = ronda / 2 // 0: só cor, 1: só forma, 2: forma e cor
        val alvo: Pair<Int, Int>
        val opcoes: List<Pair<Int, Int>>
        when (modo) {
            0 -> {
                val f = formas.indices.random()
                val cs = cores.indices.shuffled().take(3)
                alvo = f to cs[0]
                opcoes = cs.map { f to it }
            }
            1 -> {
                val c = cores.indices.random()
                val fs = formas.indices.shuffled().take(3)
                alvo = fs[0] to c
                opcoes = fs.map { it to c }
            }
            else -> {
                val fs = formas.indices.shuffled()
                val cs = cores.indices.shuffled()
                alvo = fs[0] to cs[0]
                opcoes = listOf(alvo, fs[1] to cs[0], fs[0] to cs[1], fs[2] to cs[2])
            }
        }
        val baralho = opcoes.shuffled()
        val fa = formas[alvo.first]
        val ca = cores[alvo.second]
        val pergunta = when (modo) {
            0 -> "Toca na cor ${ca.f}."
            1 -> "Toca n${fa.art} ${fa.nome}."
            else -> "Toca n${fa.art} ${fa.nome} ${adj(fa, ca)}."
        }
        val sucesso = when (modo) {
            0 -> "Muito bem! É a cor ${ca.f}."
            1 -> "Muito bem! É ${fa.um} ${fa.nome}."
            else -> "Muito bem! É ${fa.um} ${fa.nome} ${adj(fa, ca)}."
        }

        val cartoes = baralho.map { (f, c) -> Cartao(act, FormaView(act, f, cores[c].cor)) }
        val certo = cartoes[baralho.indexOf(alvo)]
        cartoes.forEachIndexed { k, c ->
            c.setOnClickListener {
                if (bloqueado) return@setOnClickListener
                if (baralho[k] == alvo) {
                    c.destacar()
                    c.pulsar()
                    cartoes.filter { it !== c }.forEach { it.alpha = 0.35f }
                    acertou(sucesso)
                } else {
                    erros++
                    c.abanar()
                    if (erros >= 2) certo.destacar()
                    val fx = formas[baralho[k].first]
                    val cx = cores[baralho[k].second]
                    val desc = when (modo) {
                        0 -> "Essa é a cor ${cx.f}."
                        1 -> "${fx.esse} é ${fx.um} ${fx.nome}."
                        else -> "${fx.esse} é ${fx.um} ${fx.nome} ${adj(fx, cx)}."
                    }
                    tentar("$desc Tenta outra vez.")
                }
            }
        }
        colocar(Grelha(act).com(cartoes))
        instruir(pergunta)
    }
}
