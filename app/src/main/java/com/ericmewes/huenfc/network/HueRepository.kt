package com.ericmewes.huenfc.network

import android.util.Log
import com.ericmewes.huenfc.data.HueDevice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.security.SecureRandom
import java.security.cert.X509Certificate
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

class HueRepository {
    private val client: OkHttpClient = getUnsafeOkHttpClient()

    suspend fun fetchDevices(ip: String, apiKey: String): List<HueDevice> = withContext(Dispatchers.IO) {
        if (ip.isBlank() || apiKey.isBlank()) return@withContext emptyList()

        val url = "https://$ip/api/$apiKey/lights"
        try {
            val request = Request.Builder().url(url).get().build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext emptyList()
                val bodyString = response.body?.string() ?: return@withContext emptyList()
                val json = JSONObject(bodyString)
                val devices = mutableListOf<HueDevice>()
                val keys = json.keys()
                while (keys.hasNext()) {
                    val id = keys.next()
                    val deviceJson = json.getJSONObject(id)
                    val name = deviceJson.getString("name")
                    devices.add(HueDevice(id, name))
                }
                devices.sortedBy { it.id.toIntOrNull() ?: 0 }
            }
        } catch (e: Exception) {
            Log.e("HueRepository", "Fetch devices failed", e)
            emptyList()
        }
    }

    suspend fun toggleDevice(ip: String, apiKey: String, deviceId: String): String? = withContext(Dispatchers.IO) {
        if (ip.isBlank() || apiKey.isBlank()) return@withContext null

        val getUrl = "https://$ip/api/$apiKey/lights/$deviceId"
        val putUrl = "https://$ip/api/$apiKey/lights/$deviceId/state"

        try {
            val getRequest = Request.Builder().url(getUrl).get().build()
            client.newCall(getRequest).execute().use { response ->
                if (!response.isSuccessful) return@withContext null
                val bodyString = response.body?.string() ?: return@withContext null
                val json = JSONObject(bodyString)
                val deviceName = json.getString("name")
                val currentState = json.getJSONObject("state").getBoolean("on")
                
                val newState = !currentState
                val putBody = "{\"on\":$newState}".toRequestBody("application/json".toMediaType())
                val putRequest = Request.Builder().url(putUrl).put(putBody).build()
                
                client.newCall(putRequest).execute().use { putResponse ->
                    if (putResponse.isSuccessful) {
                        return@withContext "$deviceName turned ${if (newState) "on" else "off"}"
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("HueRepository", "Toggle failed", e)
        }
        null
    }

    suspend fun shutDownAll(ip: String, apiKey: String): String? = withContext(Dispatchers.IO) {
        if (ip.isBlank() || apiKey.isBlank()) return@withContext null

        val putUrl = "https://$ip/api/$apiKey/groups/0/action"
        try {
            val putBody = "{\"on\":false}".toRequestBody("application/json".toMediaType())
            val putRequest = Request.Builder().url(putUrl).put(putBody).build()
            
            client.newCall(putRequest).execute().use { response ->
                if (response.isSuccessful) {
                    return@withContext "All devices shut down"
                }
            }
        } catch (e: Exception) {
            Log.e("HueRepository", "Shut down all failed", e)
        }
        null
    }

    private fun getUnsafeOkHttpClient(): OkHttpClient {
        val trustAllCerts = arrayOf<TrustManager>(object : X509TrustManager {
            override fun checkClientTrusted(p0: Array<out X509Certificate>?, p1: String?) {}
            override fun checkServerTrusted(p0: Array<out X509Certificate>?, p1: String?) {}
            override fun getAcceptedIssuers(): Array<X509Certificate> = arrayOf()
        })
        val sslContext = SSLContext.getInstance("SSL").apply {
            init(null, trustAllCerts, SecureRandom())
        }
        return OkHttpClient.Builder()
            .sslSocketFactory(sslContext.socketFactory, trustAllCerts[0] as X509TrustManager)
            .hostnameVerifier { _, _ -> true }
            .build()
    }
}
