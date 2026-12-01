# Diagrama de Clases del Sistema - Jaguar Retail System

## 1. Introducción y contexto del modelo

Este documento describe el Diagrama de Clases del Jaguar Retail System tal como quedó implementado en el código (paquete raíz `com.jaguar`, Java con Spring Boot y Maven): 14 paquetes y unas 70 clases, interfaces y tipos auxiliares. Reemplaza al modelo de análisis inicial, que era más abstracto.

El sistema sigue una arquitectura MVC web: la Vista son plantillas HTML (Thymeleaf) y scripts JavaScript; el Controlador son los controladores Spring (de pantallas y de API JSON); el Modelo reúne entidades, dominio, servicios, acceso a datos, seguridad y sesión. `Aplicacion` es el punto de arranque (Main). Cada clase se detalla con su visibilidad (`+` público, `-` privado, `#` protegido, `~` de paquete), tipos de datos y responsabilidades.

## 2. Estructura de paquetes

Los 14 paquetes se agrupan en las capas MVC así:

| Capa | Paquete | Clases | Responsabilidad |
| :--- | :--- | :--- | :--- |
| **Main** | `com.jaguar` | `Aplicacion` | Arranque de Spring Boot y validación de variables de entorno |
| **Vista** | `templates` y `static` | 8 pantallas y fragmento | Pantallas HTML, scripts y estilos |
| **Controlador** | `com.jaguar.controller` | `EnrutadorWeb`, `InicioController`, `LoginController`, `PosPantallaController`, `TicketController`, `CuentasPorCobrarController`, `MenuControllerAdvice`, `DatosSesionControllerAdvice` | Controladores de pantallas (MVC) |
| **Controlador** | `com.jaguar.pos.web` | `PosController`, `PosExceptionHandler` | API JSON del punto de venta |
| **Controlador** | `com.jaguar.inventario.web` | `InventarioController`, `InventarioExceptionHandler`, `SesionHttp` | API JSON del inventario |
| **Controlador** | `com.jaguar.web` | `ServidorSalud` | Endpoint `/health` |
| **Modelo** | `com.jaguar.modelo` | `Usuario`, `AdmonCentral`, `CDU`, `UsuarioSucursal`, `Rol`, `Almacen`, `Producto`, `Inventario`, `CuentaPorCobrar` | Entidades del negocio |
| **Modelo** | `com.jaguar.seguridad` | `Permisos`, `Accion`, `Contrasenas`, `AccesoDenegadoException` | Permisos por rol y hash de contraseñas |
| **Modelo** | `com.jaguar.sesion` | `Sesion`, `AlmacenSesion`, `AlmacenSesionHttp`, `AlmacenSesionMemoria`, `ServicioAutenticacion` | Inicio y cierre de sesión |
| **Modelo** | `com.jaguar.db` | `BaseDatos`, `FabricaDataSource`, `ConfiguracionAplicacion`, `MapeadorFila`, `TrabajoTransaccional`, `BaseDatosException` | Conexión, transacciones y configuración de beans |
| **Modelo** | `com.jaguar.dao` | `UsuarioDAO`, `ProductoDAO`, `AlmacenDAO`, `InventarioDAO` | Acceso a datos del inventario y los usuarios |
| **Modelo** | `com.jaguar.inventario` | `ServicioInventario`, `CodigoBarras`, `NuevoProducto`, `SolicitudTraspaso`, `ConsultaInventario`, `PerfilInventario`, `ProductoRegistrado`, `ResultadoTraspaso`, `DatosInvalidosException`, `ConflictoInventarioException` | Lógica del inventario y traspasos |
| **Modelo** | `com.jaguar.pos.domain` | `CarritoVenta`, `ProductoPOS`, `DetalleVenta`, `ResumenVenta`, `Venta`, `VentaConfirmada`, `TicketVenta`, `MetodoPago`, `DatosInteruady`, `SesionPOS` | Dominio del punto de venta |
| **Modelo** | `com.jaguar.pos.service` | `VentaPosService`, `TicketPosService`, `CuentaPorCobrarService` | Casos de uso del POS y cuentas por cobrar |
| **Modelo** | `com.jaguar.pos.repository` | `ProductoPosJdbcRepository`, `VentaPosJdbcRepository`, `TicketPosJdbcRepository`, `CuentaPorCobrarJdbcRepository` | Repositorios JDBC del POS |

