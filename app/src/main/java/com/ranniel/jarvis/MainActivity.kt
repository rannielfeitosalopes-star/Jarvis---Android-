package com.ranniel.jarvis

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.hardware.camera2.CameraManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.AlarmClock
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.util.Locale

class MainActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private lateinit var speechRecognizer: SpeechRecognizer
    private lateinit var recognizerIntent: Intent
    private lateinit var tts: TextToSpeech
    private lateinit var statusText: TextView
    private lateinit var comandoText: TextView

    private val handler = Handler(Looper.getMainLooper())
    private var modoComandoAtivo = false
    private var tempoLimiteComando: Long = 0L
    private var falando = false

    private val variacoesJarvis = listOf("hey jarvis", "ei jarvis", "oi jarvis", "ok jarvis", "jarvis", "jarbas", "javes", "já vi", "chaves")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#0D1117"))
            setPadding(48, 48, 48, 48)
        }

        statusText = TextView(this).apply {
            text = "J.A.R.V.I.S. Online\nDiga 'Hey Jarvis'..."
            textSize = 24f
            setTextColor(Color.parseColor("#00E5FF"))
            gravity = Gravity.CENTER
        }

        comandoText = TextView(this).apply {
            text = "Aguardando comando..."
            textSize = 16f
            setTextColor(Color.parseColor("#8B949E"))
            gravity = Gravity.CENTER
            setPadding(0, 32, 0, 0)
        }

        layout.addView(statusText)
        layout.addView(comandoText)
        setContentView(layout)

        tts = TextToSpeech(this, this)
        configurarReconhecimentoDeVoz()
        verificarPermissoes()
    }

    private fun verificarPermissoes() {
        val permissoes = arrayOf(
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.CAMERA
        )
        val faltando = permissoes.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (faltando.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, faltando.toTypedArray(), 100)
        } else {
            iniciarEscuta()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 100 && grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            iniciarEscuta()
        }
    }

    private fun configurarReconhecimentoDeVoz() {
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)
        recognizerIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
        }

        speechRecognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                statusText.text = if (modoComandoAtivo) "Ouvindo comando..." else "J.A.R.V.I.S. em escuta..."
            }

            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}

            override fun onError(error: Int) {
                if (!falando) reiniciarEscutaComAtraso(600)
            }

            override fun onResults(results: Bundle?) {
                val textos = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val frase = textos?.firstOrNull()?.lowercase(Locale("pt", "BR")) ?: ""
                if (frase.isNotEmpty()) {
                    comandoText.text = "Você disse: \"$frase\""
                    processarFala(frase)
                }
                if (!falando) reiniciarEscutaComAtraso(800)
            }

            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
    }

    private fun iniciarEscuta() {
        if (falando) return
        try {
            speechRecognizer.startListening(recognizerIntent)
        } catch (e: Exception) {
            reiniciarEscutaComAtraso(1000)
        }
    }

    private fun reiniciarEscutaComAtraso(delayMs: Long) {
        handler.removeCallbacksAndMessages(null)
        handler.postDelayed({
            if (System.currentTimeMillis() > tempoLimiteComando) {
                modoComandoAtivo = false
            }
            iniciarEscuta()
        }, delayMs)
    }

    private fun processarFala(frase: String) {
        val contemPalavraChave = variacoesJarvis.any { frase.contains(it) }

        if (contemPalavraChave) {
            var comandoLimpo = frase
            for (variacao in variacoesJarvis) {
                comandoLimpo = comandoLimpo.replace(variacao, "")
            }
            comandoLimpo = comandoLimpo.trim()

            modoComandoAtivo = true
            tempoLimiteComando = System.currentTimeMillis() + 15_000L

            if (comandoLimpo.isEmpty()) {
                falar("Pois não, senhor?")
            } else {
                executarComando(comandoLimpo)
            }
            return
        }

        // Executa direto se já estiver em modo comando OU se for um comando claro
        if ((modoComandoAtivo && System.currentTimeMillis() <= tempoLimiteComando) || ehComandoDireto(frase)) {
            tempoLimiteComando = System.currentTimeMillis() + 15_000L
            executarComando(frase)
        }
    }

    private fun ehComandoDireto(frase: String): Boolean {
        return frase.contains("abrir ") ||
            frase.contains("abre ") ||
            frase.contains("abriu ") ||
            frase.contains("lanterna") ||
            frase.contains("alarme") ||
            frase.contains("rolar") ||
            frase.contains("clicar em ") ||
            frase.contains("tocar em ")
    }

    private fun executarComando(comando: String) {
        val acessibilidade = JarvisAccessibilityService.instance

        when {
            // --- CONTROLE DE TELA ---
            comando.contains("rolar para baixo") || comando.contains("descer") || comando.contains("rola para baixo") -> {
                acessibilidade?.rolarParaBaixo()
            }
            comando.contains("rolar para cima") || comando.contains("subir") || comando.contains("rola para cima") -> {
                acessibilidade?.rolarParaCima()
            }
            comando.contains("voltar") -> {
                acessibilidade?.voltar()
            }
            comando.contains("tela inicial") || comando.contains("ir para o início") -> {
                acessibilidade?.irParaInicio()
            }
            comando.contains("notificações") -> {
                acessibilidade?.abrirNotificacoes()
            }
            comando.contains("clicar em ") || comando.contains("tocar em ") -> {
                val alvo = comando.substringAfter("clicar em ").substringAfter("tocar em ").trim()
                val clicou = acessibilidade?.clicarPorTexto(alvo) ?: false
                if (!clicou) falar("Não encontrei $alvo na tela.")
            }

            // --- LANTERNA ---
            comando.contains("ligar lanterna") || comando.contains("acender lanterna") || comando.contains("liga a lanterna") -> {
                controlarLanterna(true)
            }
            comando.contains("desligar lanterna") || comando.contains("apagar lanterna") || comando.contains("desliga a lanterna") -> {
                controlarLanterna(false)
            }

            // --- ALARME ---
            comando.contains("alarme") || comando.contains("despertador") -> {
                criarAlarmePorVoz(comando)
            }

            // --- ABRIR QUALQUER APLICATIVO ---
            comando.contains("abrir ") || comando.contains("abre ") || comando.contains("abriu ") -> {
                val nomeApp = comando
                    .substringAfter("abrir ")
                    .substringAfter("abre ")
                    .substringAfter("abriu ")
                    .removePrefix("o ")
                    .removePrefix("a ")
                    .trim()
                abrirAplicativoPorNome(nomeApp)
            }

            else -> {
                falar("Comando não reconhecido.")
            }
        }
    }

    private fun controlarLanterna(ligar: Boolean) {
        try {
            val cameraManager = getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val cameraId = cameraManager.cameraIdList[0]
            cameraManager.setTorchMode(cameraId, ligar)
            falar(if (ligar) "Lanterna ligada." else "Lanterna desligada.")
        } catch (e: Exception) {
            falar("Não consegui controlar a lanterna.")
        }
    }

    private fun criarAlarmePorVoz(comando: String) {
        val numeros = Regex("\\d+").findAll(comando).map { it.value.toInt() }.toList()
        if (numeros.isEmpty()) {
            falar("Informe o horário do alarme, por exemplo: alarme para 7 e 30.")
            return
        }
        val hora = numeros[0].coerceIn(0, 23)
        val minuto = if (numeros.size > 1) numeros[1].coerceIn(0, 59) else 0

        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hora)
            putExtra(AlarmClock.EXTRA_MINUTES, minuto)
            putExtra(AlarmClock.EXTRA_MESSAGE, "Alarme Jarvis")
            putExtra(AlarmClock.EXTRA_SKIP_UI, true)
        }
        try {
            startActivity(intent)
            falar("Alarme definido para $hora horas e $minuto minutos.")
        } catch (e: Exception) {
            falar("Não consegui definir o alarme.")
        }
    }

    private fun abrirAplicativoPorNome(nomeDesejado: String) {
        val pm = packageManager
        val apps = pm.getInstalledApplications(PackageManager.GET_META_DATA)

        for (app in apps) {
            val nomeApp = pm.getApplicationLabel(app).toString().lowercase(Locale("pt", "BR"))
            if (nomeApp.contains(nomeDesejado)) {
                val launchIntent = pm.getLaunchIntentForPackage(app.packageName)
                if (launchIntent != null) {
                    launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    startActivity(launchIntent)
                    falar("Abrindo $nomeApp.")
                    return
                }
            }
        }
        falar("Não encontrei o aplicativo $nomeDesejado.")
    }

    private fun falar(texto: String) {
        falando = true
        speechRecognizer.cancel()
        val params = Bundle()
        tts.speak(texto, TextToSpeech.QUEUE_FLUSH, params, "JARVIS_FALA")
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts.language = Locale("pt", "BR")
            tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}
                override fun onDone(utteranceId: String?) {
                    falando = false
                    runOnUiThread { reiniciarEscutaComAtraso(400) }
                }
                override fun onError(utteranceId: String?) {
                    falando = false
                    runOnUiThread { reiniciarEscutaComAtraso(400) }
                }
            })
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacksAndMessages(null)
        speechRecognizer.destroy()
        tts.shutdown()
    }
}
