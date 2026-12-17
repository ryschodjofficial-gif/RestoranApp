package com.example.restoranapp.network

import com.example.restoranapp.model.ApiErrorResponse
import com.google.gson.Gson
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

object ApiErrorMapper {

    private val gson = Gson()

    fun <T> extractErrorMessage(
        response: Response<T>,
        fallbackMessage: String = "Terjadi kesalahan pada server (kode ${response.code()})"
    ): String {
        val rawErrorBody = response.errorBody()?.string()
        if (!rawErrorBody.isNullOrBlank()) {
            val parsed = parseErrorJson(rawErrorBody)
            val serverMessage = parsed?.pesan ?: parsed?.message ?: parsed?.error
            if (!serverMessage.isNullOrBlank()) {
                return serverMessage
            }
        }
        return fallbackMessage
    }

    fun mapThrowable(
        throwable: Throwable,
        fallbackMessage: String = "Gagal terhubung ke server"
    ): String {
        return when (throwable) {
            is HttpException -> {
                val rawBody = throwable.response()?.errorBody()?.string()
                val parsed = rawBody?.let { parseErrorJson(it) }
                parsed?.pesan
                    ?: parsed?.message
                    ?: parsed?.error
                    ?: "Permintaan gagal (kode ${throwable.code()})"
            }
            is SocketTimeoutException -> "Koneksi ke server melebihi batas waktu (timeout)"
            is UnknownHostException -> "Alamat server tidak ditemukan. Periksa koneksi internet Anda"
            is IOException -> "Gangguan jaringan. Periksa koneksi internet Anda"
            else -> throwable.localizedMessage?.takeIf { it.isNotBlank() } ?: fallbackMessage
        }
    }

    private fun parseErrorJson(rawJson: String): ApiErrorResponse? {
        return try {
            gson.fromJson(rawJson, ApiErrorResponse::class.java)
        } catch (_: Exception) {
            null
        }
    }
}