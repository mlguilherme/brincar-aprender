package pt.mlguilherme.brincar

import android.animation.ObjectAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.min

object Estilo {
    var normal: Typeface = Typeface.DEFAULT
        private set
    var negrito: Typeface = Typeface.DEFAULT_BOLD
        private set
    /** 1.0 em telefones; maior em tablets. */
    var escala = 1f
        private set

    fun iniciar(ctx: Context) {
        try {
            normal = ctx.resources.getFont(R.font.andika)
            negrito = ctx.resources.getFont(R.font.andika_bold)
        } catch (e: Exception) {
            // fica a letra do sistema
        }
        val sw = ctx.resources.configuration.smallestScreenWidthDp
        escala = when {
            sw >= 720 -> 1.4f
            sw >= 600 -> 1.25f
            else -> 1f
        }
    }
}

object Cores {
    val FUNDO_CIMA = 0xFFFBF5EE.toInt()
    val FUNDO_BAIXO = 0xFFF2E2D5.toInt()
    val TEXTO = 0xFF4A2A23.toInt()
    val TEXTO_SUAVE = 0xFF9A7468.toInt()
    val TITULO = 0xFF7E2F2B.toInt()
    val BORDA = 0xFFEBDCD1.toInt()
    val VERDE = 0xFF6F9E6A.toInt()
    val CINZA = 0xFFC7B3A8.toInt()
    val LARANJA = 0xFFD98B4E.toInt()
    val SELECIONADO = 0xFFEFC0B2.toInt()
    val NEUTRO = 0xFFF6ECE5.toInt()
    val TERRA = 0xFFCA6249.toInt()
}

fun Context.dp(v: Int): Int = (v * resources.displayMetrics.density + 0.5f).toInt()

/** dp multiplicado pela escala do ecrã (maior em tablets). */
fun Context.dpE(v: Int): Int = (v * Estilo.escala * resources.displayMetrics.density + 0.5f).toInt()

fun lp(w: Int, h: Int, peso: Float = 0f) = LinearLayout.LayoutParams(w, h, peso)

fun fundoRedondo(cor: Int, raio: Float, borda: Int = 0, corBorda: Int = 0) = GradientDrawable().apply {
    setColor(cor)
    cornerRadius = raio
    if (borda > 0) setStroke(borda, corBorda)
}

fun fundoApp() = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(Cores.FUNDO_CIMA, Cores.FUNDO_BAIXO))

/** Logótipo in.Pulso com a altura [alt] em dp (escalada em tablets). */
fun logo(ctx: Context, alt: Int) = ImageView(ctx).apply {
    setImageResource(R.drawable.logo_inpulso)
    adjustViewBounds = true
    maxHeight = ctx.dpE(alt)
    contentDescription = "in.Pulso – Co-Work Terapêutico"
}

fun escurecer(cor: Int, f: Float = 0.8f): Int =
    Color.rgb((Color.red(cor) * f).toInt(), (Color.green(cor) * f).toInt(), (Color.blue(cor) * f).toInt())

/** Texto (ou emoji) que se ajusta ao espaço disponível. */
fun textoAuto(ctx: Context, t: String, max: Int = 160, cor: Int = Cores.TEXTO, negrito: Boolean = false): TextView =
    TextView(ctx).apply {
        text = t
        gravity = Gravity.CENTER
        setTextColor(cor)
        typeface = if (negrito) Estilo.negrito else Estilo.normal
        maxLines = 1
        includeFontPadding = false
        setAutoSizeTextTypeUniformWithConfiguration(12, max, 2, TypedValue.COMPLEX_UNIT_SP)
    }

fun texto(ctx: Context, t: String, sp: Float, negrito: Boolean = false, cor: Int = Cores.TEXTO) = TextView(ctx).apply {
    text = t
    textSize = sp * Estilo.escala
    setTextColor(cor)
    typeface = if (negrito) Estilo.negrito else Estilo.normal
}

fun botao(ctx: Context, t: String, cor: Int, tam: Float = 20f, aoTocar: () -> Unit) =
    texto(ctx, t, tam, true, if (cor == Cores.TERRA) Color.WHITE else Cores.TEXTO).apply {
    gravity = Gravity.CENTER
    setPadding(ctx.dpE(18), ctx.dpE(10), ctx.dpE(18), ctx.dpE(10))
    background = fundoRedondo(cor, ctx.dpE(26).toFloat(), ctx.dp(2), escurecer(cor, 0.85f))
    elevation = ctx.dp(2).toFloat()
    efeitoToque()
    setOnClickListener { aoTocar() }
}

