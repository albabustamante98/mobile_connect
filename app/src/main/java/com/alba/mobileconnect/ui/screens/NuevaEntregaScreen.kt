package com.alba.mobileconnect.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alba.mobileconnect.R
import com.alba.mobileconnect.ui.theme.*
import kotlinx.coroutines.delay

@Composable
fun NuevaEntregaScreen(
    alGuardar: (destinatario: String, telefono: String, direccion: String) -> Unit,
    modifier: Modifier = Modifier
) {
    // uso rememberSaveable para que no se borre lo escrito si se gira el móvil
    var destinatario by rememberSaveable { mutableStateOf("") }
    var telefono by rememberSaveable { mutableStateOf("") }
    var direccion by rememberSaveable { mutableStateOf("") }

    // se pone a true cuando le da a guardar, así no sale todo en rojo nada más abrir
    var intentado by rememberSaveable { mutableStateOf(false) }
    // "" = no hay aviso, "ok" = guardado, "error" = faltan datos
    var aviso by rememberSaveable { mutableStateOf("") }

    // para poder cerrar el teclado al guardar
    val focusManager = LocalFocusManager.current

    val errorDestinatario = intentado && destinatario.isBlank()
    val errorTelefono = intentado && !telefonoValido(telefono)
    val errorDireccion = intentado && direccion.isBlank()

    // el aviso verde se quita solo a los 3 segundos
    LaunchedEffect(aviso) {
        if (aviso == "ok") {
            delay(3000)
            aviso = ""
        }
    }

    // lo hago función para usarla en el botón y en el "Listo" del teclado
    fun guardar() {
        intentado = true
        val todoBien = destinatario.isNotBlank() &&
                telefonoValido(telefono) &&
                direccion.isNotBlank()

        if (todoBien) {
            // se la paso al viewmodel y luego limpio el formulario
            alGuardar(destinatario, telefono, direccion)
            aviso = "ok"
            destinatario = ""
            telefono = ""
            direccion = ""
            intentado = false
            focusManager.clearFocus() // cierro el teclado
        } else {
            aviso = "error"
        }
    }

    // por si se equivoca al escribir: borra todo el formulario de un toque
    fun limpiar() {
        destinatario = ""
        telefono = ""
        direccion = ""
        intentado = false // así no salen los campos en rojo
        aviso = ""
        focusManager.clearFocus() // cierro el teclado
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DegradadoFondo)
    ) {
        // círculos de decoración
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .offset(x = 60.dp, y = (-60).dp)
                .size(220.dp)
                .clip(CircleShape)
                .background(AmarilloLuz.copy(alpha = 0.45f))
        )
        Box(
            Modifier
                .align(Alignment.BottomStart)
                .offset(x = (-50).dp, y = (-120).dp)
                .size(160.dp)
                .clip(CircleShape)
                .background(Morado.copy(alpha = 0.5f))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding() // para que el teclado no tape el botón
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 110.dp) // hueco para la barra
        ) {
            Text("Hola, repartidor", color = Color.White, fontSize = 16.sp)
            Text(
                "Nueva entrega",
                color = Color.White,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(20.dp))

            // tarjeta con efecto cristal
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Cristal)
                    .border(1.dp, BordeCristal, RoundedCornerShape(24.dp))
                    .padding(16.dp)
            ) {
                CampoTexto(
                    etiqueta = "Destinatario",
                    valor = destinatario,
                    alCambiar = { destinatario = it },
                    tipoTeclado = KeyboardType.Text,
                    hayError = errorDestinatario,
                    textoError = "Escribe el nombre del destinatario",
                    icono = R.drawable.ic_persona,
                    mayusculas = true
                )
                CampoTexto(
                    etiqueta = "Teléfono",
                    valor = telefono,
                    // solo dejo números, + y espacios, máximo 15
                    alCambiar = { nuevo ->
                        telefono = nuevo.filter { it.isDigit() || it == '+' || it == ' ' }.take(15)
                    },
                    tipoTeclado = KeyboardType.Phone,
                    hayError = errorTelefono,
                    textoError = "Pon un teléfono de al menos 9 cifras",
                    icono = R.drawable.ic_telefono
                )
                CampoTexto(
                    etiqueta = "Dirección",
                    valor = direccion,
                    alCambiar = { direccion = it },
                    tipoTeclado = KeyboardType.Text,
                    hayError = errorDireccion,
                    textoError = "Escribe la dirección de entrega",
                    icono = R.drawable.ic_ubicacion,
                    mayusculas = true,
                    // es el último campo: el botón del teclado guarda directamente
                    ultimo = true,
                    alPulsarListo = { guardar() }
                )

                Text(
                    "* Campos obligatorios",
                    color = TextoSecundario,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                BotonGuardar(onClick = { guardar() })

                BotonLimpiar(onClick = { limpiar() })

                // el aviso de error se quita cuando ya está todo relleno
                // en un LaunchedEffect para no cambiar el estado mientras se dibuja la pantalla
                LaunchedEffect(errorDestinatario, errorTelefono, errorDireccion) {
                    if (aviso == "error" && !errorDestinatario && !errorTelefono && !errorDireccion) {
                        aviso = ""
                    }
                }

                if (aviso == "ok") {
                    Aviso(esError = false)
                } else if (aviso == "error") {
                    Aviso(esError = true)
                }
            }
        }
    }
}

