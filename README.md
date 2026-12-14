<div align="center">

# 📦 Mobile Connect

### App Android para repartidores que funciona sin conexión

![Kotlin](https://img.shields.io/badge/Kotlin-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack_Compose-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)
![Android](https://img.shields.io/badge/Android-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![SQLite](https://img.shields.io/badge/SQLite-003B57?style=for-the-badge&logo=sqlite&logoColor=white)
![Python](https://img.shields.io/badge/Python-3776AB?style=for-the-badge&logo=python&logoColor=white)

Proyecto del módulo **Programación Multimedia y Dispositivos Móviles** (2.º DAM) · Calificación: **10** ⭐

<img src="media/demo.gif" alt="Demostración de Mobile Connect: registrar entregas, deslizar para entregar y sincronizar con el servidor" width="280">

<sub>Una jornada completa: registrar entregas, entregarlas deslizando, aviso por SMS y sincronización con el servidor.</sub>

</div>

---

## 📋 Descripción

Mobile Connect es una app pensada para un repartidor en la calle, donde la cobertura va y viene. Cada entrega se guarda **primero en el móvil** y se envía al servidor **en segundo plano** cuando hay red, así que no se pierde nada aunque no haya internet o se cierre la app.

Al marcar un paquete como entregado, la app **avisa al cliente por SMS**.

El diseño es propio: efecto cristal (*glassmorphism*) sobre un degradado coral y magenta, con botones grandes y buen contraste para usarla con prisas y en la calle.

## ✨ Funcionalidades

**📝 Gestión de entregas**
- **Registrar entregas** con destinatario, teléfono y dirección, con validación de cada campo, avisos en rojo y botón para limpiar el formulario.
- **Deslizar para entregar**: cada tarjeta pasa de pendiente (ámbar, con reloj) a entregada (verde, con check).
- **Eliminar entregas** con ventana de confirmación para no borrar nada sin querer.

**📊 Panel de la jornada**
- **Contadores en tiempo real** de entregas totales, pendientes y entregadas, y número de pendientes en la pestaña *Entregas*.
- **"¡Todo entregado!"** al terminar, con opción de **empezar una jornada nueva** (quita de la lista solo lo que ya está entregado y en el servidor).

**🔄 Sin conexión y sincronización**
- **Funciona sin internet**: todo se guarda en SQLite en el móvil.
- **Sincronización automática** con un servidor propio en Python, con reintentos si falla.
- **Estado de envío en cada tarjeta**: *Enviada al servidor* o *Sin enviar al servidor*.
- **Control de versiones** de cada entrega para que un envío antiguo nunca pise a uno nuevo.
- **Aviso en pantalla** cuando el móvil se queda sin red.

**💬 Aviso al cliente**
- **SMS automático** al completar la entrega, pidiendo permiso y confirmando el envío.

**📱 Experiencia de uso**
- No se pierde lo escrito al **girar el móvil** ni al cambiar de pantalla; el botón *atrás* vuelve al formulario.
- Transiciones suaves entre pantallas y teclado preparado para pasar de un campo al siguiente.

## 📱 Capturas

<div align="center">
<table>
  <tr>
    <td align="center"><img src="media/01-nueva-entrega.png" width="200"><br><sub>Registrar una entrega</sub></td>
    <td align="center"><img src="media/02-entrega-guardada.png" width="200"><br><sub>Entrega guardada en el móvil</sub></td>
    <td align="center"><img src="media/03-lista-pendientes.png" width="200"><br><sub>Inicio de la jornada: 5 pendientes</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="media/04-jornada-en-curso.png" width="200"><br><sub>Deslizar para entregar y aviso por SMS</sub></td>
    <td align="center"><img src="media/05-todo-entregado.png" width="200"><br><sub>Jornada completada y sincronizada</sub></td>
    <td align="center"><img src="media/06-nueva-jornada.png" width="200"><br><sub>Empezar una jornada nueva</sub></td>
  </tr>
</table>

<sub>Los teléfonos de las capturas son los números internos del emulador de Android (5554, 5556…), no números reales.</sub>
</div>

## 🛠️ Tecnologías

| App Android | Servidor |
|---|---|
| Kotlin · Jetpack Compose · Material 3 | Python 3 (solo librería estándar) |
| Arquitectura MVVM (ViewModel + StateFlow) | API REST con `http.server` y JSON |
| SQLite (`SQLiteOpenHelper`) | SQLite |
| Corrutinas (`Dispatchers.IO`) · WorkManager | |
| ConnectivityManager · SmsManager | |

API mínima: Android 8.0 (API 26).

## 💡 Conceptos aplicados

| # | Concepto | Dónde está en el código |
|---|---|---|
| 1 | **Ciclo de vida de la Activity** (`onCreate`, `onStart`, `onStop`…) para vigilar la red solo cuando la app se ve | `MainActivity.kt` |
| 2 | **Interfaz declarativa con Jetpack Compose**, una sola Activity y navegación entre dos pantallas | `ui/AppPrincipal.kt`, `ui/screens/` |
| 3 | **Arquitectura MVVM** separada en capas `data`, `domain` y `ui` | todo el proyecto |
| 4 | **Estado reactivo** con `StateFlow` y `collectAsStateWithLifecycle`; estado que sobrevive al giro con `rememberSaveable` | `ui/EntregasViewModel.kt`, `ui/screens/` |
| 5 | **Persistencia local** con SQLite: los datos sobreviven al cerrar la app | `data/BaseDatos.kt` |
| 6 | **Trabajo fuera del hilo principal** con corrutinas y `Dispatchers.IO` | `BaseDatos.kt`, `SyncWorker.kt` |
| 7 | **Sincronización en segundo plano** con WorkManager: solo con red y con reintentos exponenciales | `data/SyncWorker.kt` |
| 8 | **Comunicación HTTP** con el servidor enviando JSON por `POST` | `SyncWorker.kt`, `servidor/servidor.py` |
| 9 | **Control de versiones** para resolver conflictos (*entregada* ≠ *sincronizada*) | `domain/Entrega.kt`, `servidor.py` |
| 10 | **Detección de red** con `ConnectivityManager.NetworkCallback` | `data/VigilanteRed.kt` |
| 11 | **Permisos en tiempo de ejecución** y envío de SMS con `SmsManager` | `ui/AppPrincipal.kt`, `data/EnviadorSms.kt` |
| 12 | **BroadcastReceiver** para confirmar que el SMS ha salido | `data/SmsSentReceiver.kt` |
| 13 | **Servidor REST propio** con validación de datos y respuestas HTTP correctas (200, 400, 404) | `servidor/servidor.py` |

## 🔄 Cómo funciona la sincronización

```
 📱 Guardar entrega ──► SQLite en el móvil (sin sincronizar)
                              │
                     ¿Hay red? ── no ──► WorkManager espera
                              │ sí
                              ▼
               POST /deliveries (JSON) ──► 🖥️ Servidor Python
                              │
              ┌───────────────┴───────────────┐
         responde OK                     falla / sin red
              │                               │
   marcar como sincronizada        reintentar en 10 s, 20 s, 40 s…
```

Al marcar una entrega como entregada, su versión sube (v1 → v2) y se vuelve a enviar. El servidor solo acepta una versión igual o mayor a la que ya tiene.

## ▶️ Cómo probarlo

**1. Servidor** (Python 3, no hay que instalar nada más):

```bash
python servidor/servidor.py
```

Para ver lo que ha recibido: http://localhost:8000/deliveries

**2. App:** abre el proyecto en Android Studio y pulsa *Run*.

- En el **emulador** se conecta sola al servidor de tu ordenador (`10.0.2.2:8000`).
- En un **móvil real** por USB, ejecuta antes `adb reverse tcp:8000 tcp:8000`.
- Para probar los SMS entre dos emuladores, usa como teléfono el número del otro emulador (por ejemplo, `5556`).

La app funciona también **sin el servidor**: las entregas se quedan guardadas en el móvil como "sin enviar".

## 📂 Estructura del proyecto

```
app/src/main/java/com/alba/mobileconnect/
├── MainActivity.kt           única Activity y ciclo de vida
├── domain/
│   └── Entrega.kt            modelo de datos
├── data/
│   ├── BaseDatos.kt          SQLite en el móvil
│   ├── SyncWorker.kt         sincronización (WorkManager + HTTP)
│   ├── VigilanteRed.kt       detecta si hay conexión
│   ├── EnviadorSms.kt        envío del SMS
│   └── SmsSentReceiver.kt    confirmación del SMS
└── ui/
    ├── AppPrincipal.kt       navegación y permisos
    ├── EntregasViewModel.kt  estado de la app
    ├── screens/              Nueva entrega y Entregas
    └── theme/                colores y tipografía
servidor/
└── servidor.py               API REST en Python
```

## 🎓 Contexto académico

Reto 1 de la asignatura **Programación Multimedia y Dispositivos Móviles** · 2.º DAM · Curso 2026/2027 · Calificación: **10**.

---

<div align="center">

Hecho por **Alba Bustamante Blasco** · [LinkedIn](https://www.linkedin.com/in/alba-bustamante-blasco)

</div>
