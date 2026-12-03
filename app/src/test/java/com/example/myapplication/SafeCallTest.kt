package com.example.myapplication

import com.example.myapplication.data.repo.ApiError
import com.example.myapplication.data.repo.safeCall
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.*
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

class SafeCallTest {
    @Test fun successIsWrapped() = runBlocking { assertEquals(5, safeCall { 5 }.getOrNull()) }

    @Test fun httpErrorUsesServerMessageAndCode() = runBlocking {
        val body = """{"error":"Código incorrecto"}""".toResponseBody("application/json".toMediaType())
        val r = safeCall<Int> { throw HttpException(Response.error<Any>(400, body)) }
        val e = r.exceptionOrNull() as ApiError
        assertEquals("Código incorrecto", e.message)
        assertEquals(400, e.code)
    }

    @Test fun httpErrorWithoutJsonFallsBackToGenericMessage() = runBlocking {
        val body = "oops".toResponseBody("text/plain".toMediaType())
        val e = safeCall<Int> { throw HttpException(Response.error<Any>(403, body)) }.exceptionOrNull() as ApiError
        assertEquals("No tienes permiso", e.message)
    }

    @Test fun networkErrorBecomesFriendlyMessage() = runBlocking {
        val e = safeCall<Int> { throw IOException("timeout") }.exceptionOrNull() as ApiError
        assertEquals("No hay conexión con el servidor", e.message)
    }
}