## 3. Modelo: entidades, seguridad y sesión

### 3.1. Jerarquía de usuarios (paquete `modelo`)

* **`Usuario` (clase abstracta)**
  * **Atributos:** `-id: int`, `-nombre: String`, `-usuario: String`, `-rol: Rol`, `-bodegaId: Integer` (nulo para el Administrador Central).
  * **Métodos:** `#Usuario(id, nombre, usuario, rol, bodegaId)`, `+getId(): int`, `+getNombre(): String`, `+getUsuario(): String`, `+getRol(): Rol`, `+getBodegaId(): Integer`, `+toString(): String`.
  * Es la base de autenticación; el correo del análisis inicial se sustituyó por el nombre de usuario.
* **`AdmonCentral` (hereda de `Usuario`):** `+AdmonCentral(id, nombre, usuario)`. Administrador con visión global; es el único que puede liquidar cuentas por cobrar.
* **`CDU` (hereda de `Usuario`):** `+CDU(id, nombre, usuario, bodegaId: int)`. Personal del almacén central; el CDU tiene bodega asignada.
* **`UsuarioSucursal` (hereda de `Usuario`):** `+UsuarioSucursal(id, nombre, usuario, rol, bodegaId: int)`, `+getIdSucursal(): int`. Personal de ventas de una sucursal (Sociales o Matemáticas).
* **`Rol` (enum):** `ADMINISTRADOR_CENTRAL`, `VENTAS_CDU`, `VENTAS_SOCIALES`, `VENTAS_MATEMATICAS`; atributo `-etiqueta: String`; métodos `+getEtiqueta(): String` y `+desdeBD(valor: String): Rol {static}`.

### 3.2. Entidades de inventario y cobranza (paquete `modelo`)

* **`Almacen`:** `-id: int`, `-nombre: String`; `+getId()`, `+getNombre()`, `+toString()`. Es la bodega física (CDU o sucursal).
* **`Producto`:** `-id: int`, `-codigo: String`, `-codigoBarras: String`, `-nombre`, `-tipo`, `-color`, `-talla: String`, `-costoNeto: BigDecimal`, `-precioVenta: BigDecimal`, `-proveedor: String`; un getter por atributo y `+toString()`. Es inmutable.
* **`Inventario`:** `-producto: Producto`, `-almacen: Almacen`, `-existencia: int`; `+getProducto()`, `+getAlmacen()`, `+getExistencia()`, `+aumentar(cantidad: int): Inventario`, `+reducir(cantidad: int): Inventario`, `-validarCantidad(cantidad: int): void {static}`. Representa el stock de un producto en un almacén. Cada operación devuelve un nuevo objeto.
* **`CuentaPorCobrar` (record):** `id: long`, `ventaId: long`, `dependencia`, `cpResponsable`, `solicitante: String`, `monto: BigDecimal`, `estado: Estado`, `fechaLiquidacion: Instant`. Incluye el enum anidado `Estado` (`PENDIENTE`, `LIQUIDADA`, con `+valorBD(): String` y `+desdeBD(valor): Estado {static}`).

### 3.3. Seguridad (paquete `seguridad`)

* **`Accion` (enum):** `GESTIONAR_INVENTARIO`, `CONSULTAR_INVENTARIO_GLOBAL`, `CONSULTAR_INVENTARIO_PROPIO`, `CONSULTAR_INVENTARIO_CONSOLIDADO`, `REGISTRAR_PRODUCTO`, `TRASPASAR_MERCANCIA`, `USAR_POS`, `CONSULTAR_CUENTAS`.
* **`Permisos` (clase final con métodos estáticos):** `+puede(rol, accion): boolean`, `+puede(usuario, accion): boolean`, `+puedeConsultarBodega(rol, bodegaPropia, bodegaConsultada): boolean`, `+exigir(rol, accion): void`, `+exigirConsultaBodega(rol, bodegaPropia, bodegaConsultada): void`. Centraliza qué rol puede hacer qué acción; sustituye a los métodos de inventario que el análisis ponía en `CDU` y `AdmonCentral`.
* **`Contrasenas` (clase final):** `+hashear(contrasena): String`, `+verificar(contrasena, guardado): boolean`; usa `PBKDF2WithHmacSHA256` con 600 000 iteraciones.
* **`AccesoDenegadoException` (hereda de `RuntimeException`):** se lanza cuando el rol no tiene permiso.