fun botaoRedondo(ctx: Context, t: String, aoTocar: () -> Unit) = TextView(ctx).apply {
    text = t
    textSize = 24f * Estilo.escala
    gravity = Gravity.CENTER
    val s = ctx.dpE(52)
    minWidth = s
    minHeight = s
    background = fundoRedondo(Color.WHITE, s / 2f, ctx.dp(2), Cores.BORDA)
    elevation = ctx.dp(3).toFloat()
    efeitoToque()
    setOnClickListener { aoTocar() }
}

/** Ligeiro "afundar" ao tocar, para dar resposta tátil visual. */
@SuppressLint("ClickableViewAccessibility")
fun View.efeitoToque() {
    setOnTouchListener { v, e ->
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> v.animate().scaleX(0.94f).scaleY(0.94f).setDuration(80).start()
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> v.animate().scaleX(1f).scaleY(1f).setDuration(120).start()
        }
        false
    }
}

class Cartao(
    ctx: Context,
    val conteudo: View,
    legenda: String? = null,
    private var cor: Int = Color.WHITE,
    tamLegenda: Float = 17f,
) : LinearLayout(ctx) {
    val txtLegenda: TextView? = legenda?.let {
        texto(ctx, it, tamLegenda, true).apply {
            gravity = Gravity.CENTER
            maxLines = 2
        }
    }
    private var borda = ctx.dp(2)
    private var corBorda = bordaBase()

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER
        val p = ctx.dpE(8)
        setPadding(p, p, p, p)
        addView(conteudo, lp(MATCH_PARENT, 0, 1f))
        txtLegenda?.let { addView(it, lp(MATCH_PARENT, WRAP_CONTENT)) }
        legenda?.let { contentDescription = it }
        elevation = ctx.dp(4).toFloat()
        isClickable = true
        efeitoToque()
        atualizar()
    }

    private fun bordaBase() = if (cor == Color.WHITE) Cores.BORDA else escurecer(cor, 0.88f)

    fun pintar(c: Int) {
        cor = c
        if (borda == context.dp(2)) corBorda = bordaBase()
        atualizar()
    }

    fun normal() {
        borda = context.dp(2)
        corBorda = bordaBase()
        atualizar()
    }

    fun destacar(c: Int = Cores.VERDE) {
        borda = context.dpE(5)
        corBorda = c
        atualizar()
    }

    private fun atualizar() {
        background = fundoRedondo(cor, context.dpE(22).toFloat(), borda, corBorda)
    }
}

/**
 * Grelha que escolhe sozinha o número de colunas para que os cartões fiquem
 * o maior possível — funciona em telefone, tablet, vertical e horizontal.
 */
class Grelha(ctx: Context, private val proporcao: Float = 1f, private val margem: Int = ctx.dpE(6)) : ViewGroup(ctx) {
    var maxColunas = 99
    private var cols = 1
    private var cellW = 0
    private var cellH = 0
    private var offX = 0
    private var offY = 0

    fun com(itens: List<View>): Grelha {
        itens.forEach { addView(it) }
        return this
    }

