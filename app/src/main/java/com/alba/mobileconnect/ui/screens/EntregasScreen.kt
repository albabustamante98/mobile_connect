package com.alba.mobileconnect.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alba.mobileconnect.R
import com.alba.mobileconnect.domain.Entrega
import com.alba.mobileconnect.ui.theme.*
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

// datos de prueba para ver la pantalla en el preview
val entregasDeEjemplo = listOf(
    Entrega(destinatario = "Lucía Pérez", telefono = "5556", direccion = "C/ Mayor 12"),
    Entrega(destinatario = "Ana Ruiz", telefono = "600123456", direccion = "C/ Luna 7"),
    Entrega(
        destinatario = "Marcos Gil", telefono = "611222333", direccion = "Av. Sol 4",
        entregada = true, version = 2
    )
)

// la pantalla no guarda la lista, se la pasan desde fuera
// y avisa al viewmodel de lo que pulsa el repartidor
@Composable
fun EntregasScreen(
    entregas: List<Entrega>,
    alEntregar: (Entrega) -> Unit,
    alEliminar: (Entrega) -> Unit,
    alEmpezarJornada: () -> Unit,
    modifier: Modifier = Modifier
) {
    val total = entregas.size
    val pendientes = entregas.count { !it.entregada }
    val hechas = entregas.count { it.entregada }
    // primero las pendientes, que son las que le interesan al repartidor
    val ordenadas = entregas.sortedBy { it.entregada }
    // hay entregas y no queda ninguna pendiente
    val todoHecho = entregas.isNotEmpty() && pendientes == 0

    // para los avisos de confirmación, saveable para que no se cierren al girar
    var idABorrar by rememberSaveable { mutableStateOf<String?>(null) }
    var preguntarJornada by rememberSaveable { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DegradadoFondo)
    ) {
        // círculo de decoración
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .offset(x = 60.dp, y = (-60).dp)
                .size(220.dp)
                .clip(CircleShape)
                .background(AmarilloLuz.copy(alpha = 0.45f))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            Spacer(Modifier.height(20.dp))
            Text(
                "Tus entregas",
                color = Color.White,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(16.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                // total = pendientes + entregadas, para ver de un vistazo el trabajo del día
                Contador(total, "Total", TextoPrincipal, Modifier.weight(1f))
                Contador(pendientes, "Pendientes", PendienteTexto, Modifier.weight(1f))
                Contador(hechas, "Entregadas", VerdeExito, Modifier.weight(1f))
            }

            Spacer(Modifier.height(16.dp))

            if (entregas.isEmpty()) {
                ListaVacia()
            } else {
                // LazyColumn solo dibuja las tarjetas que se ven, gasta menos memoria
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 110.dp), // hueco para la barra de abajo
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding()
                ) {
                    // si ya está todo, sale arriba la tarjeta de felicitación
                    if (todoHecho) {
                        item {
                            TarjetaTodoEntregado(hechas, alPulsar = { preguntarJornada = true })
                        }
                    }
                    items(ordenadas, key = { it.id }) { entrega ->
                        TarjetaEntrega(
                            entrega = entrega,
                            alEntregar = { alEntregar(entrega) },
                            alEliminar = { idABorrar = entrega.id }
                        )
                    }
                }
            }
        }
    }

    // pregunto antes de borrar para que no se borre sin querer
    val entregaABorrar = entregas.find { it.id == idABorrar }
    if (entregaABorrar != null) {
        Confirmacion(
            titulo = "Eliminar entrega",
            texto = "¿Seguro que quieres eliminar la entrega de ${entregaABorrar.destinatario}?",
            textoBoton = "Eliminar",
            colorBoton = RojoError,
            alConfirmar = {
                alEliminar(entregaABorrar)
                idABorrar = null
            },
            alCancelar = { idABorrar = null }
        )
    }

    if (preguntarJornada) {
        Confirmacion(
            titulo = "Nueva jornada",
            texto = "¿Seguro que quieres empezar una nueva jornada? Se quitarán de la lista las entregas ya realizadas.",
            textoBoton = "Empezar",
            colorBoton = VerdeExito,
            alConfirmar = {
                alEmpezarJornada()
                preguntarJornada = false
            },
            alCancelar = { preguntarJornada = false }
        )
    }
}