### 3.4. Sesión (paquete `sesion`)

* **`Sesion` (final, `Serializable`):** `-idUsuario: int`, `-nombre: String`, `-rol: Rol`, `-bodegaId: Integer`; `+Sesion(usuario: Usuario)` y sus getters.
* **`AlmacenSesion` (interfaz):** `+guardar(sesion): void`, `+obtener(): Optional<Sesion>`, `+invalidar(): void`.
* **`AlmacenSesionHttp` (`@Component`, implementa `AlmacenSesion`):** guarda la sesión en la `HttpSession` del navegador.
* **`AlmacenSesionMemoria` (implementa `AlmacenSesion`):** versión en memoria, usada en pruebas.
* **`ServicioAutenticacion`:** `-usuarioDAO: UsuarioDAO`; `+iniciarSesion(nombreUsuario, contrasena, almacen): Optional<Sesion>`, `+cerrarSesion(almacen): void`, `+obtenerSesion(almacen): Optional<Sesion>`.

## 4. Modelo: base de datos y acceso a datos

### 4.1. Paquete `db`

* **`BaseDatos`:** `-dataSource: DataSource`, `-instancia: BaseDatos {static}`. Métodos: `+getInstancia()`, `+cerrarInstancia()`, `+cerrar()`, `+abrirConexion(): Connection`, `+consultar(sql, mapeador, params...): List<T>`, `+consultarUno(sql, mapeador, params...): Optional<T>`, `+actualizar(sql, params...): int`, `+ejecutarEnTransaccion(trabajo): T`, `+ejecutarScript(recurso)`, `+dividirSentencias(script)`, `+crearEsquema()`, `+cargarDatosEjemplo()`, `+entorno(): String`. Varios tienen una variante que recibe una `Connection` para trabajar dentro de una transacción.
* **`MapeadorFila<T>` (interfaz):** `+mapear(rs: ResultSet): T`. Convierte una fila SQL en un objeto.
* **`TrabajoTransaccional<T>` (interfaz):** `+ejecutar(conexion: Connection): T`. Bloque de trabajo que se ejecuta dentro de una transacción.
* **`FabricaDataSource` (final):** `+desdeEntorno(): DataSource`, `+desdeVariables(variables): DataSource`. Crea el pool de conexiones (HikariCP, PostgreSQL).
* **`ConfiguracionAplicacion` (`@Configuration`):** métodos que crean los beans: `dataSource()`, `jdbcTemplate()`, `transactionManager()`, `baseDatos()`, `usuarioDAO()`, `servicioAutenticacion()`, `productoDAO()`, `almacenDAO()`, `inventarioDAO()` y `servicioInventario()`.
* **`BaseDatosException` (hereda de `RuntimeException`):** error de base de datos.

### 4.2. Paquete `dao`

Todos los DAO tienen `-bd: BaseDatos` y un constructor `+XxxDAO(bd)`.

* **`UsuarioDAO`:** `+autenticar(nombreUsuario, contrasena): Optional<Usuario>`, `+crear(nombre, nombreUsuario, contrasena, rol, bodegaId): void`, `-construir(...): Usuario {static}`.
* **`ProductoDAO`:** `+reservarId(c): int`, `+crear(p)`, `+buscarPorId(id)`, `+buscarPorCodigo(codigo)`, `+buscarPorCodigoBarras(codigoBarras)`, `+buscarPorNombre(fragmento): List<Producto>`, `+listar(): List<Producto>`.
* **`AlmacenDAO`:** `+listar(): List<Almacen>`, `+buscarPorId(id): Optional<Almacen>`.
* **`InventarioDAO`:** `+consultarExistencia(productoId, almacenId): int`, `+inventarioDeAlmacen(almacenId): List<Inventario>`, `+inventarioDeTodosLosAlmacenes(): List<Inventario>`, `+registrarExistenciaInicial(...)`, `+aumentarExistencia(...)`, `+reducirExistencia(...): boolean`. Aquí están las operaciones de existencia que el análisis inicial tenía en `Inventario`.

