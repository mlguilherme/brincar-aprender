package pt.mlguilherme.brincar

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

class Prefs(ctx: Context) {
    private val sp = ctx.getSharedPreferences("brincar", Context.MODE_PRIVATE)

    var voz: Boolean
        get() = sp.getBoolean("voz", true)
        set(v) = sp.edit().putBoolean("voz", v).apply()
    var sons: Boolean
        get() = sp.getBoolean("sons", true)
        set(v) = sp.edit().putBoolean("sons", v).apply()
    var celebracoes: Boolean
        get() = sp.getBoolean("celebracoes", true)
        set(v) = sp.edit().putBoolean("celebracoes", v).apply()
    var menina: Boolean
        get() = sp.getBoolean("menina", false)
        set(v) = sp.edit().putBoolean("menina", v).apply()
    var vozNome: String
        get() = sp.getString("vozNome", "") ?: ""
        set(v) = sp.edit().putString("vozNome", v).apply()
    var velocidade: Float
        get() = sp.getFloat("velocidade", 0.85f)
        set(v) = sp.edit().putFloat("velocidade", v).apply()

    val estrelas: Int get() = sp.getInt("estrelas", 0)

    fun estrelasDe(jogo: String) = sp.getInt("estrelas_$jogo", 0)

    fun ganharEstrela(jogo: String): Int {
        val total = estrelas + 1
        sp.edit().putInt("estrelas", total).putInt("estrelas_$jogo", estrelasDe(jogo) + 1).apply()
        return total
    }

    fun reporEstrelas() {
        val e = sp.edit()
        sp.all.keys.filter { it.startsWith("estrelas") }.forEach { e.remove(it) }
        e.apply()
    }
}

/**
 * Voz do sistema, sempre em português de Portugal.
 * Se não houver voz pt-PT instalada, a app fica em silêncio (nunca usa pt-BR) e avisa os pais.
 */
class Voz(private val ctx: Context, private val prefs: Prefs, private val aoVerificar: (ptPT: Boolean) -> Unit) :
    TextToSpeech.OnInitListener {

    private val handler = Handler(Looper.getMainLooper())
    private val callbacks = HashMap<String, () -> Unit>()
    private var pendente: Pair<String, (() -> Unit)?>? = null
    private var estado = 0 // 0 a iniciar, 1 pronta, -1 indisponível
    private var seq = 0
    private var aFalarId: String? = null

    var temPtPT = false
        private set
    var vozes: List<Voice> = emptyList()
        private set
    /** Avisa quando começa/acaba de falar (para a mascote mexer a boca). */
    var aoFalar: ((Boolean) -> Unit)? = null

    private var tts = TextToSpeech(ctx.applicationContext, this)

    private val ouvinte = object : UtteranceProgressListener() {
        override fun onStart(id: String?) {
            handler.post {
                aFalarId = id
                aoFalar?.invoke(true)
            }
        }

        override fun onDone(id: String?) = terminou(id)

        @Deprecated("Deprecated in Java")
        override fun onError(id: String?) = terminou(id)

        override fun onError(id: String?, errorCode: Int) = terminou(id)

        override fun onStop(id: String?, interrupted: Boolean) = terminou(id)
    }

    private fun eptPT(l: Locale?) =
        l != null && (l.language == "pt" || l.language == "por") && (l.country == "PT" || l.country == "PRT")

    override fun onInit(status: Int) {
        handler.post { configurar(status) }
    }

    private fun configurar(status: Int) {
        if (status != TextToSpeech.SUCCESS) {
            estado = -1
            temPtPT = false
            pendente?.second?.let { handler.postDelayed(it, 700) }
            pendente = null
            aoVerificar(false)
            return
        }
        val r = try { tts.setLanguage(Locale("pt", "PT")) } catch (e: Exception) { TextToSpeech.LANG_NOT_SUPPORTED }
        vozes = try {
            tts.voices?.filter {
                eptPT(it.locale) && !it.features.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)
            }?.sortedWith(compareBy<Voice>({ it.isNetworkConnectionRequired }, { -it.quality }, { it.name }))
                ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
        val escolhida = vozes.firstOrNull { it.name == prefs.vozNome } ?: vozes.firstOrNull()
        if (escolhida != null) {
            try { tts.voice = escolhida } catch (e: Exception) { /* mantém a voz pt-PT do setLanguage */ }
        }
        // Alguns motores não listam vozes mas confirmam o país (PT) no setLanguage.
        temPtPT = escolhida != null ||
            (vozes.isEmpty() && (r == TextToSpeech.LANG_COUNTRY_AVAILABLE || r == TextToSpeech.LANG_COUNTRY_VAR_AVAILABLE))
        tts.setSpeechRate(prefs.velocidade)
        tts.setPitch(1.05f)
        tts.setOnUtteranceProgressListener(ouvinte)
        estado = 1
        aoVerificar(temPtPT)
        pendente?.let {
            pendente = null
            falar(it.first, false, it.second)
        }
    }

    private fun terminou(id: String?) {
        if (id == null) return
        handler.post {
            if (id == aFalarId) {
                aFalarId = null
                aoFalar?.invoke(false)
            }
            callbacks.remove(id)?.invoke()
        }
    }

    fun falar(texto: String, fila: Boolean = false, depois: (() -> Unit)? = null) {
        if (!prefs.voz || estado == -1 || (estado == 1 && !temPtPT)) {
            if (depois != null) handler.postDelayed(depois, 600L + texto.length * 25L)
            return
        }
        if (estado == 0) {
            pendente = texto to depois
            return
        }
        val id = "f${seq++}"
        if (depois != null) {
            callbacks[id] = depois
            // Rede de segurança caso o motor não avise que terminou.
            handler.postDelayed({ callbacks.remove(id)?.invoke() }, 3000L + (texto.length * 130L / prefs.velocidade).toLong())
        }
        tts.speak(texto, if (fila) TextToSpeech.QUEUE_ADD else TextToSpeech.QUEUE_FLUSH, null, id)
    }

    fun parar() {
        pendente = null
        if (estado == 1) tts.stop()
        if (aFalarId != null) {
            aFalarId = null
            aoFalar?.invoke(false)
        }
    }

    fun vozAtual(): String? = try { if (estado == 1) tts.voice?.name else null } catch (e: Exception) { null }

    fun usarVoz(v: Voice) {
        prefs.vozNome = v.name
        try {
            tts.voice = v
            temPtPT = true
        } catch (e: Exception) {
            // mantém a anterior
        }
    }

    fun definirVelocidade(f: Float) {
        prefs.velocidade = f
        if (estado == 1) tts.setSpeechRate(f)
    }

    /** Volta a procurar vozes (ex.: depois de os pais instalarem a voz pt-PT). */
    fun reverificar() {
        if (estado == 0 || (estado == 1 && temPtPT)) return
        try { tts.shutdown() } catch (e: Exception) { }
        estado = 0
        tts = TextToSpeech(ctx.applicationContext, this)
    }

    fun desligar() {
        handler.removeCallbacksAndMessages(null)
        callbacks.clear()
        aoFalar = null
        tts.shutdown()
    }
}

