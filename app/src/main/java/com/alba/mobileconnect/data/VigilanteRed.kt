package com.alba.mobileconnect.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// vigila si el móvil tiene internet para avisar al repartidor
// solo vigila mientras la app se ve (onStart) y para en segundo plano (onStop)
class VigilanteRed(context: Context) {

    private val connectivityManager =
        context.applicationContext.getSystemService(ConnectivityManager::class.java)

    // true = hay internet, la pantalla lo lee
    private val _hayConexion = MutableStateFlow(true)
    val hayConexion: StateFlow<Boolean> = _hayConexion.asStateFlow()

    // android avisa aquí cuando la red aparece o se pierde
    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            _hayConexion.value = true
        }

        override fun onLost(network: Network) {
            _hayConexion.value = false
        }
    }

    private var vigilando = false

    fun empezar() {
        if (vigilando) return
        // miro cómo está ahora mismo, por si ya empieza sin red
        _hayConexion.value = tieneInternetAhora()
        connectivityManager.registerDefaultNetworkCallback(callback)
        vigilando = true
        Log.d("CicloVida", "red: empiezo a vigilar la conexión")
    }

    fun parar() {
        if (!vigilando) return
        // me borro de los avisos de android para no gastar batería en segundo plano
        connectivityManager.unregisterNetworkCallback(callback)
        vigilando = false
        Log.d("CicloVida", "red: dejo de vigilar (callback liberado)")
    }

    private fun tieneInternetAhora(): Boolean {
        val red = connectivityManager.activeNetwork ?: return false
        val capacidades = connectivityManager.getNetworkCapabilities(red) ?: return false
        return capacidades.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}