package com.gaya.lscnative.core.export

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class HttpUrlConnectionTransport(
    private val endpoint: String = VendorAccountProfile.ENDPOINT,
    private val connectTimeoutMillis: Int = 20_000,
    private val readTimeoutMillis: Int = 20_000,
) : CloudHttpTransport {

    override fun post(form: Map<String, String>): String {
        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = connectTimeoutMillis
            readTimeout = readTimeoutMillis
            useCaches = false
            setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
            setRequestProperty("User-Agent", VendorAccountProfile.USER_AGENT)
            setRequestProperty("Connection", "keep-alive")
            form["requestId"]?.let { requestId -> setRequestProperty("x-client-trace-id", requestId) }
        }
        try {
            connection.outputStream.use { stream ->
                stream.write(encodeForm(form).toByteArray())
            }
            return connection.inputStream.bufferedReader().use { reader -> reader.readText() }
        } catch (error: IOException) {
            val errorBody = connection.errorStream?.bufferedReader()?.use { reader -> reader.readText() }
            throw VendorAccountException(
                null,
                errorBody?.takeIf { it.isNotEmpty() } ?: (error.message ?: "cloud request failed"),
            )
        } finally {
            connection.disconnect()
        }
    }

    private fun encodeForm(form: Map<String, String>): String =
        form.entries.joinToString("&") { entry ->
            "${urlEncode(entry.key)}=${urlEncode(entry.value)}"
        }

    private fun urlEncode(value: String): String = URLEncoder.encode(value, "UTF-8")
}
