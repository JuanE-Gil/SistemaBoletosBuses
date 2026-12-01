# SistemaBoletosBuses

> Sistema de venta de boletos de buses — aplicación de consola en **Java 21**, *Taller de Programación*.
> Resuelve la venta duplicada de un mismo asiento. No usa `ArrayList`, base de datos ni interfaz gráfica, y **no tiene roles ni inicio de sesión** (no existe la clase `Vendedor`).

---

## Documentación del proyecto

- **[Prototipo v1](docs/Prototipo%20v1%20sistema%20de%20venta%20de%20boletos%20de%20buses.pdf)** — primera versión funcional mínima: 3 archivos sin paquetes (`Main`, `Viaje`, `Boleto`), matriz de asientos 4×4. Su lista de «qué cambiaría en versiones futuras» ya está implementada en v2.
- **[Prototipo v2](docs/Prototipo%20v2%20—%20Guía%20explicativa%20del%20sistema%20de%20venta%20de%20boletos.pdf)** — guía explicativa del sistema actual: mismos paquetes, clases y reglas que este README.

Los PDF viven en [`docs/`](docs/).

---

## 1. ¿Qué es el sistema?

Versión ampliada del prototipo: consola en Java 21 que separa el código en cinco paquetes y cubre el ciclo completo de una terminal: registrar flota, programar viajes, vender, anular, reprogramar y reportar. Resuelve lo que la v1 dejaba pendiente: separar responsabilidades, validar en dos niveles, controlar equipaje con cobro por sobrepeso y generar reportes. Mantiene la regla central: **un asiento nunca se vende dos veces**.

| Función | Qué permite |
|---|---|
| Registrar bus y viaje | Dar de alta la flota (placa, filas, columnas) y programar viajes con ruta, tarifa, fecha y hora |
| Consultar | Ver viajes, buscarlos por origen, destino y fecha, y ver el mapa de asientos |
| Vender boleto | Registrar al pasajero, el asiento, el equipaje y el pago, y emitir el boleto |
| Anular y reprogramar | Liberar asiento y equipaje, o mover el boleto a otro viaje conservando el pago |
| Reportes | Total de ventas, por ruta y por fecha del viaje |

Los datos viven **solo en memoria**: al iniciar, `cargarDatosDemo` precarga 5 buses (`ABC-123`, `XYZ-789`, `LP-101`, `MNO-456`, `PQR-888`), 6 viajes (`V001`–`V006`) y **9 boletos ya vendidos** (básicos, con sobrepeso y con 2 maletas; total `S/ 845.0`), de modo que consultas y reportes nacen con datos; al salir no se guarda nada. Cada ejecución arranca de cero.

Los pasos siguen el orden natural de una terminal: primero la flota, luego los viajes, después las ventas y los cambios, y al final los reportes.

---

## 2. Estructura del código

```
SistemaBoletosBuses/
├── README.md                    # Este documento
├── docs/                        # Prototipos v1 y v2 (PDF, guías del curso)
├── .idea/                      # Configuración de IntelliJ (SDK 21)
├── out/                        # Artefactos de build (ignorado por git)
└── src/
    ├── app/
    │   ├── Main.java           # Navegación: menú principal, submenús y datos demo
    │   ├── Consultas.java       # Flujos del submenú Consultas (buscar, mapa)
    │   ├── Boletos.java         # Flujos del submenú Boletos (vender, anular, reprogramar)
    │   └── Registro.java        # Flujos del submenú Registro (bus y viaje)
    ├── model/
    │   ├── Ruta.java           # Origen, destino y tarifa
    │   ├── Bus.java            # Placa, mapa de asientos y cupo de equipaje
    │   ├── Asiento.java        # Butaca individual (número + estado)
    │   ├── Viaje.java          # Código, ruta, bus, fecha y hora
    │   ├── Cliente.java        # DNI, nombre, apellido, correo, teléfono
    │   ├── Maleta.java         # Peso y cálculo de sobrepeso
    │   ├── Pago.java           # Monto, medio de pago y fecha de venta
    │   └── Boleto.java         # Emisión: cliente, viaje, asiento, pago, maletas
    ├── service/
    │   ├── GestorVentas.java   # Núcleo: alta de viajes, venta, anulación, reprogramación
    │   └── Reportes.java       # Reportes estáticos: total, por ruta, por fecha
    ├── util/
    │   └── Validador.java      # Validaciones (DNI, correo, fecha, hora, peso) y lectura de entrada
    └── exceptions/
        └── AsientoOcupadoException.java  # Excepción al intentar ocupar un asiento tomado
```

### Paquetes
| Paquete | Analogía (terminal real) | Responsabilidad |
|---|---|---|
| `model` | Los registros de la terminal | Datos y sus invariantes (qué es un viaje, un boleto, una maleta…) |
| `service` | La oficina de operaciones | Lógica de negocio: orquesta modelo + validaciones y lanza excepciones |
| `util` | El control de calidad | Validación de entradas y lectura reintentable desde consola |
| `exceptions` | La alarma | Excepción de dominio específica (`AsientoOcupadoException`) |
| `app` | El boletero en la ventanilla | Presentación: menú, prompts y captura de errores hacia el usuario |

La capa `app` solo conversa con el usuario y delega en `GestorVentas`, que es el único que modifica el modelo; `util` y `exceptions` apoyan a ambas.

---

## 3. Cinco ideas clave

