package com.alba.mobileconnect.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// ---------- Degradado del fondo ----------
val Coral = Color(0xFFFF8A5B)
val Magenta = Color(0xFFE9408A)
val Morado = Color(0xFF7B2FBF)
val AmarilloLuz = Color(0xFFFFD166)   // círculo de luz decorativo

// ---------- Botón principal ----------
val CoralBoton = Color(0xFFFF6B4A)

// ---------- Textos ----------
val TextoPrincipal = Color(0xFF1F1235)   // morado casi negro
val TextoSecundario = Color(0xFF5B4A63)  // para direcciones y ayudas

// ---------- Efecto cristal ----------
val Cristal = Color(0xD1FFFFFF)          // blanco al 82 %
val BordeCristal = Color(0xF2FFFFFF)     // blanco al 95 %
val BordeCampo = Color(0xFFF3D9E4)       // borde rosado de los campos
val FondoClaro = Color(0xFFFFF8F3)

// ---------- Estado: pendiente ----------
val Pendiente = Color(0xFFF59E0B)        // franja ámbar
val PendienteFondo = Color(0xFFFEF3C7)
val PendienteTexto = Color(0xFFB45309)

// ---------- Estado: entregada ----------
val Entregada = Color(0xFF16A34A)        // círculo verde
val EntregadaFondo = Color(0xFFECFDF3)
val EntregadaTexto = Color(0xFF14532D)

// ---------- Degradados listos para usar ----------
val DegradadoFondo = Brush.linearGradient(listOf(Coral, Magenta, Morado))
val DegradadoBoton = Brush.horizontalGradient(listOf(CoralBoton, Magenta))

// colores para avisos y errores
val VerdeExito = Color(0xFF15803D)
val RojoError = Color(0xFFDC2626)
val RojoFondo = Color(0xFFFEE2E2)
val RojoTexto = Color(0xFF7F1D1D)

// colores del botón de deslizar
val FondoDeslizar = Color(0xFFFDF2F8)
val TextoDeslizar = Color(0xFF9D2C63)