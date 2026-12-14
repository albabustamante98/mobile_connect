package com.alba.mobileconnect.domain

import java.util.UUID

// datos de una entrega
// al servidor se mandan con los nombres en inglés (customer, phone...), eso se hace en data
data class Entrega(
    // id único generado en el móvil, así no se repite aunque haya varios móviles
    val id: String = UUID.randomUUID().toString(),
    val destinatario: String,
    val telefono: String,
    val direccion: String,
    // false = pendiente, true = entregada
    val entregada: Boolean = false,
    // empieza en 1 y sube cuando se marca como entregada
    val version: Int = 1,
    // esto solo lo uso en el móvil, no se manda al servidor
    // true cuando el servidor ya tiene la última versión
    val sincronizada: Boolean = false
) {
    // devuelve una copia entregada, con la versión subida y pendiente de enviar otra vez
    fun marcarComoEntregada(): Entrega {
        return copy(
            entregada = true,
            version = version + 1,
            sincronizada = false
        )
    }
}