    override fun onMeasure(wSpec: Int, hSpec: Int) {
        val w = MeasureSpec.getSize(wSpec)
        var h = MeasureSpec.getSize(hSpec)
        if (MeasureSpec.getMode(hSpec) == MeasureSpec.UNSPECIFIED) h = w
        val n = childCount
        if (n == 0) {
            setMeasuredDimension(w, h)
            return
        }
        val aw = w - paddingLeft - paddingRight
        val ah = h - paddingTop - paddingBottom
        var melhor = 1
        var melhorArea = -1f
        for (c in 1..min(n, maxColunas)) {
            val r = (n + c - 1) / c
            val ef = min(aw.toFloat() / c, ah.toFloat() / r * proporcao)
            val area = ef * ef / proporcao
            if (area > melhorArea + 0.5f) {
                melhorArea = area
                melhor = c
            }
        }
        cols = melhor
        val linhas = (n + cols - 1) / cols
        var cw = aw / cols
        var ch = ah / linhas
        val maxH = (cw / proporcao * 1.35f).toInt()
        if (ch > maxH) ch = maxH
        val maxW = (ch * proporcao * 1.35f).toInt()
        if (cw > maxW) cw = maxW
        cellW = cw
        cellH = ch
        offX = paddingLeft + (aw - cw * cols) / 2
        offY = paddingTop + (ah - ch * linhas) / 2
        val ws = MeasureSpec.makeMeasureSpec(maxOf(0, cw - 2 * margem), MeasureSpec.EXACTLY)
        val hs = MeasureSpec.makeMeasureSpec(maxOf(0, ch - 2 * margem), MeasureSpec.EXACTLY)
        for (i in 0 until n) getChildAt(i).measure(ws, hs)
        setMeasuredDimension(w, h)
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val n = childCount
        if (n == 0) return
        val linhas = (n + cols - 1) / cols
        for (i in 0 until n) {
            val row = i / cols
            val col = i % cols
            val naLinha = if (row == linhas - 1) n - row * cols else cols
            val extra = (cols - naLinha) * cellW / 2
            val x = offX + extra + col * cellW + margem
            val y = offY + row * cellH + margem
            val v = getChildAt(i)
            v.layout(x, y, x + v.measuredWidth, y + v.measuredHeight)
        }
    }
}

/** Divide o espaço por pesos: em coluna no modo vertical, lado a lado no horizontal. */
class Painel(ctx: Context) : ViewGroup(ctx) {
    private val pesos = ArrayList<Float>()
    private val espaco = ctx.dpE(8)
    private var vertical = true

    fun juntar(v: View, peso: Float): Painel {
        pesos.add(peso)
        addView(v)
        return this
    }

    override fun onMeasure(wSpec: Int, hSpec: Int) {
        val w = MeasureSpec.getSize(wSpec)
        val h = MeasureSpec.getSize(hSpec)
        vertical = h >= w * 0.85f
        val total = pesos.sum()
        val livre = (if (vertical) h else w) - espaco * (childCount - 1)
        for (i in 0 until childCount) {
            val s = MeasureSpec.makeMeasureSpec((livre * pesos[i] / total).toInt(), MeasureSpec.EXACTLY)
            val wE = MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY)
            val hE = MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY)
            if (vertical) getChildAt(i).measure(wE, s) else getChildAt(i).measure(s, hE)
        }
        setMeasuredDimension(w, h)
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        var pos = 0
        for (i in 0 until childCount) {
            val v = getChildAt(i)
            if (vertical) {
                v.layout(0, pos, v.measuredWidth, pos + v.measuredHeight)
                pos += v.measuredHeight + espaco
            } else {
                v.layout(pos, 0, pos + v.measuredWidth, v.measuredHeight)
                pos += v.measuredWidth + espaco
            }
        }
    }
}

/** Botões em linha onde só um fica escolhido (ex.: Lenta / Normal / Rápida). */
fun segmento(ctx: Context, opcoes: List<String>, escolhido: Int, aoEscolher: (Int) -> Unit): LinearLayout {
    val linha = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
    val botoes = ArrayList<TextView>()
    var atual = escolhido
    fun pintar() = botoes.forEachIndexed { i, b ->
        val c = if (i == atual) Cores.SELECIONADO else Cores.NEUTRO
        b.background = fundoRedondo(c, ctx.dpE(22).toFloat(), ctx.dp(2), escurecer(c, 0.85f))
    }
    opcoes.forEachIndexed { i, t ->
        val b = botao(ctx, t, Cores.NEUTRO, 17f) {
            atual = i
            pintar()
            aoEscolher(i)
        }
        botoes.add(b)
        linha.addView(b, lp(0, WRAP_CONTENT, 1f).apply { setMargins(ctx.dp(4), ctx.dp(4), ctx.dp(4), ctx.dp(4)) })
    }
    pintar()
    return linha
}

fun View.pulsar() {
    animate().cancel()
    scaleX = 1f
    scaleY = 1f
    animate().scaleX(1.1f).scaleY(1.1f).setDuration(140).withEndAction {
        animate().scaleX(1f).scaleY(1f).setDuration(160).start()
    }.start()
}

/** Abanão suave (sem som de erro) para indicar "ainda não". */
fun View.abanar() {
    ObjectAnimator.ofFloat(this, "translationX", 0f, 14f, -14f, 9f, -9f, 0f).setDuration(420).start()
}