## 5. Modelo: inventario (paquete `inventario`)

* **`ServicioInventario`:** caso de uso del inventario.
  * **Atributos:** `-bd`, `-productos: ProductoDAO`, `-almacenes: AlmacenDAO`, `-inventario: InventarioDAO` y la constante `+CANTIDAD_MAXIMA = 1 000 000`.
  * `+perfil(sesion): PerfilInventario`
  * `+almacenesVisibles(sesion): List<Almacen>`
  * `+registrarProducto(sesion, datos: NuevoProducto): ProductoRegistrado`
  * `+consultarInventario(sesion, termino): ConsultaInventario`
  * `+traspasar(sesion, solicitud: SolicitudTraspaso): ResultadoTraspaso`
  * **Privados:** `-validar(solicitud, origenId)`, `-rolDe(sesion)`, `-exigir(rol, accion, descripcion)`, `-almacenPropio(sesion, rol)`, `-enTransaccion(trabajo)`, `-sqlException(t)`.
  * Cada operación verifica el permiso con `Permisos` según el rol de la `Sesion`.
* **`CodigoBarras` (clase final):** `+generarEan13(consecutivo: long): String`, `+digitoVerificador(doceDigitos): int`, `+esEan13Valido(codigo): boolean`. Prefijo interno `20`.

**Objetos de transferencia (todos `record`):**

| Record | Atributos | Métodos |
| :--- | :--- | :--- |
| `NuevoProducto` | `codigo`, `nombre`, `tipo`, `color`, `talla`, `costoNeto`, `precioVenta`, `proveedor`, `almacenId`, `existenciaInicial` | `+validado(): NuevoProducto` |
| `SolicitudTraspaso` | `productoId`, `almacenDestinoId`, `cantidad` | n/a |
| `ConsultaInventario` | `almacenes`, `incluyeTotalGlobal`, `productos` (`Fila`), `totalesPorAlmacen`, `totalGlobal` | `~consolidada(...)`, `~deUnAlmacen(...)`; anidados `Fila` (con `+existenciaEn(almacenId): int`) y `ExistenciaAlmacen` |
| `PerfilInventario` | `nombre`, `rol`, `almacenId`, `almacenNombre`, `veTodosLosAlmacenes`, `puedeRegistrarProducto`, `puedeTraspasar` | n/a |
| `ProductoRegistrado` | `mensaje`, `producto`, `almacen`, `existenciaInicial` | n/a |
| `ResultadoTraspaso` | `mensaje`, `productoId`, `producto`, `codigoBarras`, `cantidad`, `origen`, `existenciaOrigen`, `destino`, `existenciaDestino` | n/a |

**Excepciones:** `DatosInvalidosException` (hereda de `IllegalArgumentException`) para datos mal capturados y `ConflictoInventarioException` (hereda de `IllegalStateException`) para existencias insuficientes o conflictos.

## 6. Modelo: punto de venta (paquete `pos`)

### 6.1. Dominio (`pos.domain`)

* **`CarritoVenta`:** `-lineas: Map<Long, Linea>` (con el record anidado privado `Linea(detalle, existenciaDisponible)`). Métodos: `+agregarProducto(producto, cantidad)`, `+cambiarCantidad(productoId, cantidad)`, `+quitarProducto(productoId)`, `+obtenerDetalles(): List<DetalleVenta>`, `+calcularTotales(): ResumenVenta`, `+estaVacio(): boolean`, `+limpiar()`. Es el carrito de la venta en curso, antes de cobrar; reemplaza a `AgregarDetalle` y `EliminarDetalle` del análisis.

**Records del dominio:**

