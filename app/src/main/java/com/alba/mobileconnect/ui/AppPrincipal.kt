package com.alba.mobileconnect.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alba.mobileconnect.R
import com.alba.mobileconnect.data.EnviadorSms
import com.alba.mobileconnect.data.SyncWorker
import com.alba.mobileconnect.domain.Entrega
import com.alba.mobileconnect.ui.screens.EntregasScreen
import com.alba.mobileconnect.ui.screens.NuevaEntregaScreen
import com.alba.mobileconnect.ui.theme.*

// las dos pantallas que tiene la app
enum class Pantalla { NUEVA, ENTREGAS }

// permiso nuevo de android 17 para conectar con equipos de la red local
// lo escribo como texto por si el sdk no trae la constante
private const val PERMISO_RED_LOCAL = "android.permission.ACCESS_LOCAL_NETWORK"

// mira si el usuario ya ha dado permiso para mandar sms
fun tienePermisoSms(context: Context): Boolean {
    return ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.SEND_SMS
    ) == PackageManager.PERMISSION_GRANTED
}

// mira si puede conectar con la red local (el servidor de pruebas en 10.0.2.2)
// solo hace falta desde android 17 (api 37), antes se da por concedido
fun tienePermisoRedLocal(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < 37) return true
    return ContextCompat.checkSelfPermission(
        context,
        PERMISO_RED_LOCAL
    ) == PackageManager.PERMISSION_GRANTED
}