### 3.1 Encapsulamiento: atributos privados
Los atributos de las clases del modelo son privados y se acceden con métodos (`ocuparAsiento()`, `estaLibre()`, `getCodigo()`…). Así los datos se protegen: un asiento solo se ocupa mediante su método, nunca editando la matriz desde afuera. Los atributos de `Viaje` además son `final`: un viaje no cambia tras el alta.

### 3.2 Arreglo de tamaño fijo más un contador
Un arreglo en Java tiene tamaño fijo y no sabe cuántas posiciones están realmente usadas. Por eso `GestorVentas` guarda tres arreglos (`buses[20]`, `viajes[20]`, `boletos[200]`) y un contador para cada uno. Al agregar se escribe `buses[cantidadBuses++] = bus;` (guarda en la posición actual y después suma 1); al recorrer, se llega solo hasta el contador, no hasta el final del arreglo, para no tocar posiciones `null`.

### 3.3 Matriz de asientos
Cada bus tiene una matriz `Asiento[][]` de entre 1 y 40 filas y entre 1 y 6 columnas. Cada `Asiento` guarda su número (`F1C1`, `F1C2`…) y un `boolean` donde `true` es ocupado. El usuario cuenta desde 1 y Java desde 0, por eso las coordenadas se restan en 1 al acceder.

### 3.4 Flota y `copia()`: cada viaje con su propio estado
El bus se registra una sola vez en la flota. Al crear un viaje, `GestorVentas` toma esa ficha y llama a `copia()`, que devuelve un `Bus` nuevo con la misma placa y dimensiones pero con asientos libres y 0 maletas. Si el viaje usara el mismo objeto de la flota, vender un asiento en un viaje lo ocuparía en todos los demás con esa placa.

### 3.5 Referencias: el boleto apunta al viaje
El `Boleto` guarda una referencia al `Viaje`, no una copia. Por eso, al anular, `boleto.getViaje().getBus().liberarAsiento(fila, columna)` libera el asiento en el viaje real que está en el arreglo de `GestorVentas`. Si fuera una copia, el asiento seguiría ocupado.

---

## 4. Las clases del modelo

El paquete `model` guarda los datos y sus reglas básicas. Ninguna clase de `model` pide datos por consola ni imprime menús.

### 4.1 `model.Ruta`
Recorrido con su tarifa. `toString` → `Lima - Arequipa (S/ 80.0)`.

**Atributos:** `origen` · `destino` (String) · `tarifa` (double)

| Método | Función |
|---|---|
| `Ruta(origen, destino, tarifa)` | Crea la ruta |
| `getOrigen() / getDestino() / getTarifa()` | Accesores |
| `toString()` | Formo para mostrar en listados y boletos |

### 4.2 `model.Bus`
Un bus por viaje: matriz de asientos + contador de maletas.

**Atributos:** `MAX_MALETAS` (`static final` = 20) · `placa` (String) · `asientos` (matriz `Asiento[][]`) · `maletasCargadas` (int, inicia 0)

| Método | Función |
|---|---|
| `Bus(placa, filas, columnas)` | Crea la matriz de asientos (`F1C1`, `F1C2`…). **Valida dimensiones**: filas 1–40, columnas 1–6 (si no, `IllegalArgumentException`) |
| `copia()` | Instancia **nueva** con la misma placa/dimensiones pero estado limpio: cada viaje tiene su propio mapa de asientos y su propio cupo de equipaje |
| `existe(fila, columna)` | ¿La coordenada está dentro del rango? (base 1) |
| `asientoLibre(fila, columna)` | Consulta el estado de la butaca |
| `ocuparAsiento / liberarAsiento(fila, columna)` | Cambia el estado de la butaca |
| `maletasDisponibles()` | `MAX_MALETAS − maletasCargadas` |
| `cargarMaleta() / descargarMaleta()` | Incrementa/decrementa el contador de equipaje |
| `contarAsientosLibres()` | Libres totales (se muestra en cada viaje) |
| `mostrarMapaAsientos()` | Plano compartido por Consultas, venta y reprogramación: cabecera `C1…Cn`, etiquetas de fila `F1…Fn`, `[ ]` libre / `[X]` ocupado, leyenda y total de libres |
| `getFilas() / getColumnas()` | Dimensiones del bus (para cabeceras y mensajes de rango) |

### 4.3 `model.Asiento`
Butaca individual.

**Atributos:** `numeroAsiento` (String) · `estado` (boolean, `true` = ocupado)

| Método | Función |
|---|---|
| `Asiento(numeroAsiento)` | Crea libre (`estado = false`) |
| `ocupar() / liberar()` | Cambia el estado |
| `estaLibre()` | `!estado` |
| `getNumeroAsiento() / getEstado()` | Accesores |

### 4.4 `model.Viaje`
Salida programada. `toString` → `V001 | Lima - Arequipa (S/ 80.0) | 15/11/2026 20:00 | Libres: 19`.

**Atributos** (todos `final`, inmutables tras el alta): `codigo` · `ruta` · `bus` · `fecha` · `hora` (String)

| Método | Función |
|---|---|
| `Viaje(codigo, ruta, bus, fecha, hora)` | Crea el viaje (fecha `dd/MM/yyyy`, hora `HH:mm`) |
| `getCodigo() / getRuta() / getBus() / getFecha() / getHora()` | Accesores (el código busca sin distinguir mayúsculas) |
| `mapaAsientos()` | Cabecera `--- MAPA DE ASIENTOS · V001 · Bus ABC-123 (5 filas x 4 columnas) ---` + el plano de `Bus` (una sola función de render para los tres flujos) |