| Clase | Atributos | Métodos |
| :--- | :--- | :--- |
| `ProductoPOS` | `id`, `codigoBarras`, `nombre`, `precioUnitarioConIva`, `existenciaDisponible`, `imagenUrl` | Valida sus datos al crearse |
| `DetalleVenta` | `productoId`, `codigoBarras`, `nombreProducto`, `cantidad`, `precioUnitarioConIva` | `+importeConIva(): BigDecimal` |
| `ResumenVenta` | `subtotal`, `iva`, `total` | `+desdeDetalles(detalles): ResumenVenta {static}`; calcula con el factor 1.16 |
| `Venta` | `fecha`, `usuarioId`, `nombreUsuario`, `bodegaId`, `metodoPago`, `detalles`, `totales`, `datosInteruady` | `+nueva(sesion, metodoPago, detalles, datosInteruady): Venta {static}`; exige datos Interuady solo con ese método de pago |
| `VentaConfirmada` | `id`, `fecha`, `nombreUsuario`, `bodegaId`, `metodoPago`, `detalles`, `totales` | n/a |
| `TicketVenta` | `folio`, `fecha`, `sucursal`, `bodegaId`, `vendedor`, `metodoPago`, `detalles`, `totales` | n/a |
| `DatosInteruady` | `dependencia`, `cpResponsable`, `solicitanteAutoriza` | Valida que ningún campo esté vacío |
| `SesionPOS` | `usuarioId`, `nombreUsuario`, `bodegaId`, `rol` | `+rolDesde(valor): Rol {static}`, `+rolSistema(): Rol` |

* **`MetodoPago` (enum):** `EFECTIVO`, `TARJETA`, `INTERUADY`; `+valorBD(): String`, `+desdeBD(valor): MetodoPago {static}`. Sustituye a la clase `Pago` del análisis.

### 6.2. Servicios (`pos.service`)

* **`VentaPosService`:** `-productos: ProductoPosJdbcRepository`, `-ventas: VentaPosJdbcRepository`; `+crearSesionPOS(usuarioId, nombre, rol, bodegaAsignadaId): SesionPOS`, `+buscarProductos(sesion, termino): List<ProductoPOS>`, `+agregarAlCarrito(sesion, carrito, productoId, cantidad)`, `+confirmarVenta(sesion, carrito, metodoPago, interuady): VentaConfirmada` (transaccional; equivale a `Cobrar`), `-validarPermisoPos(sesion)`.
* **`TicketPosService`:** `+obtener(sesion, ventaId): TicketVenta`.
* **`CuentaPorCobrarService`:** `-repositorio`, `-clock: Clock`; `+listar(sesion): List<CuentaPorCobrar>`, `+liquidar(sesion, cuentaId): void`.

### 6.3. Repositorios JDBC (`pos.repository`)

Todos tienen `-jdbc: JdbcTemplate` y están marcados `@Repository`.

* **`ProductoPosJdbcRepository`:** `+buscarPorCodigoONombre(bodegaId, termino): List<ProductoPOS>`, `+buscarPorIdEnBodega(productoId, bodegaId): ProductoPOS`.
* **`VentaPosJdbcRepository`:** `+guardar(venta): VentaConfirmada`.
* **`TicketPosJdbcRepository`:** `+buscarPorFolio(ventaId): Optional<TicketVenta>`.
* **`CuentaPorCobrarJdbcRepository`:** `+listarTodas(): List<CuentaPorCobrar>`, `+liquidarSiPendiente(cuentaId, fechaLiquidacion): boolean`.

## 7. Controlador y Main

### 7.1. Main (`com.jaguar`)

* **`Aplicacion` (`@SpringBootApplication`):** `+main(args): void {static}`, `+validarVariablesJaguarDb(): List<String> {static}`, `+leerPuerto(valor): int {static}`. Arranca la aplicación y revisa las variables de entorno de la base de datos.

### 7.2. Controladores de pantallas (`controller`)

Todos reciben `-almacenSesion: AlmacenSesion` por constructor y devuelven el nombre de una plantilla.

