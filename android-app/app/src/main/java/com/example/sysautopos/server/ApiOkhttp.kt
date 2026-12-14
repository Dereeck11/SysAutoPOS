package com.example.sysautopos.server

import android.os.Build
import android.util.Log
import com.example.sysautopos.models.ApiResponse
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.logging.HttpLoggingInterceptor
import java.io.IOException
import java.lang.reflect.Type
import java.util.concurrent.TimeUnit

class ApiOkhttp(
    customBaseUrl: String? = null
) {
    interface ApiCallback {
        fun onSuccess(responseBody: String, statusCode: Int)
        fun onError(errorMessage: String, statusCode: Int)
    }

    private val defaultHeaders = mutableMapOf<String, String>()
    private val client: OkHttpClient
    val gson: Gson = GsonBuilder().setLenient().create()

    var baseUrl: String = customBaseUrl ?: detectBaseUrl()
        private set

    init {
        Log.i(TAG, "Iniciando API. URL base: $baseUrl")
        Log.i(
            TAG,
            "Dispositivo: emulator=${isEmulator()}, model=${Build.MODEL}, manufacturer=${Build.MANUFACTURER}"
        )

        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }

        client = OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .addInterceptor(logging)
            .build()

        setDefaultHeader("Accept", "application/json")
    }

    private fun detectBaseUrl(): String {
        return if (isEmulator()) {
            "http://10.0.2.2/sysautopos_api/"
        } else {
            "http://$DEFAULT_LAN_HOST/sysautopos_api/"
        }
    }

    private fun fallbackBaseUrls(): List<String> = if (isEmulator()) {
        listOf(
            "http://10.0.2.2/sysautopos_api/",
            "http://$DEFAULT_LAN_HOST/sysautopos_api/",
            "http://127.0.0.1:8080/sysautopos_api/"
        )
    } else {
        listOf(
            "http://$DEFAULT_LAN_HOST/sysautopos_api/",
            "http://127.0.0.1:8080/sysautopos_api/",
            "http://10.0.2.2/sysautopos_api/"
        )
    }

    fun isEmulator(): Boolean {
        return (Build.BRAND.startsWith("generic") && Build.DEVICE.startsWith("generic"))
            || Build.FINGERPRINT.startsWith("generic")
            || Build.FINGERPRINT.startsWith("unknown")
            || Build.HARDWARE.contains("goldfish")
            || Build.HARDWARE.contains("ranchu")
            || Build.MODEL.contains("google_sdk")
            || Build.MODEL.contains("Emulator")
            || Build.MODEL.contains("Android SDK built for x86")
            || Build.MANUFACTURER.contains("Genymotion")
            || Build.PRODUCT.contains("sdk_google")
            || Build.PRODUCT.contains("google_sdk")
            || Build.PRODUCT.contains("sdk")
            || Build.PRODUCT.contains("sdk_x86")
            || Build.PRODUCT.contains("vbox86p")
            || Build.PRODUCT.contains("emulator")
            || Build.PRODUCT.contains("simulator")
    }

    fun setDefaultHeader(key: String?, value: String?) {
        if (!key.isNullOrEmpty() && !value.isNullOrEmpty()) {
            defaultHeaders[key] = value
        }
    }

    fun removeDefaultHeader(key: String?) {
        if (!key.isNullOrEmpty()) {
            defaultHeaders.remove(key)
        }
    }

    fun clearDefaultHeaders() {
        defaultHeaders.clear()
    }

    fun resolveUrl(endpointOrFullUrl: String): String {
        val trimmed = endpointOrFullUrl.trim()
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            return trimmed
        }
        val cleanBase = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
        val cleanEndpoint = trimmed.removePrefix("/")
        return cleanBase + cleanEndpoint
    }

    private fun buildRequest(
        url: String,
        method: String,
        jsonBody: String?,
        headers: Map<String, String>?
    ): Request {
        val builder = Request.Builder().url(url)

        defaultHeaders.forEach { (k, v) -> builder.addHeader(k, v) }
        headers?.forEach { (k, v) -> builder.header(k, v) }

        when (method.uppercase()) {
            "POST" -> {
                val body = (jsonBody ?: "{}").toRequestBody(JSON_MEDIA_TYPE)
                builder.post(body)
            }
            "PUT" -> {
                val body = (jsonBody ?: "{}").toRequestBody(JSON_MEDIA_TYPE)
                builder.put(body)
            }
            "DELETE" -> {
                if (jsonBody != null) {
                    builder.delete(jsonBody.toRequestBody(JSON_MEDIA_TYPE))
                } else {
                    builder.delete()
                }
            }
            else -> builder.get()
        }
        return builder.build()
    }

    fun get(
        endpointOrFullUrl: String,
        headers: Map<String, String>? = null,
        callback: ApiCallback
    ) {
        val url = resolveUrl(endpointOrFullUrl)
        Log.i(TAG, "Enviando GET: $url")
        val request = buildRequest(url, "GET", null, headers)
        client.newCall(request).enqueue(wrap(callback))
    }

    fun post(
        endpointOrFullUrl: String,
        jsonBody: String,
        headers: Map<String, String>? = null,
        callback: ApiCallback
    ) {
        val url = resolveUrl(endpointOrFullUrl)
        Log.i(TAG, "Enviando POST: $url")
        val request = buildRequest(url, "POST", jsonBody, headers)
        client.newCall(request).enqueue(wrap(callback))
    }

    private fun wrap(callback: ApiCallback): Callback {
        return object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                Log.e(TAG, "Error de red: ${e.message}", e)
                callback.onError(e.message ?: "Error de conexión", 0)
            }

            override fun onResponse(call: Call, response: Response) {
                val bodyStr = response.body?.string().orEmpty()
                if (response.isSuccessful) {
                    callback.onSuccess(bodyStr, response.code)
                } else {
                    callback.onError(bodyStr.ifBlank { "Error HTTP ${response.code}" }, response.code)
                }
            }
        }
    }

    suspend fun <T> getTyped(
        endpointOrFullUrl: String,
        dataType: Type,
        headers: Map<String, String>? = null
    ): ApiResponse<T> = withContext(Dispatchers.IO) {
        executeWithFallback(endpointOrFullUrl, "GET", null, dataType, headers)
    }

    suspend fun <T> postTyped(
        endpointOrFullUrl: String,
        bodyObject: Any,
        dataType: Type,
        headers: Map<String, String>? = null
    ): ApiResponse<T> = withContext(Dispatchers.IO) {
        val jsonBody = gson.toJson(bodyObject)
        executeWithFallback(endpointOrFullUrl, "POST", jsonBody, dataType, headers)
    }

    private fun <T> executeWithFallback(
        endpointOrFullUrl: String,
        method: String,
        jsonBody: String?,
        dataType: Type,
        headers: Map<String, String>?
    ): ApiResponse<T> {
        if (endpointOrFullUrl.startsWith("http://") || endpointOrFullUrl.startsWith("https://")) {
            val request = buildRequest(endpointOrFullUrl, method, jsonBody, headers)
            return executeTyped(request, dataType)
        }

        val candidates = linkedSetOf(baseUrl).apply { addAll(fallbackBaseUrls()) }
        var lastError: IOException? = null

        for (candidate in candidates) {
            val cleanBase = if (candidate.endsWith("/")) candidate else "$candidate/"
            val fullUrl = cleanBase + endpointOrFullUrl.trim().removePrefix("/")
            Log.i(TAG, "Enviando $method (sync): $fullUrl")
            try {
                val request = buildRequest(fullUrl, method, jsonBody, headers)
                val result = executeTyped<T>(request, dataType)
                baseUrl = cleanBase
                return result
            } catch (e: IOException) {
                Log.w(TAG, "Falló $cleanBase (${e.message}), probando siguiente ruta...")
                lastError = e
            }
        }
        throw lastError ?: IOException("No se pudo conectar con el servidor API")
    }

    private fun <T> executeTyped(request: Request, dataType: Type): ApiResponse<T> {
        client.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (raw.isBlank()) {
                return ApiResponse(
                    success = false,
                    message = "Respuesta vacía del servidor (HTTP ${response.code})",
                    data = null
                )
            }
            val responseType = TypeToken.getParameterized(ApiResponse::class.java, dataType).type
            return gson.fromJson(raw, responseType)
        }
    }

    companion object {
        private const val TAG = "ApiOkhttp"
        private const val DEFAULT_LAN_HOST = "192.168.1.100" // Reemplaza por la IP LAN de tu servidor XAMPP
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        @Volatile
        private var instance: ApiOkhttp? = null

        fun getInstance(): ApiOkhttp {
            return instance ?: synchronized(this) {
                instance ?: ApiOkhttp().also { instance = it }
            }
        }
    }
}