### 4.5 `model.Cliente`
**Atributos:** `dni` · `nombre` · `apellido` · `correo` · `telefono` (String)

| Método | Función |
|---|---|
| `Cliente(dni, nombre, apellido, correo, telefono)` | Registra al pasajero |
| `getDni() / getNombre() / getApellido() / getCorreo() / getTelefono()` | Accesores |
| `toString()` | `Apellido, Nombre | DNI | correo | teléfono` |

### 4.6 `model.Maleta`
**Atributos:** `LIMITE_KG` (`static final` = 25) · `TARIFA_SOBREPESO` (`static final` = 5.0, S/ por kg excedido) · `peso` · `sobrepeso` (double)

| Método | Función |
|---|---|
| `Maleta(peso)` | Calcula el sobrepeso en el constructor: `peso > 25 ? (peso − 25) × 5 : 0` |
| `getPeso() / getSobrepeso()` | Accesores |
| `toString()` | `30.0 kg (sobrepeso: S/ 25.0)` |

### 4.7 `model.Pago`
**Atributos:** `monto` (double) · `medioPago` · `fecha` (String, fecha de venta `dd/MM/yyyy`)

| Método | Función |
|---|---|
| `Pago(monto, medioPago, fecha)` | Monto = tarifa + sobrepesos; `fecha` = fecha de venta (`dd/MM/yyyy`) |
| `getMonto() / getMedioPago() / getFecha()` | Accesores |
| `toString()` | `S/ 105.0 (EFECTIVO) 18/11/2026` |

### 4.8 `model.Boleto`
Emisión de un pasaje. Su impresión vive en `Reportes.boleta()` (formato con `=`); el `toString()` queda como ficha técnica y **no cambió**. El título lleva `[ANULADO]` si está anulado.

**Atributos:** `codigo` · `cliente` · `pago` · `maletas` (`final`) · `viaje` · `fila` · `columna` (los tres últimos mutables por reprogramación) · `activo` (boolean, `true` por defecto)

| Método | Función |
|---|---|
| `Boleto(codigo, cliente, viaje, fila, columna, pago, maletas)` | Crea el boleto (activo por defecto) |
| `getCodigo() / getCliente() / getViaje() / getFila() / getColumna() / getPago() / getMaletas()` | Accesores |
| `isActivo() / setActivo(boolean)` | Estado de anulación |
| `reprogramar(nuevoViaje, nuevaFila, nuevaColumna)` | Mueve el boleto a otro viaje/asiento (**el pago no se recalcula**) |
| `toString()` | Ficha completa: cliente, ruta, asiento, equipaje, pago |

## 5. Servicio y utilidades

### 5.1 `service.GestorVentas` — núcleo del sistema
Arreglos fijos con su contador de llenado.

**Atributos:** `buses[20]` · `viajes[20]` · `boletos[200]` (arreglos) · `cantidadBuses` · `cantidadViajes` · `cantidadBoletos` (int)

| Método | Función y validaciones (en orden) |
|---|---|
| `agregarBus(placa, filas, columnas)` | Alta en la flota. Rechaza **placa vacía**, **placa duplicada** (sin distinguir mayúsculas) y **capacidad llena**; las dimensiones las valida el constructor de `Bus` |
| `buscarBus(placa)` | Busca en la flota por placa (case-insensitive); `null` si no existe |
| `agregarViaje(código, ruta, placa, fecha, hora)` | Alta de viaje **referenciando un bus de la flota**: rechaza código duplicado, **placa no registrada** y capacidad llena. Crea el viaje con `plantilla.copia()` — cada viaje tiene su estado de asientos/equipaje propio — y devuelve el `Viaje` |
| `buscarViaje(código)` | **Sobrecarga 1:** exacto por código, sin distinguir mayúsculas; `null` si no existe |
| `buscarViaje(origen, destino)` | **Sobrecarga 2:** por ruta completa, sin fecha |
| `buscarViaje(origen, destino, fecha)` | **Sobrecarga 3:** añade fecha exacta; base de las otras dos |
| `venderBoleto(codViaje, cliente, fila, col, medioPago, maletas)` | Valida: viaje existe → asiento en rango → asiento libre → **0–2 maletas** → pesos > 0 → cupo de equipaje → capacidad de boletos. Después: calcula monto (tarifa + sobrepesos), crea `Pago` con la fecha de hoy, **ocupa el asiento**, carga las maletas y emite el código `B0001`, `B0002`… (nunca se reutilizan) |
| `venderBoleto(..., fechaVenta)` | **Sobrecarga** con fecha de venta explícita (`dd/MM/yyyy`): la usa `cargarDatosDemo` para precargar boletos con fecha distinta a la de hoy; la otra delega aquí con `LocalDate.now()` |
| `reprogramarBoleto(codBoleto, codNuevoViaje, fila, col)` | Valida: boleto activo → viaje destino existe → asiento destino libre → cupo de equipaje **solo si el bus es distinto** (si es el mismo bus, el equipaje no cambia: neto 0). Transfiere asiento y maletas entre buses y actualiza el boleto |
| `anularBoleto(código)` | Solo boletos activos: libera el asiento, descarga las maletas y marca `activo = false`; **devuelve el `Boleto`** (`null` si no existe o ya estaba anulado) para que la app informe el asiento liberado |
| `buscarBoletoActivo(código)` | **Público**: busca por código (sin distinguir mayúsculas) entre los activos; lo usa la capa `app` para validar el boleto **antes** de pedir los demás datos |
| `listarViajes()` | Texto con todos los viajes |
| `getBoletos()` | **Copia** del arreglo de boletos (los reportes no pueden alterar el estado) |