enum class Som { TOQUE, VIRAR, CERTO, TENTA, ESTRELA }

/** Sons suaves sintetizados (sem sons de erro estridentes). */
class Sons(ctx: Context, private val prefs: Prefs) {
    private val taxa = 22050
    private val pool = SoundPool.Builder()
        .setMaxStreams(4)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()
    private val ids = HashMap<Som, Int>()

    init {
        val dir = ctx.filesDir
        Thread {
            for (s in Som.values()) {
                val f = File(dir, "som_v2_${s.name.lowercase()}.wav")
                if (!f.exists()) gravar(f, sintetizar(s))
                val id = pool.load(f.path, 1)
                synchronized(ids) { ids[s] = id }
            }
        }.start()
    }

    fun tocar(s: Som) {
        if (!prefs.sons) return
        val id = synchronized(ids) { ids[s] } ?: return
        pool.play(id, 0.6f, 0.6f, 1, 0, 1f)
    }

    fun libertar() = pool.release()

    private fun nota(m: Int) = 440.0 * 2.0.pow((m - 69) / 12.0)

    /** Tom tipo "marimba": ataque suave e decaimento natural. */
    private fun sino(out: DoubleArray, ini: Double, dur: Double, f: Double, vol: Double, f1: Double = f) {
        val s0 = (ini * taxa).toInt()
        val n = (dur * taxa).toInt()
        var fase = 0.0
        for (i in 0 until n) {
            val k = s0 + i
            if (k >= out.size) break
            val t = i.toDouble() / n
            fase += 2 * PI * (f * (f1 / f).pow(t)) / taxa
            val env = minOf(1.0, i / (taxa * 0.008)) * exp(-4.5 * t)
            out[k] += (sin(fase) + 0.3 * sin(2 * fase) * exp(-8 * t) + 0.1 * sin(4 * fase) * exp(-12 * t)) * env * vol
        }
    }

    private fun buf(seg: Double) = DoubleArray((seg * taxa).toInt())

    private fun sintetizar(s: Som): DoubleArray = when (s) {
        Som.TOQUE -> buf(0.15).also { sino(it, 0.0, 0.15, nota(81), 0.5) }
        Som.VIRAR -> buf(0.22).also { sino(it, 0.0, 0.22, nota(72), 0.5, nota(79)) }
        Som.CERTO -> buf(1.0).also { listOf(72, 76, 79).forEachIndexed { k, m -> sino(it, k * 0.11, 0.7, nota(m), 0.4) } }
        Som.TENTA -> buf(0.45).also { sino(it, 0.0, 0.4, nota(67), 0.35) }
        Som.ESTRELA -> buf(1.6).also {
            listOf(72, 76, 79, 84).forEachIndexed { k, m -> sino(it, k * 0.14, 0.9, nota(m), 0.35) }
            sino(it, 0.62, 0.95, nota(88), 0.22)
        }
    }

    private fun gravar(f: File, dados: DoubleArray) {
        val pico = dados.maxOfOrNull { abs(it) }?.coerceAtLeast(1e-6) ?: 1.0
        val g = 0.6 / pico
        val b = ByteBuffer.allocate(44 + dados.size * 2).order(ByteOrder.LITTLE_ENDIAN)
        b.put("RIFF".toByteArray()); b.putInt(36 + dados.size * 2); b.put("WAVE".toByteArray())
        b.put("fmt ".toByteArray()); b.putInt(16); b.putShort(1); b.putShort(1)
        b.putInt(taxa); b.putInt(taxa * 2); b.putShort(2); b.putShort(16)
        b.put("data".toByteArray()); b.putInt(dados.size * 2)
        for (x in dados) b.putShort((x * g * 32767).toInt().coerceIn(-32768, 32767).toShort())
        val tmp = File(f.path + ".tmp")
        FileOutputStream(tmp).use { it.write(b.array()) }
        tmp.renameTo(f)
    }
}
