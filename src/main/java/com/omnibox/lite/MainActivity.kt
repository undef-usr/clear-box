package com.omnibox.lite

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.io.File
import java.util.Locale

class VirtualSandbox(context: Context) {
    val rootDir: File = File(context.filesDir, "sandbox_root")
    var isVirtualRootEnabled: Boolean = false

    init {
        val dirs = listOf("system", "data", "sdcard", "bin", "tmp")
        if (!rootDir.exists()) rootDir.mkdirs()
        dirs.forEach { File(rootDir, it).mkdirs() }
    }

    fun executeCommand(command: String): String {
        val cmd = command.trim().lowercase()
        return when {
            cmd == "su" || cmd == "включить рут" -> {
                isVirtualRootEnabled = true
                "Виртуальный Рут активирован внутри контейнера."
            }
            cmd == "exit" || cmd == "выключить рут" -> {
                isVirtualRootEnabled = false
                "Права сброшены до обычного пользователя."
            }
            cmd == "whoami" || cmd == "кто я" -> {
                if (isVirtualRootEnabled) "uid=0(root) @sandbox" else "uid=1000(user) @sandbox"
            }
            cmd == "ls" || cmd == "файлы" -> {
                val files = rootDir.listFiles()?.joinToString("\n") { "📁 ${it.name}" }
                "Корень песочницы:\n${files ?: "пусто"}"
            }
            else -> "Неизвестная команда: $command"
        }
    }
}

class MainActivity : Activity(), TextToSpeech.OnInitListener {

    private lateinit var sandbox: VirtualSandbox
    private lateinit var consoleOutput: TextView
    private lateinit var statusHeader: TextView
    private lateinit var micButton: Button

    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var isTtsReady = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sandbox = VirtualSandbox(this)

        val rootLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#121212"))
            setPadding(32, 48, 32, 32)
        }

        statusHeader = TextView(this).apply {
            text = "CLEARBOX OS | USER MODE"
            setTextColor(Color.parseColor("#00E676"))
            textSize = 16f
            setPadding(0, 0, 0, 24)
        }

        val scrollView = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
            )
        }

        consoleOutput = TextView(this).apply {
            text = "> Песочница готова.\n> Скажите: 'включить рут', 'кто я' или 'файлы'.\n\n"
            setTextColor(Color.parseColor("#E0E0E0"))
            textSize = 14f
        }
        scrollView.addView(consoleOutput)

        micButton = Button(this).apply {
            text = "🎙 ГОВОРИТЬ"
            setBackgroundColor(Color.parseColor("#2979FF"))
            setTextColor(Color.WHITE)
            textSize = 16f
            gravity = Gravity.CENTER
            setOnClickListener { startVoiceInput() }
        }

        rootLayout.addView(statusHeader)
        rootLayout.addView(scrollView)
        rootLayout.addView(micButton)
        setContentView(rootLayout)

        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 101)
        }
        tts = TextToSpeech(this, this)
        initSpeechRecognizer()
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale("ru", "RU")
            isTtsReady = true
        }
    }

    private fun initSpeechRecognizer() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) return
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    micButton.text = "🛑 СЛУШАЮ..."
                    micButton.setBackgroundColor(Color.parseColor("#D50000"))
                }
                override fun onResults(results: Bundle?) {
                    resetMicButton()
                    val spokenText = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull() ?: return
                    processCommand(spokenText)
                }
                override fun onError(error: Int) {
                    resetMicButton()
                    consoleOutput.append("Ошибка микрофона: $error\n")
                }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }
    }

    private fun startVoiceInput() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ru-RU")
        }
        speechRecognizer?.startListening(intent)
    }

    private fun resetMicButton() {
        micButton.text = "🎙 ГОВОРИТЬ"
        micButton.setBackgroundColor(Color.parseColor("#2979FF"))
    }

    private fun processCommand(command: String) {
        consoleOutput.append("Вы: $command\n")
        val response = sandbox.executeCommand(command)
        consoleOutput.append("Система: $response\n\n")

        statusHeader.text = if (sandbox.isVirtualRootEnabled) "CLEARBOX OS | ROOT MODE ⚡" else "CLEARBOX OS | USER MODE"
        statusHeader.setTextColor(if (sandbox.isVirtualRootEnabled) Color.parseColor("#FF5252") else Color.parseColor("#00E676"))

        if (isTtsReady) {
            tts?.speak(response, TextToSpeech.QUEUE_FLUSH, null, null)
        }
    }

    override fun onDestroy() {
        speechRecognizer?.destroy()
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