### 5.2 `service.Reportes` — métodos estáticos
Todos trabajan sobre una copia y **solo cuentan boletos activos**.

| Método | Función |
|---|---|
| `boleta(Boleto)` | Ficha impresa del boleto (título `=== BOLETO B0001 ===`, pasajero, contacto, viaje, salida, asiento `F2C3`, equipaje, total); la usan la venta y la reprogramación |
| `total(Boleto[])` | `=== REPORTE DE VENTAS (TOTAL) ===` + boletos vendidos + total recaudado (cierre de caja) |
| `porRuta(Boleto[])` | `=== VENTAS POR RUTA ===` + filas alineadas `origen - destino  N boletos  S/ X` (singular/plural correcto) |
| `porFecha(Boleto[])` | `=== VENTAS POR FECHA ===` + filas por **fecha del viaje**: cantidad y monto |

### 5.3 `util.Validador`
| Método | Función |
|---|---|
| `validarDni(dni)` | Exactamente 8 dígitos |
| `validarCorreo(correo)` | Formato `algo@dominio.tld` |
| `validarFecha(fecha)` | `dd/MM/yyyy` **real** (rechaza `99/99/9999`, `31/02/2026`… usa `ResolverStyle.STRICT`) |
| `validarHora(hora)` | `HH:mm` estricto (`00:00`–`23:59`) |
| `validarPeso(peso)` | Finito y > 0 (rechaza `Infinity`/`NaN`) |
| `leerEntero(sc, mensaje)` | Lee un entero **reintentando** hasta recibir uno válido |
| `leerDecimal(sc, mensaje)` | Lee un decimal **reintentando** hasta recibir uno válido |

### 5.4 `exceptions.AsientoOcupadoException`
`RuntimeException` con mensaje: se lanza desde `GestorVentas` cuando el asiento ya está ocupado (venta o reprogramación) y la capturan `Boletos`/`Registro` para mostrar el error sin caer el programa.

## 6. La capa app: menú y submenús

`Main` solo navega: crea el `GestorVentas`, carga los datos demo y corre el menú con `do-while` y `switch`. Cada categoría tiene su submenú y su clase; en todos, `0. Volver` regresa al menú principal.

### 6.1 `app.Main` — solo navegación
| Método | Función |
|---|---|
| `main(args)` | Crea `GestorVentas`, carga datos demo y corre el bucle del menú principal (4 categorías) |
| `mostrarMenu()` | Imprime las 4 categorías con borde `=`, título centrado y etiquetas alineadas (`1.       Consultas`) |
| `submenu(sc, título, opciones...)` | Helper compartido de los 5 menús: mismo formato centrado (ancho 40, ASCII puro) con `0. Volver` al pie; devuelve la opción leída y **borra la consola (`cls`)** antes de salir, para que cada acción parta de pantalla limpia |
| `limpiar()` | Ejecuta `cmd /c cls` y **espera** a que termine (si no, el menú se dibujaría antes de borrar) |
| `submenuConsultas / submenuBoletos / submenuRegistro / submenuReportes(sc, g)` | Usan el helper y despachan en un `switch` a la clase de la categoría; **vuelven a mostrarse** hasta que se pide `0. Volver` |
| `cargarDatosDemo(g)` | Precarga la flota (5 buses), los viajes `V001`–`V006` y **9 boletos de prueba** con fecha de venta explícita (básicos, con sobrepeso y con 2 maletas) para nacer con datos en memoria |

### 6.2 `app.Consultas` — flujos del submenú Consultas
| Método | Función |
|---|---|
| `buscar(sc, g)` | Consultas→2: pide origen/destino/fecha y usa la sobrecarga que corresponda |
| `verMapa(sc, g)` | Consultas→3: plano del bus del viaje indicado |

### 6.3 `app.Boletos` — flujos del submenú Boletos
**Atributos:** `MEDIOS_DE_PAGO` (`static final` = {EFECTIVO, TARJETA, YAPE})

| Método | Función |
|---|---|
| `vender(sc, g)` | Boletos→1: valida el viaje **al instante**, pide cliente (DNI/correo validados), **imprime el mapa** y pide el asiento como código `F2C3` con validación inmediata, luego equipaje y pago; emite la boleta con `Reportes.boleta()` |
| `pedirAsiento(sc, bus)` | Bucle `Asiento (ej. F2C3): ` — valida formato `F<entero>C<entero>`, rango del bus y libertad **en el momento**, con reintento hasta acertar; confirma `Asiento F2C3 confirmado (libre).` |
| `pedirMaletas(sc, g, cod)` | Pregunta `¿Tiene maletas? (sí/no)`: si dice no, va **sin equipaje**; si dice sí, pide la 1.ª y ofrece la adicional **solo si** pesa ≤ 25 kg y el bus tiene cupo para 2 |
| `leerPeso(sc, mensaje)` | Pide peso validando con `validarPeso` (reintenta) |
| `anular(sc, g)` | Boletos→2: informa `Boleto B0001 anulado · asiento F2C3 liberado.` |
| `reprogramar(sc, g)` | Boletos→3: valida boleto y viaje destino **al instante**, imprime el mapa del destino y pide `F2C3` con validación inmediata; captura excepciones |
| `elegirMedioPago(sc)` | 1. EFECTIVO · 2. TARJETA · 3. YAPE (reintenta fuera de rango) |

