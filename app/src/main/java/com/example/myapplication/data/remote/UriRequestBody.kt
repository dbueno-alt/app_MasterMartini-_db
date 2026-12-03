package com.example.myapplication.data.remote

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okio.BufferedSink
import okio.source

/** Envía un archivo (ej. un video de varios MB) leyéndolo por streaming, sin cargarlo completo en memoria. */
class UriRequestBody(private val context: Context, private val uri: Uri, private val mime: String) : RequestBody() {
    override fun contentType(): MediaType? = mime.toMediaTypeOrNull()
    override fun contentLength(): Long = context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
    override fun writeTo(sink: BufferedSink) {
        context.contentResolver.openInputStream(uri)?.use { sink.writeAll(it.source()) }
    }
}

object UriFiles {
    fun mime(context: Context, uri: Uri, fallback: String): String = context.contentResolver.getType(uri) ?: fallback

    fun displayName(context: Context, uri: Uri): String =
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        } ?: "archivo"

    /** Parte multipart "photo" para fotos (se leen completas; las fotos pesan pocos MB). */
    fun photoPart(context: Context, uri: Uri): MultipartBody.Part {
        val mime = mime(context, uri, "image/jpeg")
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: ByteArray(0)
        val body = okhttp3.RequestBody.create(mime.toMediaTypeOrNull(), bytes)
        return MultipartBody.Part.createFormData("photo", displayName(context, uri), body)
    }
}
