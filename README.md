# Mobile Connect

App Android para repartidores que **funciona sin conexión**: cada entrega se guarda primero en el móvil y se sincroniza con un servidor propio en cuanto hay red. Al entregar un paquete, la app avisa al cliente por SMS.

Proyecto del módulo *Programación Multimedia y Dispositivos Móviles* (2.º DAM), calificado con un **10**.

## Qué hace

- **Registrar entregas** con destinatario, teléfono y dirección.
- **Listado de entregas** con su estado: pendiente o entregada. Para marcarla como entregada se desliza la tarjeta.
- **Funciona sin internet**: todo se guarda en SQLite en el móvil, así que no se pierde nada aunque se cierre la app o no haya cobertura.
- **Sincronización en segundo plano**: las entregas pendientes se envían al servidor por HTTP (JSON) con WorkManager, solo cuando hay red y con reintentos si algo falla.
- **Control de versiones** de cada entrega: al marcarla como entregada sube de versión (v1 → v2) y se vuelve a enviar. El servidor nunca deja que un envío antiguo pise a uno más nuevo.
- **Aviso de conexión**: la app detecta si hay internet y se lo muestra al repartidor.
- **SMS al cliente** al completar la entrega, con permiso en tiempo de ejecución y confirmación de envío.
- **Interfaz pensada para la calle**: botones grandes, texto legible y buen contraste.

## Tecnologías

| App Android | Servidor |
|---|---|
| Kotlin · Jetpack Compose · Material 3 | Python 3 (solo librería estándar) |
| Arquitectura MVVM (ViewModel + StateFlow) | `http.server` con API REST en JSON |
| SQLite (SQLiteOpenHelper) | SQLite |
| Coroutines (`Dispatchers.IO`) | |
| WorkManager · ConnectivityManager · SmsManager | |

API mínima: Android 8.0 (API 26).

## Estructura

```
app/src/main/java/com/alba/mobileconnect/
├── MainActivity.kt          una sola Activity
├── domain/
│   └── Entrega.kt           modelo de datos
├── data/
│   ├── BaseDatos.kt         SQLite en el móvil
│   ├── SyncWorker.kt        sincronización con el servidor (WorkManager)
│   ├── VigilanteRed.kt      detecta si hay conexión
│   ├── EnviadorSms.kt       envío del SMS al cliente
│   └── SmsSentReceiver.kt   confirma que el SMS ha salido
└── ui/
    ├── AppPrincipal.kt      navegación entre pantallas
    ├── EntregasViewModel.kt estado de la app
    ├── screens/             Nueva entrega y Entregas
    └── theme/               colores y tipografía
servidor/
└── servidor.py              servidor REST en Python
```

## Cómo funciona la sincronización

1. La entrega se guarda **primero en el móvil** (SQLite) y se marca como *no sincronizada*.
2. WorkManager lanza `SyncWorker` cuando hay red y envía las pendientes con `POST /deliveries`.
3. Si el servidor responde bien, la entrega se marca como sincronizada, pero solo si su versión no ha cambiado mientras se enviaba.
4. Si falla (sin red, servidor apagado…), WorkManager lo reintenta esperando cada vez más (10 s, 20 s, 40 s…).

"Entregada" y "sincronizada" son cosas distintas: una entrega puede estar entregada y pendiente todavía de llegar al servidor.

## Cómo probarlo

**1. Servidor** (necesita Python 3, no hay que instalar nada más):

```bash
python servidor/servidor.py
```

Para ver lo que ha recibido, abre en el navegador http://localhost:8000/deliveries

**2. App:** abre el proyecto en Android Studio y ejecútalo.

- En el **emulador** se conecta sola al servidor del ordenador (`10.0.2.2:8000`).
- En un **móvil real** por USB, ejecuta antes `adb reverse tcp:8000 tcp:8000`.
- Para probar los SMS entre dos emuladores, usa como teléfono el número del otro emulador (por ejemplo, `5556`).

## Autora

**Alba Bustamante Blasco** · Estudiante de 2.º de DAM
[LinkedIn](https://www.linkedin.com/in/alba-bustamante-blasco)