### 6.4 `app.Registro` — flujos del submenú Registro
| Método | Función |
|---|---|
| `registrarBus(sc, g)` | Registro→1: placa (no vacía, no duplicada) + filas/columnas (ver §7.8) |
| `registrarViaje(sc, g)` | Registro→2: alta de viaje con todas las validaciones; **pide la placa de un bus ya registrado** (ver §7.9) |

### 6.5 Menú principal y submenús

Menú principal (consola) — **4 categorías con submenús propios**; título centrado, etiquetas alineadas y `cls` tras cada selección:

```
========================================
      SISTEMA DE VENTA DE BOLETOS
========================================
1.       Consultas
2.       Boletos
3.       Registro
4.       Reportes
----------------------------------------
0.       Salir
========================================
Opción: _
```

Cada submenú usa el mismo formato (ancho 40):

```
========================================
               BOLETOS
========================================
1.       Vender boleto
2.       Anular boleto
3.       Reprogramar boleto
----------------------------------------
0.       Volver
========================================
Opción: _
```

Una opción fuera de rango o no numérica muestra un mensaje y vuelve a pedir. El helper `submenu(...)` dibuja el bloque con `centrar()`/`linea()` (ASCII puro, sin caracteres especiales) y devuelve la opción leída; **al elegir una opción se limpia la consola** para que la acción quede visible sin el historial anterior. Cada submenú se vuelve a mostrar tras cada acción (`do-while`), hasta que se pide `0. Volver`.

---

## 7. Operaciones — flujo de cada opción

### 7.1 Consultas → Ver viajes (1)
Lista todos los viajes con tarifa, fecha/hora y asientos libres. Sin entradas.

### 7.2 Consultas → Buscar viajes (2) — sobrecarga de parámetros
1. Pide **origen**, **destino** y **fecha** (vacío = cualquier fecha).
2. Si hay fecha → `buscarViaje(origen, destino, fecha)`; si no → `buscarViaje(origen, destino)`.
3. Muestra resultados o `No se encontraron viajes.`

### 7.3 Consultas → Ver mapa de asientos (3)
Pide el código del viaje y muestra el plano con cabecera y contexto: cabecera de columnas `C1…Cn`, etiquetas de fila `F1…Fn`, `[ ]` libre, `[X]` ocupado, leyenda y `Libres: 19 de 20`. El mismo render se imprime en la venta y en la reprogramación (una sola función de render compartida).

### 7.4 Boletos → Vender boleto (1) — flujo completo
1. **Código de viaje** → se valida **al instante** (`Viaje no encontrado.` sin pedir el DNI).
2. **DNI** → 8 dígitos (rechaza antes de seguir).
3. **Nombre, apellido** → libres.
4. **Correo** → `validarCorreo` (rechaza antes de seguir).
5. **Teléfono** → libre.
6. **Mapa** → se imprime el plano del viaje (`Viaje.mapaAsientos()`) antes de elegir.
7. **Asiento** → un solo campo `Asiento (ej. F2C3): ` con el código del mapa; formato, rango y libertad se validan **en el momento** y repite hasta acertar (`Asiento F2C3 confirmado (libre).`).
8. **Maletas** (ver §7.10): opcionales; adicional solo si califica.
9. **Medio de pago** → 1/2/3.
10. `GestorVentas.venderBoleto` valida todo de nuevo y emite la boleta con `Reportes.boleta()`; los errores se muestran como `No se pudo vender: …` sin caer el programa.

### 7.5 Boletos → Anular boleto (2)
Pide el código; si existe y está activo: libera asiento + maletas y responde `Boleto B0001 anulado · asiento F2C3 liberado.` (el `Boleto` devuelto por `GestorVentas` permite informar el asiento). `Boleto no encontrado o ya anulado.` en caso contrario (doble anulación rechazada).

### 7.6 Boletos → Reprogramar boleto (3)
1. Código del boleto (si no está activo: aviso inmediato) y código del viaje destino (si no existe: `Viaje no encontrado.` al instante).
2. Muestra el mapa del viaje destino y pide el asiento como código `F2C3` con validación inmediata (formato, rango, libertad).
3. Valida asiento libre y cupo de equipaje del bus destino (solo si el bus cambia).
4. Transfiere asiento y maletas; el **pago se conserva** tal cual; imprime la boleta reprogramada con `Reportes.boleta()`.

### 7.7 Reportes (1, 2, 3)
| Submenú Reportes | Salida |
|---|---|
| 1 · Total | `=== REPORTE DE VENTAS (TOTAL) ===` + `Boletos vendidos: N` + `Total recaudado: S/ X` |
| 2 · Por ruta | `=== VENTAS POR RUTA ===` + filas alineadas `Lima - Arequipa      2 boletos  S/ 160.0` |
| 3 · Por fecha | `=== VENTAS POR FECHA ===` + filas `15/11/2026           1 boleto  S/ 80.0` (agrupa por **fecha del viaje**) |

Los tres ignoran boletos anulados.

### 7.8 Registro → Registrar bus (1)
1. **Placa** → no vacía, no duplicada en la flota (case-insensitive; rechaza al instante si ya existe).
2. **Filas** → entero; el constructor de `Bus` valida **1–40**.
3. **Columnas** → entero; valida **1–6**.
4. Éxito: `Bus registrado: PL-05 (12 filas x 4 columnas)`; si no: `No se pudo registrar: …`.

