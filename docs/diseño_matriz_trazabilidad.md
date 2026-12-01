# 03. Diseño y matriz de trazabilidad de requisitos

## 1. Propósito

Este documento establece la correspondencia entre los requisitos vigentes en el proyecto **Jaguar Retail System**, los elementos que los representan en el diseño y la implementación localizada en el repositorio. El estado propuesto distingue entre cobertura de diseño e implementación localizada; la presencia de una clase o módulo relacionado no demuestra por sí sola que el requisito esté completo ni verificado.

## 2. Artefactos de referencia

- [Requisitos funcionales y no funcionales](./docs/requisitos.md).
- [Diseño de arquitectura y estructura de clases](./docs/diseno.md).
- [Especificación del diagrama de clases UML](./docs/diagramas/diagrama-clases.md).
- [Bitácora y acuerdos del equipo](./docs/bitacora.md).

Se consideran únicamente los requisitos vigentes de las épicas EPIC-01, EPIC-02, EPIC-04 y los requisitos transversales. E-commerce, pagos web y BOPIS se encuentran fuera del alcance actual.

## 3. Elementos de diseño identificados

### 3.1. Clases del modelo

| Área | Clases existentes en el diseño | Responsabilidad identificada |
|---|---|---|
| Usuarios y permisos | `Usuario`, `CDU`, `AdmonCentral`, `UsuarioSucursal` | Datos comunes del usuario y especialización de los perfiles operativos. |
| Catálogo e inventario | `Producto`, `Inventario`, `Almacén` | Datos del producto y control de existencias por bodega. |
| Ventas y pagos | `Venta`, `detalleVenta`, `Pago` | Registro de la venta, sus partidas, importes y forma de pago. |

### 3.2. Componentes arquitectónicos

El documento `diseno.md` también identifica tres componentes del patrón MVC:

- **Modelo:** entidades del dominio, como `Producto`, `Inventario`, `Venta`, `Pago` y la jerarquía de `Usuario`.
- **Vista:** interfaz del POS, recibos térmicos y entrada de datos desde hardware.
- **Controlador:** coordinación de solicitudes de sucursales, procesamiento de pagos Interuady y sincronización de existencias.

Estos componentes arquitectónicos no deben confundirse con clases UML ya especificadas. La implementación localizada cita componentes presentes en el código consultado; no representa por sí sola una verificación funcional.

## 4. Criterios de evaluación de trazabilidad

| Estado | Significado |
|---|---|
| **Modelado** | El diseño identifica explícitamente la clase, atributo, método o relación necesaria para el requisito. Este estado solo acredita cobertura a nivel de diseño. |
| **Parcial** | Hay clases o componentes relacionados, pero faltan atributos, métodos, relaciones, reglas o detalles necesarios para verificar el requisito completo. |
| **No representado** | El diseño consultado no identifica un elemento suficiente para representar el requisito. |

Una relación indirecta no se considera cobertura completa. Por ejemplo, que `Pago` contemple Interuady no demuestra por sí solo que exista un módulo de cuentas por cobrar ni que se transmitan transacciones a ese módulo.

## 5. Matriz de trazabilidad de requisitos funcionales