* **`EnrutadorWeb`:** agrupa las rutas `GET /` y `/inicio`, `GET` y `POST /login`, `POST /logout`, `GET /pos` y `GET /ticket/{ventaId}`; delega en `InicioController`, `LoginController`, `PosPantallaController` y `TicketController`.
* **`InicioController`:** `+mostrarInicio(model): String`.
* **`LoginController`:** usa `ServicioAutenticacion`; `+mostrarLogin(): String`, `+iniciarSesion(nombreUsuario, contrasena, model): String`, `+cerrarSesion(atributos): String`.
* **`PosPantallaController`:** `+mostrarPos(model): String`.
* **`TicketController`:** usa `TicketPosService`; `+mostrarTicket(ventaId, model): String`.
* **`CuentasPorCobrarController`:** usa `CuentaPorCobrarService`; `+mostrarCuentas(model)` (`GET /cuentas`), `+liquidarCuenta(cuentaId, atributos)` (`POST /cuentas/{id}/liquidar`), `+manejarAccesoDenegado(ex, model)`.
* **`MenuControllerAdvice`:** `+agregarPermisosMenu(model): void`; agrega al modelo las opciones de menú que permite el rol.
* **`DatosSesionControllerAdvice`:** `+agregarDatosSesion(model): void`; agrega los datos de la sesión a todas las pantallas.

### 7.3. API del punto de venta (`pos.web`)

**`PosController` (`@RestController`, ruta `/api/pos`):** `-ventas: VentaPosService`, `-almacenSesion: AlmacenSesion`.

| Método | Ruta | Retorna |
| :--- | :--- | :--- |
| `+buscarProductos(q, httpSession)` | `GET /productos` | `List<ProductoPOS>` |
| `+obtenerCarrito(httpSession)` | `GET /carrito` | `CarritoResponse` |
| `+agregarProducto(request, httpSession)` | `POST /carrito/productos` | `CarritoResponse` |
| `+cambiarCantidad(productoId, request, httpSession)` | `PATCH /carrito/productos/{productoId}` | `CarritoResponse` |
| `+quitarProducto(productoId, httpSession)` | `DELETE /carrito/productos/{productoId}` | `CarritoResponse` |
| `+cobrar(request, httpSession)` | `POST /cobrar` | `VentaConfirmada` |

* **Privados:** `-obtenerCarritoSesion(session): CarritoVenta` y `-obtenerSesion(): SesionPOS`.
* **Records anidados:** `AgregarProductoRequest`, `CantidadRequest`, `CobroRequest` y `CarritoResponse`. El carrito vive en la `HttpSession` (clave `carritoPos`).
* **`PosExceptionHandler` (`@RestControllerAdvice`):** convierte `AccesoDenegadoException`, `IllegalArgumentException` e `IllegalStateException` en respuestas HTTP con un `ApiError(mensaje)`.

### 7.4. API del inventario (`inventario.web`)

**`InventarioController` (`@RestController`, ruta `/api/inventario`):** `-servicio: ServicioInventario`.

| Método | Ruta | Retorna |
| :--- | :--- | :--- |
| `+perfil(http)` | `GET /perfil` | `PerfilInventario` |
| `+almacenes(http)` | `GET /almacenes` | `List<Almacen>` |
| `+consultar(q, http)` | `GET /` | `ConsultaInventario` |
| `+registrarProducto(datos, http)` | `POST /productos` | `ResponseEntity<ProductoRegistrado>` |
| `+traspasar(solicitud, http)` | `POST /traspasos` | `ResultadoTraspaso` |

* **`InventarioExceptionHandler` (`@RestControllerAdvice`):** maneja `AccesoDenegadoException`, `IllegalArgumentException`, `IllegalStateException`, `HttpMessageNotReadableException`, `ResponseStatusException` y `BaseDatosException`, y responde con un `ApiError`.
* **`SesionHttp` (clase final, de paquete):** `~leer(http: HttpSession): Sesion {static}`; reconstruye la `Sesion` desde los atributos de la sesión HTTP.

### 7.5. Salud (`web`)

* **`ServidorSalud` (`@RestController`):** `-baseDatos: BaseDatos`; `+health(): ResponseEntity<Map<String,String>>` en `GET /health`.

## 8. Vista

La vista no está en Java: son plantillas Thymeleaf (`src/main/resources/templates`) y archivos estáticos (`static`). En el diagrama se modelan como clases con estereotipo «Pantalla».