### 7.9 Registro → Registrar viaje (2)
1. **Código** → no vacío y **único** (rechaza al instante si ya existe).
2. **Origen y destino** → no vacíos.
3. **Tarifa** → decimal > 0 y finito (reintenta: `0`, `-5`, `Infinity`…).
4. **Fecha** → `dd/MM/yyyy` real, estricta (reintenta: `99/99/9999`, `31/02/2026`…).
5. **Hora** → `HH:mm` estricto (reintenta: `25:99`, `8:30`…).
6. **Placa** → debe existir en la flota; si no: `No existe ese bus. Regístrelo primero (menú Registro).` **No pide filas/columnas**: el viaje hereda la ficha del bus registrado y crea su propio estado con `copia()`.
7. Si todo está bien: `Viaje registrado:` con el viaje nuevo; si no: `No se pudo registrar: …`.

> El alta valida en dos niveles: los prompts cortos en la capa de `app` (`Registro`, buena experiencia) y las reglas duras en `GestorVentas`/`Bus` (garantía del estado, válida para cualquier futuro llamador): solo `GestorVentas` instancia los `Bus` de los viajes, siempre desde la flota.

### 7.10 Venta con equipaje — detalle (Boletos → 1)
```
¿Tiene maletas? (sí/no)
  ├─ no  → sin equipaje: 0 maletas, el total es solo la tarifa
  └─ sí  → peso maleta 1 (siempre)
       ├─ > 25 kg  → SIN maleta adicional (sobrepeso se cobra igual)
       └─ ≤ 25 kg  → ¿adicionar? (sí/no)
            ├─ el bus debe tener cupo para 2  → si no: "Sin disponibilidad para maleta adicional."
            └─ peso 2 → se cobra su sobrepeso si lo tiene
```

La venta **sin maleta es válida** (`venderBoleto` acepta 0–2): la boleta muestra `Equipaje : sin equipaje` y el monto es la tarifa pura.

---

## 8. Ejemplo de ejecución paso a paso

Ejemplo: menú `2` (Boletos) → `1` (Vender boleto):

| Dato | Valor |
|---|---|
| Código de viaje | `V001` |
| DNI | `71234567` |
| Nombre y apellido | Ana Torres |
| Correo y teléfono | `ana@mail.com` · `987654321` |
| Asiento | `F2C3` (con el mapa a la vista) |
| ¿Tiene maletas? | sí → 30 kg (no se ofrece adicional) |
| Medio de pago | 1 · EFECTIVO |

Resultado — se emite el boleto `B0010` (los nueve primeros vienen precargados en `cargarDatosDemo`):

```
=========== BOLETO B0010 ===========
Pasajero : Torres, Ana   (DNI 71234567)
Contacto : ana@mail.com  ·  987654321
Viaje    : V001  ·  Lima - Arequipa (S/ 80.0)
Salida   : 15/11/2026  20:00
Asiento  : F2C3  (fila 2, columna 3)
Equipaje : 1 maleta 30.0 kg  (sobrepeso: S/ 25.0)
Total    : S/ 105.0  ·  EFECTIVO  ·  01/12/2026
====================================
```

Antes de pedir el asiento se imprime el mapa del viaje (bus de 5 filas × 4 columnas; `F1C1` está ocupado por el precargado `B0001`):

```
--- MAPA DE ASIENTOS · V001 · Bus ABC-123 (5 filas x 4 columnas) ---
      C1    C2    C3    C4
F1    [X]   [ ]   [ ]   [ ]
F2    [ ]   [ ]   [ ]   [ ]
F3    [ ]   [ ]   [ ]   [ ]
F4    [ ]   [ ]   [ ]   [ ]
F5    [ ]   [ ]   [ ]   [ ]
Leyenda: [ ] libre   [X] ocupado     Libres: 19 de 20
```

Si se intenta vender otra vez `F2C3`, el sistema responde **al momento** `El asiento F2C3 está ocupado. Intente de nuevo.` y repite el pedido sin crear ningún boleto. En Reportes → Reporte de ventas (los 9 precargados + este): `Boletos vendidos: 10` y `Total recaudado: S/ 950.0`.

El monto es la tarifa más los sobrepesos: con una maleta de 30 kg, `S/ 80 + S/ 25 = S/ 105`.

---

## 9. Errores que el sistema previene

| Situación | Cómo se previene |
|---|---|
| El usuario escribe letras donde va un número | `leerEntero` y `leerDecimal` reintentan con `try-catch` |
| Opción de menú fuera de rango o no numérica | Mensaje y reintento en cada submenú |
| DNI con letras o longitud incorrecta | `validarDni`: exactamente 8 dígitos |
| Correo sin formato válido | `validarCorreo` rechaza antes de seguir |
| Código de viaje que no existe | Se valida **al primer paso** de venta/reprogramación (`Viaje no encontrado.`) sin pedir los demás datos |
| Asiento mal escrito, fuera del bus u ocupado | `pedirAsiento` valida formato `F2C3`, rango y libertad **en el momento**, con reintento; `existe(fila, columna)` protege el acceso a la matriz |
| Vender el mismo asiento dos veces | `asientoLibre` y `AsientoOcupadoException` |
| Más de 2 maletas por boleto o 20 por bus | Cupo verificado en `venderBoleto` y en `reprogramarBoleto` |
| Peso `0`, negativo o `Infinity` | `validarPeso`: finito y mayor que 0 |
| Placa o código de viaje duplicado | `agregarBus` y `agregarViaje` rechazan al instante |
| Dimensiones de bus fuera de 1–40 × 1–6 | El constructor de `Bus` lanza `IllegalArgumentException` |
| Viaje con una placa no registrada | `agregarViaje` exige un bus de la flota |
| Tarifa `0`, `-5` o `Infinity` | Tarifa decimal mayor que 0 y finita |
| Fecha u hora imposibles (`31/02/2026`, `25:99`) | `validarFecha` y `validarHora` estrictas |
| Anular un boleto inexistente o ya anulado | Se busca por código y se exige `isActivo()` |
| Flota, viajes o boletos llenos | Se valida la capacidad antes de agregar (el 21.º se rechaza) |