| ID | Requisito (resumen) | Diseño actual | Implementación localizada en el repo | Estado propuesto |
|---|---|---|---|---|
| **RF-1.1** | Autenticación y autorización con cuatro roles. | `Usuario`, `CDU`, `AdmonCentral`, `UsuarioSucursal`; diseño parcial de perfiles, sin reglas completas de autenticación/autorización. | `SesionPOS` restringe el acceso al POS según rol; no se localizó el flujo completo de autenticación/inicio de sesión. | **Parcial; control de acceso al POS localizado, autenticación completa no localizada.** |
| **RF-1.2** | Registrar productos con código, nombre, tipo, color, talla, costo neto, precio, proveedor y almacén. | `Producto`, `Inventario`, `Almacén`; el diseño no especifica todos los campos ni relaciones de producto/proveedor/inventario. | `ProductoPosJdbcRepository` consulta código de barras, nombre, precio y existencia para el POS. No se localizó flujo de alta/edición de catálogo en los archivos revisados. | **Parcial; consulta localizada, CRUD de catálogo no localizado.** |
| **RF-1.3** | Generar y asignar automáticamente un código de barras único al crear un producto. | `Producto`; el diseño identifica el código, pero no el servicio generador ni la regla de unicidad. | `ProductoPOS` y `DetalleVenta` requieren código de barras; el repositorio lo lee para búsquedas. No se localizó generación automática. | **Parcial; código usado como identificador, generación no localizada.** |
| **RF-1.4** | Controlar existencias por bodega y permitir traspasos desde CDU. | `Producto`, `Inventario`, `Almacén`, `CDU`; el flujo de traspaso no está modelado explícitamente. | `VentaPosJdbcRepository` reduce existencia al guardar una venta. No se localizaron operaciones de administración de inventario ni traspasos en el código revisado. | **Parcial; descuento por venta localizado, traspasos no localizados.** |
| **RF-2.1** | Buscar productos o leer su código de barras en el POS. | `Producto`, Vista y Controlador; el diseño no detalla imagen, búsqueda ni recepción del código leído. | `PosController` expone búsqueda; `ProductoPosJdbcRepository` consulta por código/nombre y la interfaz POS presenta sugerencias. | **Parcial; búsqueda localizada, lector e imagen por confirmar.** |
| **RF-2.2** | Registrar una venta y descontar existencias de la sucursal correspondiente. | `Venta`, `detalleVenta`, `Inventario`, `Almacén`, `UsuarioSucursal`; el diseño no detalla completamente vínculo y flujo transaccional. | `VentaPosService` confirma la venta; `VentaPosJdbcRepository` guarda venta/detalle y reduce existencias de la bodega de la sesión. | **Implementación localizada; pruebas de aceptación no revisadas.** |
| **RF-2.3** | Procesar pagos en mostrador: efectivo, tarjeta e Interuady. | `Pago` y `Venta`; los tres medios y las operaciones principales están modelados. | `MetodoPago` y `VentaPosService` gestionan el método al confirmar una venta. | **Implementación localizada; integración de cobro externo no indicada.** |
| **RF-2.4** | Solicitar datos obligatorios de Interuady. | `Pago`, Vista y Controlador; los campos no estaban agrupados explícitamente en el diseño consultado. | `DatosInteruady` valida campos; `VentaPosService` exige datos para Interuady y los rechaza para otros métodos; `PosController` recibe los campos. | **Implementación localizada; pruebas de validación no revisadas.** |
| **RF-2.5** | Emitir ticket térmico con subtotal e IVA desglosados. | `Venta`, `detalleVenta`, `Pago` y Vista; el diseño no especifica servicio/formato completo de impresión. | `ResumenVenta` calcula subtotal/IVA/total; `VentaConfirmada` devuelve datos del comprobante y `pos.js` muestra confirmación. No se localizó impresión térmica 58/80 mm. | **Parcial; cálculo y datos de confirmación localizados, impresión por confirmar.** |
| **RF-4.2** | Registrar/enviar pagos Interuady al módulo central de Cuentas por Cobrar. | `Venta`, `Pago`, `AdmonCentral`; el diseño no detalla entidad ni flujo central. | `VentaPosJdbcRepository` inserta una fila en `cuentas_por_cobrar` para una venta Interuady confirmada. | **Implementación localizada; integración/envío a módulo central no localizado.** |
| **RF-4.3** | Consultar cuentas por cobrar y permitir liquidar solo a Administración Central. | `AdmonCentral` y `Usuario`; entidad y operaciones de consulta/liquidación no están detalladas en el diseño. | Se localizó la creación de cuentas por cobrar en el repositorio POS; no se localizaron operaciones de consulta/liquidación ni control exclusivo del rol. | **Parcial; creación localizada, consulta/liquidación no localizadas.** |

## 6. Matriz de trazabilidad de requisitos no funcionales

Los requisitos no funcionales se verifican principalmente contra decisiones arquitectónicas, infraestructura y mecanismos de validación. No todos se representan como clases del dominio.

| ID | Requisito (resumen) | Diseño actual | Implementación localizada en el repo | Estado propuesto |
|---|---|---|---|---|
| **RNF-1** | Reflejar actualizaciones de inventario en la base de datos en máximo 1.5 segundos. | `Inventario`, Controlador y persistencia centralizada; el diseño no explica cómo se garantiza el umbral. | `VentaPosJdbcRepository` actualiza existencias al confirmar una venta; no se localizó medición del tiempo de persistencia. | **Persistencia localizada; cumplimiento del límite no comprobado.** |
| **RNF-4** | Operar con base de datos centralizada en nube o infraestructura UADY y disponibilidad mínima del 99 %. | Arquitectura cliente-servidor y persistencia centralizada; infraestructura/recuperación no definidas en diseño. | El repo contiene `Dockerfile`, configuración de aplicación y acceso JDBC/PostgreSQL. No se localizó configuración de producción, monitoreo o medición de disponibilidad. | **Configuración de ejecución localizada; objetivo de infraestructura y disponibilidad no comprobado.** |
| **RNF-5** | Interpretar entrada Keyboard Wedge de lectores USB genéricos en el POS web. | Vista POS, entrada por hardware, Controlador y `Producto`; el mecanismo de captura no está descrito. | `pos.js` y `PosController` permiten búsqueda por texto/código; no se localizó manejo explícito ni evidencia de lector USB. | **Búsqueda localizada; compatibilidad Keyboard Wedge por confirmar.** |
## 7. Brechas de diseño que requieren atención

