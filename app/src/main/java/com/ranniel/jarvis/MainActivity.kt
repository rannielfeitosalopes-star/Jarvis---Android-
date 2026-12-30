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

        // Interface minimalista criada direto no código para facilitar a compilação
        val layout = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            gravity = android.view.Gravity.CENTER
            setBackgroundColor(android.graphics.Color.parseColor("#0B0F19"))
            setPadding(48, 48, 48, 48)
        }

        statusText = TextView(this).apply {
            text = "J.A.R.V.I.S. online.\nToque no botão e diga um comando."
            textSize = 20f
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
        statusText.text = texto
        tts.speak(texto, TextToSpeech.QUEUE_FLUSH, null, null)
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
                executarComando(comando)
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
            comando.contains("whatsapp") -> {
                abrirApp("com.whatsapp", "WhatsApp")
            }
            comando.contains("instagram") -> {
                abrirApp("com.instagram.android", "Instagram")
            }
            comando.contains("youtube") -> {
                abrirApp("com.google.android.youtube", "YouTube")
            }
            comando.contains("ligar lanterna") || comando.contains("acender lanterna") -> {
                alternarLanterna(true)
            }
            comando.contains("desligar lanterna") || comando.contains("apagar lanterna") -> {
                alternarLanterna(false)
            }
            else -> {
                falar("Você disse: $comando. Ainda não tenho essa rotina programada.")
            }
        }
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