---

## 10. Reglas de negocio

| Tema | Regla |
|---|---|
| **Equipaje** | **Opcional**: la venta puede ir sin maletas (0–2 por boleto); límite **25 kg por maleta** y excedente cobra **S/ 5 por kg** |
| **Maleta adicional** | Solo si la primera pesa **≤ 25 kg** y el bus tiene **cupo para 2** («según la disponibilidad») |
| **Cupo de equipaje** | Máx. **2 maletas por boleto** y **20 maletas por bus** (`Bus.MAX_MALETAS`) |
| **Asientos** | Matriz 1-based; el usuario escribe el código del mapa `F2C3` y formato, rango y libertad se validan **al instante**; anulación libera |
| **Reprogramación** | Conserva el pago; el chequeo de cupo solo aplica si el bus cambia (mismo bus = neto 0) |
| **Anulación** | Solo boletos activos; libera asiento y equipaje; marca `[ANULADO]` |
| **Códigos** | Viaje: el dado en el alta (único). Boleto: `B0001`, `B0002`… correlativo, **nunca reutilizado** |
| **Reportes** | Solo boletos activos; por ruta, por fecha del viaje, y total |
| **Capacidades** | Flota de **20 buses** (placa única) · 20 viajes · 200 boletos · buses de 1–40 filas × 1–6 columnas |
| **Flota vs viaje** | El bus se registra **una vez** (placa, filas, columnas); cada viaje referencia esa ficha y crea su **propio estado** de asientos/equipaje con `copia()` — dos viajes con la misma placa no se afectan entre sí |
| **Búsqueda** | Sobrecarga `buscarViaje(código)` / `(origen, destino)` / `(origen, destino, fecha)`, sin distinguir mayúsculas |
| **Validaciones** | DNI 8 dígitos · correo con formato · fecha real estricta · hora estricta · peso finito > 0 |

---

## 11. Verificación (baterías ejecutadas)

Compilación limpia con `javac --release 21` y pruebas por script (entradas piped a `app.Main`):

1. **Fuzz de entradas inválidas** — menú, DNI, correo, pesos, coordenadas: todo rechazado con reintento, sin excepciones.
2. **Invariantes de estado** — doble anulación, reprogramar boleto anulado/inexistente/mismo asiento.
3. **Cupo de 20 maletas** — 10 boletos × 2 maletas: venta rechazada al llenar; reprogramación a bus lleno rechazada; mismo bus con cupo lleno permitido (neto 0).
4. **Registro de flota** — alta correcta; rechazos: placa duplicada (`ABC-123` y `abc-123`), placa vacía, dimensiones `0/41/7/-3`; flota llena (20 → 21.º rechazado).
5. **Registrar viaje** — alta correcta por placa; rechazos: código duplicado, código/origen vacíos, tarifa `0/-5/Infinity`, fecha inexistente, hora inválida, **placa no registrada** (y flujo de recuperación: registrar la placa y reintentar).
6. **Capacidad de viajes** — 18 altas seguidas (total 20) y rechazo del 21.º.
7. **Reporte por fecha** — 3 fechas, anulación (fila desaparece), reprogramación (fila migra de fecha), totales cuadrados con `total` y `porRuta`.
8. **Regresión de equipaje** — sobrepeso fraccional (25.5 kg → S/ 2.5) y extremos (30 kg → S/ 25 → boleto S/ 105).
9. **Menú por categorías** — navegación completa por los 4 submenús (consultas, boletos, reportes) con `0. Volver`, opciones inválidas y no numéricas reintentadas.
10. **Aislamiento de estado** — dos viajes con la **misma placa**: vendido un asiento en el primero, el mapa del segundo queda **libre** (prueba de `copia()`).
11. **Refactor `app/`** — tras extraer `Consultas`/`Boletos`/`Registro` de `Main` (377 → 152 líneas), las baterías 4, 5, 9 y 10 se re-ejecutaron con **los mismos guiones**: salida idéntica, sin excepciones (cero cambio de comportamiento).
12. **Mejora visual** — mapa con cabecera/etiquetas `F1C1`/leyenda en Consultas, venta y reprogramación; entrada `F2C3` con reintentos (formato malo, fuera de rango, ocupado); validación temprana de viaje/boleto inexistente; boleta formateada; reportes con cabeceras y singular/plural; aislamiento `copia()` y venta con 2 maletas (8/8 OK).
13. **Menú y limpieza** — menú principal + 4 submenús con etiquetas alineadas, `cls` tras cada selección, opción no numérica reintentada; navegación completa sin excepciones.
14. **Datos de prueba** — arranque con 5 buses, 6 viajes y 9 boletos (`S/ 845.0`); reportes cuadrados; anular un precargado descuenta del total; registro de viaje nuevo `V007` y rechazo de duplicado.
15. **Maleta opcional** — venta sin equipaje (`Equipaje : sin equipaje`, total = tarifa), con 1 y con 2 maletas; anulación de boleto sin maletas sin excepción (5/5 OK).