// hayConexion = true por defecto
@Composable
fun AppPrincipal(viewModel: EntregasViewModel, hayConexion: Boolean = true) {
    // rememberSaveable para que al girar el móvil siga en la misma pantalla
    var pantalla by rememberSaveable { mutableStateOf(Pantalla.NUEVA) }
    // guarda lo escrito en cada pantalla aunque cambie a la otra
    val estadoPantallas = rememberSaveableStateHolder()

    // cada vez que cambia la lista del viewmodel, la pantalla se vuelve a dibujar sola
    // WithLifecycle: en segundo plano (onStop) deja de escuchar y al volver sigue
    val entregas by viewModel.entregas.collectAsStateWithLifecycle()
    val pendientes = entregas.count { !it.entregada }

    val context = LocalContext.current

    // id de la entrega que espera su sms mientras sale el aviso del permiso
    // saveable para no perderlo si se gira el móvil con el aviso abierto
    var idEsperandoSms by rememberSaveable { mutableStateOf<String?>(null) }

    // para pedir el permiso de red local solo una vez (aunque se gire el móvil)
    var yaPedidoRedLocal by rememberSaveable { mutableStateOf(false) }

    // manda el sms y lo dice en pantalla
    fun mandarSms(entrega: Entrega) {
        val ok = EnviadorSms.enviar(context, entrega.telefono)
        val texto = if (ok) "Enviando SMS a ${entrega.telefono}..." else "No se pudo enviar el SMS"
        Toast.makeText(context, texto, Toast.LENGTH_SHORT).show()
    }

    // saca el aviso de android de "permitir sms" y recibe si dijo que sí o que no
    val pedirPermisoSms = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { concedido ->
        if (concedido) {
            // busco la entrega que estaba esperando y le mando su sms
            val entrega = entregas.find { it.id == idEsperandoSms }
            if (entrega != null) mandarSms(entrega)
        } else {
            // la entrega ya está guardada, solo se queda sin sms
            Toast.makeText(
                context,
                "Entrega guardada, pero sin SMS: falta el permiso",
                Toast.LENGTH_LONG
            ).show()
        }
        idEsperandoSms = null
    }

    // saca el aviso de android para la red local
    val pedirPermisoRedLocal = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { concedido ->
        if (concedido) {
            // ya puede llegar al servidor, mando lo que esté pendiente
            SyncWorker.programar(context)
        } else {
            // las entregas no se pierden, se quedan guardadas en el móvil
            Toast.makeText(
                context,
                "Sin permiso de red local las entregas se guardan en el móvil pero no se envían",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    // al abrir la app, si falta el permiso de red local lo pido (una sola vez)
    LaunchedEffect(Unit) {
        if (!yaPedidoRedLocal && !tienePermisoRedLocal(context)) {
            yaPedidoRedLocal = true
            pedirPermisoRedLocal.launch(PERMISO_RED_LOCAL)
        }
    }

    // botón atrás de android: desde entregas vuelve a nueva en vez de cerrar la app
    BackHandler(enabled = pantalla == Pantalla.ENTREGAS) {
        pantalla = Pantalla.NUEVA
    }

    Box(Modifier.fillMaxSize()) {
        // cambio de pantalla con un fundido suave
        Crossfade(targetState = pantalla, label = "pantallas") { actual ->
            estadoPantallas.SaveableStateProvider(actual) {
                when (actual) {
                    Pantalla.NUEVA -> NuevaEntregaScreen(
                        alGuardar = { destinatario, telefono, direccion ->
                            viewModel.guardarEntrega(destinatario, telefono, direccion)
                        }
                    )
                    Pantalla.ENTREGAS -> EntregasScreen(
                        entregas = entregas,
                        alEntregar = { entrega ->
                            // primero se marca como entregada, el sms nunca bloquea la entrega
                            viewModel.marcarComoEntregada(entrega.id)
                            if (tienePermisoSms(context)) {
                                mandarSms(entrega)
                            } else {
                                // me apunto cuál era y pido el permiso
                                idEsperandoSms = entrega.id
                                pedirPermisoSms.launch(Manifest.permission.SEND_SMS)
                            }
                        },
                        alEliminar = { entrega -> viewModel.eliminarEntrega(entrega.id) },
                        alEmpezarJornada = { viewModel.empezarNuevaJornada() }
                    )
                }
            }
        }

        // la barra va encima de la pantalla, pegada abajo
        // si no hay internet, el aviso sale justo encima de la barra
        Column(Modifier.align(Alignment.BottomCenter)) {
            if (!hayConexion) {
                AvisoSinConexion()
            }
            BarraNavegacion(
                actual = pantalla,
                pendientes = pendientes,
                alCambiar = { pantalla = it }
            )
        }
    }
}

@Composable
fun BarraNavegacion(
    actual: Pantalla,
    pendientes: Int,
    alCambiar: (Pantalla) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .navigationBarsPadding() // para no quedar debajo de los botones del móvil
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Color.White.copy(alpha = 0.9f))
            .border(1.dp, BordeCristal, RoundedCornerShape(24.dp))
            .padding(6.dp)
    ) {
        BotonBarra(
            texto = "Nueva",
            icono = R.drawable.ic_anadir,
            seleccionado = actual == Pantalla.NUEVA,
            alPulsar = { alCambiar(Pantalla.NUEVA) },
            modifier = Modifier.weight(1f)
        )
        // si quedan pendientes se ve el número en la barra
        val textoEntregas = if (pendientes > 0) "Entregas ($pendientes)" else "Entregas"
        BotonBarra(
            texto = textoEntregas,
            icono = R.drawable.ic_lista,
            seleccionado = actual == Pantalla.ENTREGAS,
            alPulsar = { alCambiar(Pantalla.ENTREGAS) },
            modifier = Modifier.weight(1f)
        )
    }
}

// cada botón de la barra con su icono, el seleccionado va en oscuro
@Composable
fun BotonBarra(
    texto: String,
    icono: Int,
    seleccionado: Boolean,
    alPulsar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val color = if (seleccionado) Color.White else TextoSecundario

    Row(
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (seleccionado) TextoPrincipal else Color.Transparent)
            .clickable { alPulsar() }
    ) {
        Icon(
            painter = painterResource(icono),
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            texto,
            color = color,
            fontSize = 16.sp,
            fontWeight = if (seleccionado) FontWeight.Bold else FontWeight.Medium
        )
    }
}

// aviso oscuro que sale cuando el móvil no tiene internet
@Composable
fun AvisoSinConexion() {
    Text(
        "Sin conexión: los cambios se enviarán cuando vuelva la red",
        color = Color.White,
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier
            .padding(horizontal = 20.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(TextoPrincipal)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    )
}