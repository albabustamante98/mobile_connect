package com.alba.mobileconnect.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkManager
import com.alba.mobileconnect.data.BaseDatos
import com.alba.mobileconnect.data.SyncWorker
import com.alba.mobileconnect.domain.Entrega
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// el viewmodel guarda la lista de entregas y las pantallas se la piden a él
// sobrevive cuando se gira el móvil, así no se pierde la lista
// AndroidViewModel porque necesita la Application para abrir la base de datos
// (la activity no se puede guardar aquí porque se destruye al girar y habría fuga de memoria)
class EntregasViewModel(application: Application) : AndroidViewModel(application) {

    // la base de datos de la app (siempre la misma, es un singleton)
    private val baseDatos = BaseDatos.obtener(application)

    // la lista que se puede cambiar es privada, solo la toca el viewmodel
    private val _entregas = MutableStateFlow<List<Entrega>>(emptyList())

    // las pantallas solo la pueden leer
    val entregas: StateFlow<List<Entrega>> = _entregas.asStateFlow()

    init {
        // al crearse (abrir la app) carga lo que había guardado
        viewModelScope.launch { recargar() }

        // y si se quedó algo sin enviar, lo intenta mandar
        SyncWorker.programar(application)

        // cuando el worker cambia de estado (por ejemplo termina de enviar)
        // recargo la lista para que se vea la nube de "enviada"
        viewModelScope.launch {
            WorkManager.getInstance(application)
                .getWorkInfosForUniqueWorkFlow(SyncWorker.NOMBRE_TRABAJO)
                .collect { recargar() }
        }
    }

    // lee otra vez todo de la base de datos y avisa a la pantalla
    private suspend fun recargar() {
        _entregas.value = baseDatos.obtenerTodas()
    }

    // regla de oro: primero guardar en el móvil, después enviar
    fun guardarEntrega(destinatario: String, telefono: String, direccion: String) {
        val nueva = Entrega(
            destinatario = destinatario.trim(),
            telefono = telefono.trim(),
            direccion = direccion.trim()
        )
        viewModelScope.launch {
            baseDatos.insertar(nueva)
            recargar()
            SyncWorker.programar(getApplication())
        }
    }

    fun marcarComoEntregada(id: String) {
        val entrega = _entregas.value.find { it.id == id } ?: return
        viewModelScope.launch {
            // marcarComoEntregada sube la versión y la deja sin sincronizar
            baseDatos.actualizar(entrega.marcarComoEntregada())
            recargar()
            // hay que reenviarla porque ha cambiado
            SyncWorker.programar(getApplication())
        }
    }

    // solo se borran las pendientes que aún no están en el servidor
    // porque el servidor no tiene opción de borrar (la condición está en el sql)
    fun eliminarEntrega(id: String) {
        viewModelScope.launch {
            baseDatos.borrar(id)
            recargar()
        }
    }

    // quita solo las entregadas Y sincronizadas, las demás se quedan
    // para que no se pierda nada que el servidor todavía no tiene
    fun empezarNuevaJornada() {
        viewModelScope.launch {
            baseDatos.borrarEntregadasYSincronizadas()
            recargar()
        }
    }
}