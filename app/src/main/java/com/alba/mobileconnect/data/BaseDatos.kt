package com.alba.mobileconnect.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.alba.mobileconnect.domain.Entrega
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// base de datos local del móvil (mobile_connect.db)
// todo se guarda aquí primero, así no se pierde al cerrar la app ni sin red
class BaseDatos private constructor(context: Context) :
    SQLiteOpenHelper(context, NOMBRE, null, VERSION_BD) {

    // solo se ejecuta la primera vez, cuando el archivo todavía no existe
    override fun onCreate(db: SQLiteDatabase) {
        // entregada y sincronizada van como 0/1 porque sqlite no tiene true/false
        // creada es la hora en que se guardó, para ordenar la lista
        db.execSQL(
            """
            CREATE TABLE entregas (
                id TEXT PRIMARY KEY,
                destinatario TEXT NOT NULL,
                telefono TEXT NOT NULL,
                direccion TEXT NOT NULL,
                entregada INTEGER NOT NULL DEFAULT 0,
                version INTEGER NOT NULL DEFAULT 1,
                sincronizada INTEGER NOT NULL DEFAULT 0,
                creada INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    // si algún día cambio la tabla subo VERSION_BD
    // para el reto lo simplifico: borro la tabla y la creo otra vez
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS entregas")
        onCreate(db)
    }

    // todas las entregas, la más nueva la primera
    suspend fun obtenerTodas(): List<Entrega> = withContext(Dispatchers.IO) {
        val lista = mutableListOf<Entrega>()
        readableDatabase.rawQuery(
            "SELECT * FROM entregas ORDER BY creada DESC", null
        ).use { cursor ->
            // recorro fila a fila y paso cada una a Entrega
            while (cursor.moveToNext()) {
                lista.add(
                    Entrega(
                        id = cursor.getString(cursor.getColumnIndexOrThrow("id")),
                        destinatario = cursor.getString(cursor.getColumnIndexOrThrow("destinatario")),
                        telefono = cursor.getString(cursor.getColumnIndexOrThrow("telefono")),
                        direccion = cursor.getString(cursor.getColumnIndexOrThrow("direccion")),
                        entregada = cursor.getInt(cursor.getColumnIndexOrThrow("entregada")) == 1,
                        version = cursor.getInt(cursor.getColumnIndexOrThrow("version")),
                        sincronizada = cursor.getInt(cursor.getColumnIndexOrThrow("sincronizada")) == 1
                    )
                )
            }
        }
        lista
    }

    // guarda una entrega nueva
    suspend fun insertar(entrega: Entrega) {
        withContext(Dispatchers.IO) {
            val valores = ContentValues().apply {
                put("id", entrega.id)
                put("destinatario", entrega.destinatario)
                put("telefono", entrega.telefono)
                put("direccion", entrega.direccion)
                put("entregada", if (entrega.entregada) 1 else 0)
                put("version", entrega.version)
                put("sincronizada", if (entrega.sincronizada) 1 else 0)
                put("creada", System.currentTimeMillis())
            }
            writableDatabase.insert("entregas", null, valores)
        }
    }

    // guarda los cambios de estado de una entrega que ya existe
    suspend fun actualizar(entrega: Entrega) {
        withContext(Dispatchers.IO) {
            val valores = ContentValues().apply {
                put("entregada", if (entrega.entregada) 1 else 0)
                put("version", entrega.version)
                put("sincronizada", if (entrega.sincronizada) 1 else 0)
            }
            writableDatabase.update("entregas", valores, "id = ?", arrayOf(entrega.id))
        }
    }

    // solo borra si sigue pendiente y el servidor no la tiene
    // (el servidor no tiene opción de borrar)
    suspend fun borrar(id: String) {
        withContext(Dispatchers.IO) {
            writableDatabase.delete(
                "entregas",
                "id = ? AND entregada = 0 AND sincronizada = 0",
                arrayOf(id)
            )
        }
    }

    // nueva jornada: quita solo las entregadas que el servidor ya tiene
    suspend fun borrarEntregadasYSincronizadas() {
        withContext(Dispatchers.IO) {
            writableDatabase.delete("entregas", "entregada = 1 AND sincronizada = 1", null)
        }
    }

    // las que el servidor todavía no tiene (nuevas o cambiadas)
    suspend fun obtenerSinSincronizar(): List<Entrega> {
        return obtenerTodas().filter { !it.sincronizada }
    }

    // marca como sincronizada SOLO si la versión no ha cambiado mientras se enviaba
    // si el repartidor la ha entregado mientras tanto, la version ya es otra y no se toca
    // asi el siguiente envío manda la version nueva
    suspend fun marcarSincronizada(id: String, versionEnviada: Int): Boolean {
        return withContext(Dispatchers.IO) {
            val valores = ContentValues().apply { put("sincronizada", 1) }
            val filas = writableDatabase.update(
                "entregas",
                valores,
                "id = ? AND version = ?",
                arrayOf(id, versionEnviada.toString())
            )
            // si no ha cambiado ninguna fila es que la versión ya era otra
            filas > 0
        }
    }

    companion object {
        private const val NOMBRE = "mobile_connect.db"
        private const val VERSION_BD = 1

        // la única base de datos de la app
        @Volatile
        private var instancia: BaseDatos? = null

        // singleton: si ya existe la devuelvo, si no la creo
        // con applicationContext para no guardar la activity (evita fugas de memoria)
        fun obtener(context: Context): BaseDatos {
            return instancia ?: synchronized(this) {
                instancia ?: BaseDatos(context.applicationContext).also { instancia = it }
            }
        }
    }
}