La matriz muestra que el diseño actual identifica las entidades principales del dominio, pero aún no representa de forma explícita varios procesos necesarios para satisfacer todos los requisitos. Las siguientes propuestas son **elementos por modelar**, no clases que ya existan en el diagrama:

| Elemento propuesto | Responsabilidad | Requisitos que ayudaría a cubrir |
|---|---|---|
| `TraspasoInventario` (o `TransferenciaInventario`) | Registrar origen, destino, partidas, cantidades, fecha y confirmación de un movimiento entre almacenes. | RF-1.4 |
| `Proveedor` y asociación con `Producto` | Representar el proveedor asociado al producto. | RF-1.2 |
| `CuentaPorCobrar` | Registrar el adeudo asociado a una transacción Interuady, su estado y su liquidación. | RF-4.2, RF-4.3 |
| `DatosInteruady` (o clase equivalente) | Agrupar y validar departamento/dependencia, CP responsable y solicitante/autoriza. | RF-2.4 |
| `ServicioCodigoBarras` / servicio de catálogo | Generar códigos únicos, buscar productos y resolver la lectura capturada por el POS. | RF-1.3, RF-2.1, RNF-5 |
| `ServicioTicket` (o componente de impresión) | Construir e imprimir el recibo con el ancho y desglose exigidos. | RF-2.5 |
| `ServicioInventario` / `RepositorioInventario` | Coordinar operaciones atómicas y persistencia de existencias, con medición de rendimiento. | RF-2.2, RNF-1 |
| `ServicioIntegracionCuentasPorCobrar` | Enviar transacciones Interuady confirmadas al módulo central y gestionar errores de comunicación. | RF-4.2 |

La solución definitiva debe mantener la coherencia con el diagrama UML aprobado por el equipo. No es obligatorio crear una clase por cada fila: una responsabilidad puede resolverse mediante métodos o servicios existentes si el equipo justifica esa decisión y actualiza el diagrama.

## 8. Mecanismo de verificación y mantenimiento

Para conservar la trazabilidad durante los siguientes incrementos del proyecto, se seguirá este mecanismo:

1. **Identificación:** todo requisito nuevo o modificado conserva su ID en `requisitos.md`.
2. **Asignación:** antes de considerar el requisito diseñado, se registra en esta matriz al menos una clase, relación o componente arquitectónico responsable.
3. **Comprobación:** se revisa que la evidencia citada exista en `diagrama-clases.md` o `diseno.md`. Si faltan atributos, métodos, relaciones o decisiones arquitectónicas, el estado permanece como **Parcial** o **No representado**.
4. **Actualización:** cuando cambien los requisitos, el diseño o el código, se actualizan en la misma tarea la matriz y los documentos afectados. No se debe dejar una clase nueva sin explicar qué requisito respalda ni un requisito sin componente asociado.
5. **Revisión Scrum:** el responsable del diseño actualiza el artefacto en su rama; el equipo revisa la correspondencia durante la revisión del incremento antes de integrar los cambios en `main`.
6. **Validación posterior:** la cobertura de diseño y la localización de código no equivalen a verificación funcional. Cuando se ejecuten pruebas de aceptación, sus resultados y evidencias deberán documentarse en un artefacto de pruebas relacionado con el ID del requisito; los requisitos no funcionales deberán contar con mediciones específicas.

### Criterios de aceptación de esta matriz

- Todos los requisitos vigentes RF y RNF de `requisitos.md` aparecen identificados por su ID.
- Cada requisito indica las clases o componentes de diseño relacionados.
- La evidencia citada corresponde al diseño actual, no a clases hipotéticas.
- El estado propuesto distingue entre cobertura de diseño e implementación localizada.
- La implementación localizada cita componentes que existen en el código consultado; no se presenta como prueba de aceptación.
- Los elementos propuestos se distinguen claramente de las clases ya documentadas.
- Las modificaciones posteriores de requisitos, clases o arquitectura se reflejan en esta matriz.

## 9. Conclusión de la revisión

El diagrama actual ofrece una base para la gestión de usuarios, productos, inventario, ventas y pagos. La trazabilidad detecta brechas especialmente en transferencias de inventario, generación y captura de códigos de barras, datos obligatorios de Interuady, emisión de recibos y módulo de cuentas por cobrar. Los requisitos no funcionales también necesitan decisiones arquitectónicas y pruebas medibles.

Por tanto, la matriz permite verificar qué requisitos ya tienen una representación reconocible en el diseño y cuáles requieren refinamiento antes de considerarse completamente cubiertos.