// cajita de cristal con un número grande
@Composable
fun Contador(numero: Int, texto: String, colorNumero: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Cristal)
            .border(1.dp, BordeCristal, RoundedCornerShape(18.dp))
            .padding(14.dp)
    ) {
        Text("$numero", color = colorNumero, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        // maxLines 1 para que no se parta si la cajita es estrecha (ahora hay 3)
        Text(texto, color = TextoSecundario, fontSize = 15.sp, maxLines = 1)
    }
}

@Composable
fun TarjetaEntrega(entrega: Entrega, alEntregar: () -> Unit, alEliminar: () -> Unit) {
    val forma = RoundedCornerShape(20.dp)

    if (entrega.entregada) {
        // entregada: toda la tarjeta en verde suave con un check
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(forma)
                .background(EntregadaFondo)
                .border(1.dp, Entregada.copy(alpha = 0.4f), forma)
                .padding(16.dp)
        ) {
            CirculoIcono(R.drawable.ic_check, Entregada, Color.White)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(entrega.destinatario, color = EntregadaTexto, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(entrega.direccion, color = EntregadaTexto, fontSize = 15.sp)
                Text("Entregada", color = VerdeExito, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                EstadoEnvio(entrega.sincronizada)
            }
        }
    } else {
        // pendiente: cristal con una franja ámbar a la izquierda
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(forma)
                .background(Cristal)
                .border(1.dp, BordeCristal, forma)
                .drawBehind {
                    drawRect(Pendiente, size = Size(6.dp.toPx(), size.height))
                }
                .padding(start = 22.dp, end = 8.dp, top = 16.dp, bottom = 16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CirculoIcono(R.drawable.ic_reloj, PendienteFondo, PendienteTexto)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(entrega.destinatario, color = TextoPrincipal, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(entrega.direccion, color = TextoSecundario, fontSize = 15.sp)
                    Text("Pendiente · ${entrega.telefono}", color = PendienteTexto, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
                // solo se puede borrar si el servidor aún no la tiene
                if (!entrega.sincronizada) {
                    IconButton(onClick = alEliminar) {
                        Icon(
                            painter = painterResource(R.drawable.ic_borrar),
                            contentDescription = "Eliminar entrega",
                            tint = TextoSecundario
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            EstadoEnvio(entrega.sincronizada)
            Spacer(Modifier.height(12.dp))
            Box(Modifier.padding(end = 8.dp)) {
                DeslizarParaEntregar(alEntregar)
            }
        }
    }
}

// texto pequeño con una nube: si el servidor ya tiene la entrega o no
// entregada y enviada son cosas distintas
@Composable
fun EstadoEnvio(sincronizada: Boolean) {
    val color = if (sincronizada) VerdeExito else TextoSecundario
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            painter = painterResource(if (sincronizada) R.drawable.ic_nube_ok else R.drawable.ic_nube_pendiente),
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            if (sincronizada) "Enviada al servidor" else "Sin enviar al servidor",
            color = color,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

// sale arriba de la lista cuando no queda ninguna pendiente
@Composable
fun TarjetaTodoEntregado(hechas: Int, alPulsar: () -> Unit) {
    val palabra = if (hechas == 1) "entrega" else "entregas"
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(VerdeExito)
            .padding(20.dp)
    ) {
        Text("¡Todo entregado! 🎉", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text("Has completado $hechas $palabra", color = Color.White, fontSize = 16.sp)
        Spacer(Modifier.height(14.dp))
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White)
                .clickable { alPulsar() }
        ) {
            Text("Empezar nueva jornada", color = VerdeExito, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        }
    }
}

// ventana de "¿seguro?" que uso para borrar y para la nueva jornada
@Composable
fun Confirmacion(
    titulo: String,
    texto: String,
    textoBoton: String,
    colorBoton: Color,
    alConfirmar: () -> Unit,
    alCancelar: () -> Unit
) {
    AlertDialog(
        onDismissRequest = alCancelar,
        title = { Text(titulo, color = TextoPrincipal, fontWeight = FontWeight.Bold) },
        text = { Text(texto, color = TextoSecundario, fontSize = 16.sp) },
        confirmButton = {
            TextButton(onClick = alConfirmar) {
                Text(textoBoton, color = colorBoton, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = alCancelar) {
                Text("Cancelar", color = TextoSecundario, fontSize = 16.sp)
            }
        },
        containerColor = Color.White,
        shape = RoundedCornerShape(24.dp)
    )
}

// círculo de color con un icono dentro
@Composable
fun CirculoIcono(icono: Int, fondo: Color, colorIcono: Color) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(fondo)
    ) {
        Icon(
            painter = painterResource(icono),
            contentDescription = null,
            tint = colorIcono,
            modifier = Modifier.size(24.dp)
        )
    }
}

// barra que hay que arrastrar hasta el final para marcar la entrega
// así no se marca sin querer al tocar la pantalla con prisa
@Composable
fun DeslizarParaEntregar(alEntregar: () -> Unit) {
    val forma = RoundedCornerShape(16.dp)
    val tamBoton = 48.dp

    // ancho de la barra en píxeles, lo sé cuando ya está dibujada
    var anchoBarra by remember { mutableIntStateOf(0) }
    val densidad = LocalDensity.current
    val botonPx = with(densidad) { tamBoton.toPx() }
    val margenPx = with(densidad) { 8.dp.toPx() } // 4dp de padding por cada lado
    // hasta donde puede llegar el botón
    val maximo = (anchoBarra - botonPx - margenPx).coerceAtLeast(0f)

    // posición del botón, con Animatable para que vuelva con animación
    val posicion = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val vibracion = LocalHapticFeedback.current

    // de 0 a 1 según lo que se ha deslizado, para ir quitando el texto
    val progreso = if (maximo > 0f) posicion.value / maximo else 0f

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(forma)
            .background(FondoDeslizar)
            .border(1.dp, BordeCampo, forma)
            .onSizeChanged { anchoBarra = it.width }
            .padding(4.dp)
    ) {
        Text(
            "Desliza para entregar",
            color = TextoDeslizar,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .align(Alignment.Center)
                .alpha(1f - progreso)
        )

        // el botón que se arrastra
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .offset { IntOffset(posicion.value.roundToInt(), 0) }
                .size(tamBoton)
                .clip(RoundedCornerShape(12.dp))
                .background(DegradadoBoton)
                .pointerInput(maximo) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            scope.launch {
                                if (posicion.value > maximo * 0.85f) {
                                    // ha llegado casi al final: lo termino de llevar y entrego
                                    posicion.animateTo(maximo)
                                    vibracion.performHapticFeedback(HapticFeedbackType.LongPress)
                                    alEntregar()
                                } else {
                                    // no ha llegado, vuelve al principio
                                    posicion.animateTo(0f)
                                }
                            }
                        },
                        onDragCancel = {
                            scope.launch { posicion.animateTo(0f) }
                        }
                    ) { cambio, arrastre ->
                        cambio.consume()
                        scope.launch {
                            // muevo el botón sin salirme de la barra
                            posicion.snapTo((posicion.value + arrastre).coerceIn(0f, maximo))
                        }
                    }
                }
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_flechas),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

// lo que sale si todavía no hay ninguna entrega
@Composable
fun ListaVacia() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Cristal)
            .border(1.dp, BordeCristal, RoundedCornerShape(20.dp))
            .padding(24.dp)
    ) {
        Text("Aún no hay entregas", color = TextoPrincipal, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text(
            "Crea la primera desde la pantalla Nueva",
            color = TextoSecundario,
            fontSize = 15.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Preview(showBackground = true)
@Composable
fun EntregasPreview() {
    MobileConnectTheme {
        EntregasScreen(
            entregas = entregasDeEjemplo,
            alEntregar = {},
            alEliminar = {},
            alEmpezarJornada = {}
        )
    }
}