package com.alba.mobileconnect

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alba.mobileconnect.data.VigilanteRed
import com.alba.mobileconnect.ui.AppPrincipal
import com.alba.mobileconnect.ui.EntregasViewModel
import com.alba.mobileconnect.ui.theme.MobileConnectTheme

class MainActivity : ComponentActivity() {

    // el viewmodel lo crea android y lo mantiene aunque se gire el móvil
    private val viewModel: EntregasViewModel by viewModels()

    // vigila si hay internet, se enciende en onStart y se apaga en onStop
    private lateinit var vigilanteRed: VigilanteRed

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // si savedInstanceState no es null es que se ha vuelto a crear (por ejemplo al girar)
        Log.d(TAG, "onCreate (recreada: ${savedInstanceState != null})")
        vigilanteRed = VigilanteRed(this)
        // para que el degradado llegue hasta arriba del todo
        enableEdgeToEdge()
        setContent {
            MobileConnectTheme {
                val hayConexion by vigilanteRed.hayConexion.collectAsStateWithLifecycle()
                // toda la app (pantallas y barra) está en AppPrincipal
                AppPrincipal(viewModel, hayConexion)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        Log.d(TAG, "onStart: la app se ve")
        // la app se ve, empiezo a vigilar la red
        vigilanteRed.empezar()
    }

    override fun onResume() {
        super.onResume()
        Log.d(TAG, "onResume: el usuario ya puede usarla")
    }

    override fun onPause() {
        super.onPause()
        Log.d(TAG, "onPause: pierde el foco")
    }

    override fun onStop() {
        super.onStop()
        Log.d(TAG, "onStop: ya no se ve, esta en segundo plano")
        // en segundo plano nadie ve el aviso, libero el callback de red
        vigilanteRed.parar()
    }

    override fun onRestart() {
        super.onRestart()
        Log.d(TAG, "onRestart: vuelve de segundo plano")
    }

    override fun onDestroy() {
        super.onDestroy()
        // isFinishing true = se cierra de verdad, false = se va a volver a crear (girar)
        Log.d(TAG, "onDestroy (se cierra del todo: $isFinishing)")
    }

    companion object {
        // etiqueta para filtrar en logcat
        private const val TAG = "CicloVida"
    }
}