| Pantalla | Archivos | Elementos y funciones principales | Controlador asociado |
| :--- | :--- | :--- | :--- |
| **Plantilla base** | `fragments/plantilla.html`, `app.css` | Encabezado con menú por rol y formulario de cierre de sesión (`POST /logout`) | `MenuControllerAdvice`, `DatosSesionControllerAdvice` |
| **Inicio** | `inicio.html` | Datos de sesión y menú de módulos | `InicioController` |
| **Login** | `login.html` | Campos `nombreUsuario` y `contrasena`; `POST /login` | `LoginController` |
| **Punto de venta** | `pos.html`, `pos.js`, `pos.css` | Búsqueda, carrito, totales, diálogo de cobro y datos Interuady. Funciones: `request()`, `showError()`, `searchProducts()`, `addProduct()`, `refreshCart()`, `syncInteruady()` | `PosPantallaController` y `PosController` (`/api/pos`) |
| **Ticket** | `ticket.html` | Ticket imprimible de 80 mm con detalle, totales y método de pago | `TicketController` |
| **Cuentas por cobrar** | `cuentas.html` | Tabla de cuentas y botón Liquidar (solo Administrador Central) | `CuentasPorCobrarController` |
| **Acceso denegado** | `error/403.html` | Mensaje 403 y enlace a inicio | `CuentasPorCobrarController` |
| **Inventario** | `inventario.html`, `inventario.js`, `inventario.css` | Pestañas de consulta, alta de producto con código de barras EAN-13 y traspaso. Funciones: `showTab()`, `loadConsulta()`, `renderConsulta()`, `validarAlta()`, `mostrarRegistrado()`, `ean13Svg()`, `loadOpcionesTraspaso()`, `validarTraspaso()`, `iniciar()` | `InventarioController` (`/api/inventario`) |

## 9. Especificación de relaciones UML

* **Herencia (generalización):** `Usuario` (abstracta) → `AdmonCentral`, `CDU` y `UsuarioSucursal`. También heredan de clases del JDK: `AccesoDenegadoException` y `BaseDatosException` de `RuntimeException`, `DatosInvalidosException` de `IllegalArgumentException` y `ConflictoInventarioException` de `IllegalStateException`.
* **Realización de interfaces:** `AlmacenSesionHttp` y `AlmacenSesionMemoria` implementan `AlmacenSesion`. Las otras dos interfaces, `MapeadorFila<T>` y `TrabajoTransaccional<T>`, las usa `BaseDatos`; los DAO usan `MapeadorFila<T>` en sus consultas.
* **Asociación (la clase guarda a la otra como atributo):**
  * `Usuario` → `Rol`; `Sesion` → `Rol`.
  * `Inventario` → `Producto` y `Inventario` → `Almacen`. Es la entidad intermedia entre ambos, con la multiplicidad `1` a `*` de cada uno hacia `Inventario`.
  * `CuentaPorCobrar` → `Estado` (enum anidado).
  * `Venta` → `DetalleVenta` (`1` a `1..*`), `ResumenVenta`, `MetodoPago` y `DatosInteruady` (`0..1`).
  * `VentaConfirmada` y `TicketVenta` → `DetalleVenta` (`1..*`), `ResumenVenta` y `MetodoPago`.
  * `CarritoVenta` → `DetalleVenta` (`1..*`, mediante las líneas).
  * Cada DAO y `ServicioInventario` → `BaseDatos`; `ServicioInventario` → `ProductoDAO`, `AlmacenDAO` e `InventarioDAO`; `ServicioAutenticacion` → `UsuarioDAO`.
  * Cada servicio POS → su repositorio; los controladores → `AlmacenSesion` y su servicio.
* **Dependencia (uso en métodos):** `Permisos` usa `Rol` y `Accion`; los servicios usan `Permisos` y `Sesion`; `ServicioInventario` usa `NuevoProducto`, `ConsultaInventario`, `SolicitudTraspaso` y los demás DTO; `VentaPosService` usa `CarritoVenta`, `SesionPOS` y `Venta`; `ConfiguracionAplicacion` crea los beans de `BaseDatos`, DAO y servicios; cada pantalla de la vista usa la plantilla base.
* **Capas MVC:** la Vista envía peticiones a los controladores (HTML o fetch JSON); los controladores llaman a los servicios del Modelo y devuelven la plantilla con los datos; el Modelo nunca depende de los controladores.