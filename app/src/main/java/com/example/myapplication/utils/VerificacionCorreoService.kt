package com.example.myapplication.utils

import kotlin.random.Random

object VerificacionCorreoService {
    private var codigoActivo: String? = null
    private var correoPendiente: String? = null

    fun solicitarEnvioCodigo(email: String): String {
        val limpio = email.trim().lowercase()
        val codigo = Random.nextInt(100000, 999999).toString()
        correoPendiente = limpio
        codigoActivo = codigo
        // TODO (Etapa Backend): Llamar aquí al endpoint de Spring Boot para envío SMTP real al correo
        return codigo
    }

    fun verificarCodigo(email: String, codigoIngresado: String): Boolean {
        val limpio = email.trim().lowercase()
        val valido = correoPendiente == limpio &&
                codigoActivo != null &&
                codigoActivo == codigoIngresado.trim()
        if (valido) {
            codigoActivo = null
            correoPendiente = null
        }
        return valido
    }

    fun limpiar() {
        codigoActivo = null
        correoPendiente = null
    }
}