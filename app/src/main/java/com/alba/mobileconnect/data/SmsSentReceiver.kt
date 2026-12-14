package com.alba.mobileconnect.data

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.telephony.SmsManager
import android.util.Log
import android.widget.Toast

// android avisa aquí cuando ha intentado mandar el sms
// "enviado" solo dice que salió del móvil, no que le haya llegado al cliente
class SmsSentReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val telefono = intent.getStringExtra(EXTRA_TELEFONO) ?: ""

        // miro el código que devuelve android
        val texto = when (resultCode) {
            Activity.RESULT_OK -> "SMS enviado a $telefono"
            SmsManager.RESULT_ERROR_NO_SERVICE -> "SMS no enviado: sin cobertura"
            SmsManager.RESULT_ERROR_RADIO_OFF -> "SMS no enviado: modo avión"
            else -> "Error al enviar el SMS (codigo $resultCode)"
        }

        // en el log no pongo el teléfono, solo el resultado
        if (resultCode == Activity.RESULT_OK) {
            Log.d("SmsSentReceiver", "SMS enviado correctamente (RESULT_OK)")
        } else {
            Log.e("SmsSentReceiver", "Error al enviar el SMS, codigo $resultCode")
        }

        // aviso en pantalla
        Toast.makeText(context.applicationContext, texto, Toast.LENGTH_LONG).show()
    }

    companion object {
        // nombre del dato que va dentro del aviso
        const val EXTRA_TELEFONO = "telefono"
    }
}