package com.ranniel.jarvis

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private lateinit var speechRecognizer: SpeechRecognizer
    private lateinit var tts: TextToSpeech
    private lateinit var statusText: TextView
    private var lanternaLigada = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            gravity = android.view.Gravity.CENTER
            setBackgroundColor(android.graphics.Color.parseColor("#0B0F19"))
            setPadding(48, 48, 48, 48)
        }

        statusText = TextView(this).apply {
            text = "J.A.R.V.I.S. online.\nToque no botão e diga um comando."
            textSize = 18f
            setTextColor(android.graphics.Color.parseColor("#00E5FF"))
            gravity = android.view.Gravity.CENTER
            setPadding(0, 0, 0, 64)
        }

        val btnOuvir = Button(this).apply {
            text = "Falar com Jarvis"
            setBackgroundColor(android.graphics.Color.parseColor("#00E5FF"))
            setTextColor(android.graphics.Color.BLACK)
            setPadding(48, 24, 48, 24)
            setOnClickListener { iniciarEscuta() }
        }

        layout.addView(statusText)
        layout.addView(btnOuvir)
        setContentView(layout)

        tts = TextToSpeech(this, this)
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)
        configurarReconhecimento()
        pedirPermissoes()
    }

    private fun pedirPermissoes() {
        val permissoes = arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA)
        val pendentes = permissoes.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (pendentes.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, pendentes.toTypedArray(), 100)
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts.language = Locale("pt", "BR")
            falar("Sistemas inicializados. Como posso ajudar, senhor?")
        }
    }

    private fun falar(texto: String) {
        runOnUiThread {
            statusText.text = texto
            tts.speak(texto, TextToSpeech.QUEUE_FLUSH, null, null)
        }
    }

    private fun iniciarEscuta() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR")
        }
        statusText.text = "Ouvindo..."
        speechRecognizer.startListening(intent)
    }

    private fun configurarReconhecimento() {
        speechRecognizer.setRecognitionListener(object : RecognitionListener {
            override fun onResults(results: Bundle?) {
                val falas = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val comando = falas?.firstOrNull()?.lowercase(Locale("pt", "BR")) ?: ""
                if (comando.isNotEmpty()) {
                    executarComando(comando)
                }
            }
            override fun onError(error: Int) { statusText.text = "Não consegui ouvir. Tente novamente." }
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
    }

    private fun executarComando(comando: String) {
        when {
            comando.contains("horas") || comando.contains("que hora") -> {
                val hora = SimpleDateFormat("HH:mm", Locale("pt", "BR")).format(Date())
                falar("Agora são $hora.")
            }
            comando.contains("data") || comando.contains("que dia") -> {
                val data = SimpleDateFormat("dd 'de' MMMM", Locale("pt", "BR")).format(Date())
                falar("Hoje é $data.")
            }
            comando.contains("whatsapp") -> abrirApp("com.whatsapp", "WhatsApp")
            comando.contains("instagram") -> abrirApp("com.instagram.android", "Instagram")
            comando.contains("youtube") -> abrirApp("com.google.android.youtube", "YouTube")
            comando.contains("ligar lanterna") || comando.contains("acender lanterna") -> alternarLanterna(true)
            comando.contains("desligar lanterna") || comando.contains("apagar lanterna") -> alternarLanterna(false)
            else -> perguntarAoGemini(comando)
        }
    }

    private fun perguntarAoGemini(pergunta: String) {
        statusText.text = "Processando..."
        Thread {
            try {
                val apiKey = BuildConfig.GEMINI_API_KEY.trim()
                if (apiKey.isEmpty()) {
                    falar("A chave da API está vazia no aplicativo.")
                    return@Thread
                }

                val url = URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent?key=$apiKey")
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.setRequestProperty("Content-Type", "application/json")
                conn.doOutput = true

                val instrucao = "Você é o JARVIS, um assistente pessoal inteligente, educado e objetivo. Responda em português do Brasil de forma curta e natural para ser lida em voz alta (sem asteriscos nem formatação): $pergunta"

                val body = JSONObject().apply {
                    put("contents", JSONArray().put(
                        JSONObject().put("parts", JSONArray().put(
                            JSONObject().put("text", instrucao)
                        ))
                    ))
                }

                OutputStreamWriter(conn.outputStream).use { it.write(body.toString()) }

                val code = conn.responseCode
                if (code !in 200..299) {
                    val erro = conn.errorStream?.bufferedReader()?.use { it.readText() } ?: "Sem detalhes"
                    runOnUiThread { statusText.text = "Erro HTTP $code:\n$erro" }
                    return@Thread
                }

                val respostaJson = conn.inputStream.bufferedReader().use { it.readText() }
                val textoResposta = JSONObject(respostaJson)
                    .getJSONArray("candidates")
                    .getJSONObject(0)
                    .getJSONObject("content")
                    .getJSONArray("parts")
                    .getJSONObject(0)
                    .getString("text")
                    .replace("*", "")
                    .trim()

                falar(textoResposta)
            } catch (e: Exception) {
                runOnUiThread { statusText.text = "Erro: ${e.message}" }
            }
        }.start()
    }

    private fun abrirApp(pacote: String, nome: String) {
        val intent = packageManager.getLaunchIntentForPackage(pacote)
        if (intent != null) {
            falar("Abrindo $nome.")
            startActivity(intent)
        } else {
            falar("Não encontrei o $nome instalado no aparelho.")
        }
    }

    private fun alternarLanterna(ligar: Boolean) {
        val cameraManager = getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val cameraId = cameraManager.cameraIdList[0]
        cameraManager.setTorchMode(cameraId, ligar)
        lanternaLigada = ligar
        falar(if (ligar) "Lanterna ativada." else "Lanterna desativada.")
    }

    override fun onDestroy() {
        speechRecognizer.destroy()
        tts.shutdown()
        super.onDestroy()
    }
}
