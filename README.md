# Jaguar Retail System
 **Sistema Integral POS y Control de Inventarios Centralizado (UADY)**
## Propuesta de Valor
Un Sistema Integral POS diseñado específicamente para la estructura interna 
de la Universidad Autónoma de Yucatán.
 El sistama centraliza el control de inventarios de múltiples campus a partir de un **Centro de Distribución Universitario (CDU)** como almacén central, habilitando la **funcionalidad de traspaso de mercancía** inter-bodegas. Además, optimiza la operación en mostrador mediante lectores de códigos de barras, agiliza la venta presencial y automatiza el flujo institucional de **Cuentas por Cobrar (Interuady)** con permisos estrictamente auditados.

---

## Descripción

Jaguar Retail System tiene como objetivo centralizar y gestionar los procesos
de inventario y venta, proporcionando información actualizada sobre productos,
existencias y operaciones comerciales.

El proyecto conserva la documentación de análisis y diseño y comienza la
implementación de sus módulos base, con los contratos compartidos y el punto
de venta.

## Implementación inicial

- Java 17 y Spring Boot 4 para el servidor web.
- JDBC con `JdbcTemplate` en POS, conservando las clases compartidas `BaseDatos`, `UsuarioDAO`, `Sesion` y `Permisos` del proyecto.
- PostgreSQL conforme al esquema en `src/main/resources/db/schema.sql`; la conexión usa las variables `JAGUAR_DB_*`.
- El POS toma el precio de catálogo como precio final con IVA incluido y desglosa IVA al 16% en el total de la venta.
- El diagrama de clases asigna al CDU la modificación y consulta del inventario del almacén principal. El Administrador Central consulta el inventario global y administra las cuentas por cobrar; las sucursales atienden sus puntos de venta locales.
---
##  Integrantes del Equipo y Roles

| Integrante | Rol en el Proyecto |
| :--- | :--- | 
| **Axel Alberto Meza Varguez** |  Product Owner | 
| **Mariana Aneli Puerto Noh** | Scrum Master | 
| **Hiram Gael Dzul Bernal** | Diseñador  | 
| **Martin Rodrigo Farfan Calderón** | Diseñador |

## Documentación

Toda la documentación del proyecto se encuentra en la carpeta [`docs/`](./docs/).

### Producto y requisitos

- [`Producto`](./docs/producto.md) — Descripción general, objetivo, alcance,
  usuarios y funcionalidades principales del sistema.
- [`Requisitos`](./docs/requisitos.md) — Requisitos funcionales y no
  funcionales, épicas, priorización y validación.
- [`Product Backlog (GitHub Projects)`]( https://github.com/users/AneliPuerto/projects/2/views/1) — Organización y seguimiento
  de los elementos del Product Backlog.

### Proceso y seguimiento

- [`Proceso`](./docs/proceso.md) — Metodología y etapas utilizadas para el
  desarrollo del proyecto.
- [`Bitácora`](./docs/bitacora.md) — Registro de actividades, decisiones,
  cambios e incidencias.
- [`Métricas`](./docs/metricas.md) — Métricas del proyecto y contribución
  individual.
- [`Competencias`](./docs/competencias.md) — Competencias desarrolladas durante
  el proyecto.

### Diagramas

- [`Diagramas`](./docs/diagramas/) — Modelos y diagramas del sistema.
- [`Diagrama de clases`](./docs/diagramas/diagrama-clases.png) — Documentación
  del diagrama de clases del sistema.
- [`Diagrama de Caso de uso`](./docs/diagramas/Casos-de-uso.png) 
  

---

## Estructura del repositorio
Jaguar-Retail-System/
├── docs/
│   ├── diagramas/
│   │   ├── diagrama-clases.md
│   │   ├── diagrama-clases.svg
│   │   ├── Casos-de-uso.png
│   │   └── detallescasodeuso.md
│   ├── presentacion/
│   │   └── Presentacion1.md
│   ├── bitacora.md
│   ├── competencias.md
│   ├── diseño_matriz_trazabilidad.md
│   ├── diseño.md
│   ├── metricas.md
│   ├── proceso.md
│   ├── producto.md
│   └── requisitos.md
├── src/
│   ├── main/
│   │   ├── java/com/jaguar/
│   │   │   ├── dao/
│   │   │   │   └── UsuarioDAO.java
│   │   │   ├── db/
│   │   │   │   ├── BaseDatos.java
│   │   │   │   ├── BaseDatosException.java
│   │   │   │   ├── FabricaDataSource.java
│   │   │   │   ├── MapeadorFila.java
│   │   │   │   └── TrabajoTransaccional.java
│   │   │   ├── modelo/
│   │   │   │   ├── AdmonCentral.java
│   │   │   │   ├── CDU.java
│   │   │   │   ├── Rol.java
│   │   │   │   ├── Usuario.java
│   │   │   │   └── UsuarioSucursal.java
│   │   │   ├── pos/
│   │   │   │   ├── domain/
│   │   │   │   │   ├── CarritoVenta.java
│   │   │   │   │   ├── DatosInteruady.java
│   │   │   │   │   ├── DetalleVenta.java
│   │   │   │   │   ├── MetodoPago.java
│   │   │   │   │   ├── ProductoPOS.java
│   │   │   │   │   ├── ResumenVenta.java
│   │   │   │   │   ├── SesionPOS.java
│   │   │   │   │   ├── Venta.java
│   │   │   │   │   └── VentaConfirmada.java
│   │   │   │   ├── repository/
│   │   │   │   │   ├── ProductoPosJdbcRepository.java
│   │   │   │   │   └── VentaPosJdbcRepository.java
│   │   │   │   ├── service/
│   │   │   │   │   └── VentaPosService.java
│   │   │   │   └── web/
│   │   │   │       ├── PosController.java
│   │   │   │       └── PosExceptionHandler.java
│   │   │   ├── seguridad/
│   │   │   │   ├── AccesoDenegadoException.java
│   │   │   │   ├── Accion.java
│   │   │   │   ├── Contrasenas.java
│   │   │   │   └── Permisos.java
│   │   │   ├── sesion/
│   │   │   │   ├── AlmacenSesion.java
│   │   │   │   ├── AlmacenSesionMemoria.java
│   │   │   │   ├── ServicioAutenticacion.java
│   │   │   │   └── Sesion.java
│   │   │   ├── web/
│   │   │   │   └── ServidorSalud.java
│   │   │   ├── Aplicacion.java
│   │   │   └── ConfiguracionAplicacion.java
│   │   └── resources/
│   │       ├── db/
│   │       │   ├── schema.sql
│   │       │   └── seed.sql
│   │       ├── static/
│   │       │   ├── index.html
│   │       │   ├── pos.css
│   │       │   └── pos.js
│   │       └── application.properties
│   └── test/java/com/jaguar/
│       ├── db/
│       ├── seguridad/
│       ├── sesion/
│       ├── web/
│       └── AplicacionTest.java
└── README.md
