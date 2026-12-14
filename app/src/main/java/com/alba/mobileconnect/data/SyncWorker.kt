package com.alba.mobileconnect.data

import android.content.Context
import android.os.Build
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.alba.mobileconnect.domain.Entrega
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.TimeUnit

// manda al servidor las entregas que todavía no tiene
// lo ejecuta workmanager en segundo plano, solo cuando hay red
class SyncWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val baseDatos = BaseDatos.obtener(applicationContext)
        val pendientes = baseDatos.obtenerSinSincronizar()
        Log.d(TAG, "empiezo, pendientes de enviar: ${pendientes.size} (intento ${runAttemptCount + 1})")

        var hayFallos = false
        for (entrega in pendientes) {
            if (enviar(entrega)) {
                // el servidor la tiene, la marco solo si la versión sigue igual
                val marcada = baseDatos.marcarSincronizada(entrega.id, entrega.version)
                if (!marcada) {
                    Log.d(TAG, "la version cambio mientras se enviaba, se reenviara")
                }
            } else {
                hayFallos = true
            }
        }

        // si algo falló, workmanager lo vuelve a intentar más tarde (cada vez espera más)
        return if (hayFallos) {
            Log.d(TAG, "ha fallado algun envio, lo reintento luego")
            Result.retry()
        } else {
            Result.success()
        }
    }

    // manda una entrega por http post en json, devuelve true si el servidor contesta 2xx
    // va en Dispatchers.IO porque la red es lenta y no puede ir en el hilo principal
    private suspend fun enviar(entrega: Entrega): Boolean = withContext(Dispatchers.IO) {
        var conexion: HttpURLConnection? = null
        try {
            // el servidor espera los nombres en inglés
            val json = JSONObject().apply {
                put("id", entrega.id)
                put("customer", entrega.destinatario)
                put("phone", entrega.telefono)
                put("address", entrega.direccion)
                put("delivered", entrega.entregada)
                put("version", entrega.version)
            }

            conexion = (URL(urlServidor()).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                // si el servidor no contesta en 10 segundos se da por fallido
                connectTimeout = 10_000
                readTimeout = 10_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }

            conexion.outputStream.use { salida ->
                salida.write(json.toString().toByteArray(Charsets.UTF_8))
            }

            // solo miro el código de respuesta, no el texto
            val codigo = conexion.responseCode
            Log.d(TAG, "enviada version ${entrega.version}, el servidor contesta $codigo")
            codigo in 200..299
        } catch (e: IOException) {
            // sin red, servidor apagado, tiempo agotado...
            Log.e(TAG, "no se pudo enviar: ${e.message}")
            false
        } finally {
            conexion?.disconnect()
        }
    }

    companion object {
        private const val TAG = "SyncWorker"

        // nombre del trabajo para que no se lancen varios a la vez sin control
        const val NOMBRE_TRABAJO = "sincronizar_entregas"

        // mira si la app está en el emulador de android studio
        private fun esEmulador(): Boolean {
            return Build.FINGERPRINT.contains("generic") ||
                    Build.FINGERPRINT.contains("emulator") ||
                    Build.HARDWARE.contains("ranchu") ||
                    Build.HARDWARE.contains("goldfish") ||
                    Build.PRODUCT.contains("sdk")
        }

        // emulador: 10.0.2.2 es mi ordenador visto desde el emulador
        // móvil real: 127.0.0.1 con "adb reverse", que lleva el puerto 8000 por el cable usb al ordenador
        private fun urlServidor(): String {
            return if (esEmulador()) {
                "http://10.0.2.2:8000/deliveries"
            } else {
                "http://127.0.0.1:8000/deliveries"
            }
        }

        // pide a workmanager que sincronice cuando haya red
        fun programar(context: Context) {
            val condiciones = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED) // solo con red
                .build()

            val peticion = OneTimeWorkRequestBuilder<SyncWorker>()
                .setConstraints(condiciones)
                // Si falla: espera 10 s, luego 20 s, 40 s... (exponencial)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.SECONDS)
                .build()

            // REPLACE: si había uno esperando (por ejemplo en un reintento largo),
            // lo cambia por este nuevo, que empieza ya en cuanto haya red
            // no se pierde nada porque el nuevo coge TODAS las pendientes de la base de datos
            WorkManager.getInstance(context).enqueueUniqueWork(
                NOMBRE_TRABAJO,
                ExistingWorkPolicy.REPLACE,
                peticion
            )
        }
    }
}