package pt.mlguilherme.brincar

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView

class MainActivity : Activity() {
    lateinit var prefs: Prefs
        private set
    lateinit var voz: Voz
        private set
    lateinit var sons: Sons
        private set
    private lateinit var raiz: FrameLayout
    private var jogo: Jogo? = null
    private var menu: MenuView? = null
    private var noMenu = true
    private var avisoMostrado = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Estilo.iniciar(this)
        prefs = Prefs(this)
        sons = Sons(this, prefs)
        voz = Voz(this, prefs) { ptPT -> if (!ptPT) avisoVoz() }
        raiz = FrameLayout(this)
        setContentView(raiz)
        mostrarMenu()
        if (savedInstanceState == null) mostrarInicio()
    }

    private fun mostrarInicio() {
        val inicio = ScrollView(this).apply {
            isFillViewport = true
            background = GradientDrawable().apply {
                gradientType = GradientDrawable.RADIAL_GRADIENT
                colors = intArrayOf(Color.WHITE, 0xFFFBF3EB.toInt(), 0xFFEFD9CA.toInt())
                setGradientCenter(0.5f, 0.3f)
                gradientRadius = maxOf(resources.displayMetrics.widthPixels, resources.displayMetrics.heightPixels) * 0.9f
            }
            isClickable = true
        }
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            val p = dp(20)
            setPadding(p, p, p, p)
        }
        inicio.addView(col)
        val m = dpE(7)
        fun centro() = LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            setMargins(0, m, 0, m)
        }
        col.addView(logo(this, 150), centro())
        col.addView(Mascote(this), LinearLayout.LayoutParams(dpE(150), dpE(150)).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            setMargins(0, m, 0, m)
        })
        col.addView(texto(this, "Brincar e Aprender", 27f, true, Cores.TITULO).apply { gravity = Gravity.CENTER }, centro())
        col.addView(texto(this, "Jogos calmos para aprender, comunicar e brincar.", 16f, false, Cores.TEXTO_SUAVE).apply {
            gravity = Gravity.CENTER
        }, centro())
        col.addView(botao(this, "▶  Vamos brincar!", Cores.TERRA, 24f) {
            raiz.removeView(inicio)
            menu?.saudar()
        }, centro())
        raiz.addView(inicio)
    }

    fun mostrarMenu() {
        fecharAtual()
        menu = MenuView(this).also { raiz.addView(it) }
        noMenu = true
    }

    fun abrir(j: Jogo) {
        fecharAtual()
        jogo = j
        raiz.addView(j)
        noMenu = false
        j.comecar()
    }

    fun mostrarEcra(v: android.view.View) {
        fecharAtual()
        raiz.addView(v)
        noMenu = false
    }

    private fun fecharAtual() {
        jogo?.sair()
        jogo = null
        menu = null
        voz.parar()
        voz.aoFalar = null
        raiz.removeAllViews()
    }

    fun abrirDefinicoesVoz() {
        for (acao in listOf("com.android.settings.TTS_SETTINGS", TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA)) {
            try {
                startActivity(Intent(acao))
                return
            } catch (e: Exception) {
                // tenta a próxima alternativa
            }
        }
    }

    private fun avisoVoz() {
        if (avisoMostrado || isFinishing || !prefs.voz) return
        avisoMostrado = true
        AlertDialog.Builder(this)
            .setTitle("Falta a voz em português de Portugal")
            .setMessage(
                "Esta aplicação fala sempre em português de Portugal, mas este dispositivo ainda não tem essa voz.\n\n" +
                    "Como instalar:\n" +
                    "1. Toque em «Abrir definições».\n" +
                    "2. Escolha o motor «Serviços de voz da Google» e toque na roda dentada ⚙️.\n" +
                    "3. «Instalar dados de voz» › «Português (Portugal)» › transferir.\n\n" +
                    "Até lá, as instruções aparecem escritas no ecrã."
            )
            .setPositiveButton("Abrir definições") { _, _ -> abrirDefinicoesVoz() }
            .setNegativeButton("Agora não", null)
            .show()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (!noMenu) mostrarMenu() else super.onBackPressed()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) ecraInteiro()
    }

    /** Esconde as barras do sistema para evitar toques acidentais. */
    @Suppress("DEPRECATION")
    private fun ecraInteiro() {
        if (Build.VERSION.SDK_INT >= 30) {
            window.insetsController?.let {
                it.hide(WindowInsets.Type.systemBars())
                it.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        } else {
            window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN)
        }
    }

    override fun onResume() {
        super.onResume()
        voz.reverificar()
    }

    override fun onPause() {
        voz.parar()
        super.onPause()
    }

    override fun onDestroy() {
        jogo?.sair()
        voz.desligar()
        sons.libertar()
        super.onDestroy()
    }
}
