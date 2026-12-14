package com.alba.mobileconnect.data

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.telephony.SmsManager
import android.util.Log
import androidx.core.content.ContextCompat

// manda el sms de confirmación al cliente
// lo hace android directamente, no pasa por el servidor
object EnviadorSms {

    // devuelve true si android ha aceptado mandarlo
    fun enviar(context: Context, telefono: String): Boolean {
        // si el móvil no tiene telefonía (tablet sin sim) no se puede mandar
        if (!context.packageManager.hasSystemFeature(PackageManager.FEATURE_TELEPHONY)) {
            return false
        }
        // por si acaso, sin permiso no se intenta
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }

        // corto y sin tildes para que quepa en un solo sms
        val texto = "MobileConnect: tu pedido ya ha sido entregado. Gracias!"

        // cuando android intente mandarlo, avisará a SmsSentReceiver con el resultado
        val intentResultado = Intent(context, SmsSentReceiver::class.java).apply {
            putExtra(SmsSentReceiver.EXTRA_TELEFONO, telefono)
        }
        // FLAG_IMMUTABLE: nadie de fuera puede cambiar este aviso
        // el número distinto en cada envío es para que no se pisen si mando varios seguidos
        val avisoEnviado = PendingIntent.getBroadcast(
            context,
            System.currentTimeMillis().toInt(),
            intentResultado,
            PendingIntent.FLAG_IMMUTABLE
        )

        return try {
            // desde android 12 se coge así, antes con getDefault
            val smsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(SmsManager::class.java)
            } else {
                @Suppress("DEPRECATION")
                SmsManager.getDefault()
            }
            smsManager.sendTextMessage(telefono, null, texto, avisoEnviado, null)
            true
        } catch (e: Exception) {
            // por ejemplo si el número no vale
            Log.e("EnviadorSms", "no se pudo mandar el sms", e)
            false
        }
    }
}