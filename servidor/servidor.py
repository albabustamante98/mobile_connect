# servidor para el reto 1 (Mobile Connect)
# recibe las entregas del móvil por POST en json y las guarda en servidor_entregas.db
# solo usa cosas que vienen con python, no hay que instalar nada

import json
import sqlite3
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path

PUERTO = 8000

# la base de datos del servidor se crea al lado de este archivo
# (es distinta de la del móvil, mobile_connect.db)
BD = Path(__file__).with_name("servidor_entregas.db")

# los campos que tiene que mandar la app (en inglés)
CAMPOS = ("id", "customer", "phone", "address", "delivered", "version")


def crear_tabla():
    with sqlite3.connect(BD) as con:
        con.execute("""
            CREATE TABLE IF NOT EXISTS deliveries (
                id TEXT PRIMARY KEY,
                customer TEXT NOT NULL,
                phone TEXT NOT NULL,
                address TEXT NOT NULL,
                delivered INTEGER NOT NULL,
                version INTEGER NOT NULL
            )
        """)


def leer_todas():
    with sqlite3.connect(BD) as con:
        filas = con.execute(
            "SELECT id, customer, phone, address, delivered, version FROM deliveries"
        ).fetchall()
    return [
        {
            "id": f[0],
            "customer": f[1],
            "phone": f[2],
            "address": f[3],
            "delivered": bool(f[4]),
            "version": f[5],
        }
        for f in filas
    ]


def guardar(entrega):
    # si la entrega es nueva se inserta
    # si ya existe solo se actualiza si la versión que llega es igual o mayor,
    # así un envío viejo que llegue tarde no pisa a uno más nuevo
    with sqlite3.connect(BD) as con:
        con.execute("""
            INSERT INTO deliveries (id, customer, phone, address, delivered, version)
            VALUES (?, ?, ?, ?, ?, ?)
            ON CONFLICT(id) DO UPDATE SET
                customer = excluded.customer,
                phone = excluded.phone,
                address = excluded.address,
                delivered = excluded.delivered,
                version = excluded.version
            WHERE excluded.version >= deliveries.version
        """, (
            entrega["id"],
            entrega["customer"],
            entrega["phone"],
            entrega["address"],
            1 if entrega["delivered"] else 0,
            entrega["version"],
        ))


def entrega_valida(entrega):
    # comprueba que llegan todos los campos y con el tipo correcto
    if not isinstance(entrega, dict):
        return False
    if any(campo not in entrega for campo in CAMPOS):
        return False
    if not isinstance(entrega["delivered"], bool):
        return False
    if not isinstance(entrega["version"], int) or isinstance(entrega["version"], bool):
        return False
    return all(isinstance(entrega[c], str) for c in ("id", "customer", "phone", "address"))


class Manejador(BaseHTTPRequestHandler):

    # contesta con un json y el código http que toque
    def responder(self, codigo, datos):
        cuerpo = json.dumps(datos, ensure_ascii=False, indent=2).encode("utf-8")
        self.send_response(codigo)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(cuerpo)))
        self.end_headers()
        self.wfile.write(cuerpo)

    # GET /deliveries -> lista de entregas que tiene el servidor (para verlo en el navegador)
    def do_GET(self):
        if self.path != "/deliveries":
            self.responder(404, {"error": "no existe"})
            return
        self.responder(200, leer_todas())

    # POST /deliveries -> el móvil manda una entrega en json
    def do_POST(self):
        if self.path != "/deliveries":
            self.responder(404, {"error": "no existe"})
            return
        try:
            largo = int(self.headers.get("Content-Length", 0))
            entrega = json.loads(self.rfile.read(largo).decode("utf-8"))
        except (ValueError, UnicodeDecodeError):
            self.responder(400, {"error": "json no valido"})
            return

        if not entrega_valida(entrega):
            self.responder(400, {"error": "faltan campos o tipos incorrectos", "campos": list(CAMPOS)})
            return

        guardar(entrega)
        print(f"Entrega procesada: {entrega['id']} (versión recibida: {entrega['version']})")
        self.responder(200, {"status": "ok", "id": entrega["id"], "version": entrega["version"]})


if __name__ == "__main__":
    crear_tabla()
    # 0.0.0.0: escucha en todas las conexiones del ordenador para que llegue el emulador
    # Threading: atiende varias peticiones a la vez (el navegador y la app)
    servidor = ThreadingHTTPServer(("0.0.0.0", PUERTO), Manejador)
    print("Servidor Mobile Connect (PRUEBA) iniciado")
    print(f"Abre en el navegador: http://localhost:{PUERTO}/deliveries")
    print("Para detenerlo, pulsa Ctrl+C")
    try:
        servidor.serve_forever()
    except KeyboardInterrupt:
        print("\nServidor detenido")
        servidor.server_close()