// 9 cifras o más es un móvil normal
// 4 cifras es el número de un emulador (5554, 5556...), lo dejo para probar los sms
fun telefonoValido(telefono: String): Boolean {
    val cifras = telefono.count { it.isDigit() }
    return cifras >= 9 || cifras == 4
}

// campo de texto reutilizable para no repetir lo mismo 3 veces
@Composable
fun CampoTexto(
    etiqueta: String,
    valor: String,
    alCambiar: (String) -> Unit,
    tipoTeclado: KeyboardType,
    hayError: Boolean,
    textoError: String,
    icono: Int,
    mayusculas: Boolean = false,
    ultimo: Boolean = false,
    alPulsarListo: () -> Unit = {}
) {
    OutlinedTextField(
        value = valor,
        onValueChange = alCambiar,
        label = { Text("$etiqueta *", fontSize = 16.sp) },
        // icono a la izquierda, se pone rojo si hay error
        leadingIcon = {
            Icon(
                painter = painterResource(icono),
                contentDescription = null,
                tint = if (hayError) RojoError else TextoSecundario
            )
        },
        singleLine = true,
        isError = hayError,
        // el texto rojo de debajo solo sale si hay error
        supportingText = if (hayError) {
            { Text(textoError, fontSize = 14.sp, fontWeight = FontWeight.Medium) }
        } else null,
        textStyle = TextStyle(fontSize = 18.sp, color = TextoPrincipal),
        keyboardOptions = KeyboardOptions(
            // mayúscula al empezar cada palabra en nombres y direcciones
            capitalization = if (mayusculas) KeyboardCapitalization.Words else KeyboardCapitalization.None,
            keyboardType = tipoTeclado,
            // "siguiente" pasa al otro campo, "listo" en el último
            imeAction = if (ultimo) ImeAction.Done else ImeAction.Next
        ),
        keyboardActions = KeyboardActions(onDone = { alPulsarListo() }),
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Color.White,
            unfocusedContainerColor = Color.White,
            errorContainerColor = Color.White,
            focusedBorderColor = Magenta,
            unfocusedBorderColor = BordeCampo,
            errorBorderColor = RojoError,
            focusedLabelColor = Magenta,
            unfocusedLabelColor = TextoSecundario,
            errorLabelColor = RojoError,
            errorSupportingTextColor = RojoError,
            errorCursorColor = RojoError
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 6.dp)
    )
}

// botón con degradado (el Button normal no deja poner degradado fácil)
@Composable
fun BotonGuardar(onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(DegradadoBoton)
            .clickable { onClick() }
    ) {
        Text(
            "Guardar entrega",
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

// botón de texto para borrar el formulario, a la derecha y debajo de guardar
// 48dp de alto para que sea fácil de pulsar con el dedo
@Composable
fun BotonLimpiar(onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.CenterEnd,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .padding(top = 4.dp)
                .height(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable { onClick() }
                .padding(horizontal = 12.dp)
        ) {
            Text(
                "Limpiar campos",
                color = Magenta,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

// tarjeta de aviso: verde si se ha guardado, roja si faltan datos
@Composable
fun Aviso(esError: Boolean) {
    val fondo = if (esError) RojoFondo else VerdeExito
    val colorCirculo = if (esError) RojoError else Color.White
    val colorIcono = if (esError) Color.White else VerdeExito
    val colorTexto = if (esError) RojoTexto else Color.White
    val icono = if (esError) "!" else "✓"
    val titulo = if (esError) "Faltan datos" else "¡Entrega guardada!"
    val detalle = if (esError) "Revisa los campos marcados en rojo" else "Se ha añadido como pendiente"

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 14.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(fondo)
            .border(
                1.dp,
                if (esError) RojoError else VerdeExito,
                RoundedCornerShape(16.dp)
            )
            .padding(14.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(colorCirculo)
        ) {
            Text(icono, color = colorIcono, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(titulo, color = colorTexto, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(detalle, color = colorTexto, fontSize = 14.sp)
        }
    }
}

@Preview(showBackground = true)
@Composable
fun NuevaEntregaPreview() {
    MobileConnectTheme {
        NuevaEntregaScreen(alGuardar = { _, _, _ -> })
    }
}