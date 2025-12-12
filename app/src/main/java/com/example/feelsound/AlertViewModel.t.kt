package com.example.feelsound

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import android.util.Log

data class AlertData(
    val titulo: String = "",
    val imagem: Int = 0,
    val tempo: String = ""
)

fun getCurrentTime(): String {
    val current = LocalDateTime.now()
    val formatter = DateTimeFormatter.ofPattern("HH:mm:ss")
    return current.format(formatter)
}

class AlertViewModel : ViewModel() {

    private val _alert = MutableStateFlow(AlertData())
    val alert = _alert.asStateFlow()

    private val client = OkHttpClient()

    init {
        startListeningApi()
    }

    private fun startListeningApi() {
        viewModelScope.launch {
            while (true) {

                Log.d("API_DEBUG", "⏳ Chamando API...")

                val apiResult = callServer()

                // Só atualiza se realmente for um alerta válido
                if (apiResult.titulo.isNotEmpty()) {
                    _alert.value = apiResult
                }

                delay(2000) // 🔥 consulta a cada 2 segundos
            }
        }
    }

    private fun callServer(): AlertData {
        return try {
            val request = Request.Builder()
                .url("http://10.0.2.2:8000/audio-result") // IP do servidor
                .build()

            val response = client.newCall(request).execute()
            val body = response.body?.string()

            Log.d("API_DEBUG", "📥 Resposta da API: $body")

            if (body == null) {
                Log.d("API_DEBUG", "⚠️ body veio null!")
                return AlertData()
            }

            val json = JSONObject(body)
            val detectedClass = json.getString("class")

            Log.d("API_DEBUG", "📌 Detected Class: $detectedClass")

            // 👶 Detectou choro
            if (detectedClass.contains("Crying", ignoreCase = true)) {
                Log.d("API_DEBUG", "👶 ALERTA: CHORO DETECTADO!")
                return AlertData(
                    titulo = "Choro de bebê detectado",
                    imagem = R.drawable.babycrying,
                    tempo = getCurrentTime()
                )
            }

            // 🔔 Detectou campainha
            if (detectedClass.contains("Doorbell", ignoreCase = true)) {
                Log.d("API_DEBUG", "🔔 ALERTA: CAMPAINHA DETECTADA!")
                return AlertData(
                    titulo = "Campainha detectada",
                    imagem = R.drawable.campainha,
                    tempo = getCurrentTime()
                )
            }

            Log.d("API_DEBUG", "⛔ Sem alerta relevante.")
            return AlertData()

        } catch (e: Exception) {
            Log.e("API_DEBUG", "❌ Erro ao chamar API: ${e.message}")
            return AlertData()
        }
    }
}