---

## 12. Flujo de desarrollo (git)

- `master`: estado estable del proyecto.
- Ramas `feature/…` (casos de uso) y `refactor/…` (refactors) para cada cambio; se fusionan a `master` con **fast-forward** tras pasar las pruebas.
- Commits en español, descriptivos del caso de uso.
- Historial: `13bb3a0` refactor base → `6e79cd1` reportes → `13099fd` equipaje → `c34b907` fixes de pruebas → `e29a0c2` registrar viaje + reporte por fecha → `2226747` guía → `b7c8699` submenús + flota → `7f15f09` guía de flota (fusionado a `master`) → `4d3f385` modulariza `Main` en `app/Consultas|Boletos|Registro` → `6762900` guía modular → `6dd5819` batería de regresión → `a2a3eb9` atributos → `fb57a2e` `.gitignore` → `6743001` informe → `README.md` → `83163bb` PDFs del prototipo + README por secciones → `d9bf026` mejora visual (mapa `F1C1`, asiento `F2C3`, boleta en `Reportes`) → `2637d26`/`29eb0ca` menú con etiquetas alineadas y `cls` + datos de prueba → `dcc6fb3` maleta opcional.
  - *Historial reescrito con `git filter-repo` para eliminar `TALLER PROGRAMACION.md` por completo (también de los commits antiguos); los hashes previos a `13099fd` no cambiaron.*
  - Los últimos cinco commits llegaron a `master` desde `feature/mejora-visual` (fast-forward).

---

## 13. Límites de diseño conocidos

1. **Solapamiento:** la flota impide placas inconsistentes, pero **no se valida** que el mismo bus tenga dos viajes en la misma fecha/hora.
2. **Pago:** no se recalcula al reprogramar; se conserva el monto original.
3. **Persistencia:** los datos no sobreviven entre ejecuciones (solo en memoria).

---

## 14. Preguntas de práctica para la sustentación

1. ¿Por qué se separó el código en paquetes? Para que cada clase tenga una sola responsabilidad: `app` conversa con el usuario, `service` aplica las reglas, `model` guarda los datos, `util` valida y `exceptions` avisa errores propios.
2. ¿Para qué sirven los contadores `cantidadBuses`, `cantidadViajes` y `cantidadBoletos`? Un arreglo tiene tamaño fijo y no sabe cuántas posiciones están usadas. El contador indica cuántos elementos hay y cuál es la siguiente posición libre.
3. ¿Por qué se usa `fila - 1` y `columna - 1` al acceder a la matriz? Porque el usuario cuenta desde 1 y los arreglos empiezan en 0.
4. ¿Para qué sirve `copia()` en `Bus`? Para que cada viaje tenga su propio estado de asientos y equipaje. Sin ella, dos viajes con la misma placa compartirían los asientos ocupados.
5. ¿Cómo se evita vender dos veces el mismo asiento? Antes de ocupar, `venderBoleto` verifica que el asiento esté libre; si no lo está, lanza `AsientoOcupadoException` y no se crea el boleto.
6. ¿Qué pasa si el usuario escribe una letra donde se pide un número? `Integer.parseInt` lanza `NumberFormatException`; el catch la atrapa, muestra un aviso y se vuelve a pedir el dato.
7. ¿Cuándo se ofrece una maleta adicional? Solo si la primera pesa 25 kg o menos y el bus tiene cupo para dos maletas. El sobrepeso se cobra a S/ 5 por kg excedido.
8. ¿Qué es la sobrecarga de `buscarViaje`? Tres métodos con el mismo nombre y distintos parámetros: por código, por origen y destino, o por origen, destino y fecha.
9. ¿Por qué `getBoletos()` devuelve una copia? Para que los reportes puedan recorrer los boletos sin poder alterar el estado del sistema.
10. ¿Qué pasaría si `Boleto` guardara una copia del viaje en vez de una referencia? Al anular, se liberaría el asiento en la copia y no en el viaje real, así que el asiento seguiría ocupado.

---

## 15. Glosario

| Término | Significado |
|---|---|
| Arreglo | Estructura de tamaño fijo que guarda varios valores del mismo tipo |
| Matriz | Arreglo de dos dimensiones, con filas y columnas |
| Contador | Variable que indica cuántas posiciones de un arreglo están en uso |
| Encapsulamiento | Ocultar los atributos de una clase y acceder a ellos solo mediante métodos |
| Constructor | Método especial que crea e inicializa un objeto |
| Constante (`static final`) | Valor que no cambia y pertenece a la clase, como `LIMITE_KG` |
| Referencia | Dirección que apunta a un objeto; dos variables pueden apuntar al mismo objeto |
| Copia | Objeto nuevo con los mismos datos iniciales pero independiente del original, como `Bus.copia()` |
| Sobrecarga | Varios métodos con el mismo nombre y distintos parámetros, como `buscarViaje` |
| Método estático | Método de la clase que se usa sin crear un objeto, como los de `Reportes` |
| Excepción | Error en tiempo de ejecución que se puede atrapar con `try-catch` |
| Excepción propia | Clase creada para un error del dominio, como `AsientoOcupadoException` |
| `toString()` | Método que define cómo se muestra un objeto como texto |
| Búsqueda lineal | Recorrer un arreglo elemento por elemento hasta encontrar el buscado |
| Sobrepeso | Kilos por encima de 25 kg en una maleta, cobrados a S/ 5 por kg |
| Flota | Conjunto de buses registrados, cada uno con placa única |
