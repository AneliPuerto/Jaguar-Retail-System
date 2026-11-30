# Métrica de contribución individual

Durante las reuniones del equipo se identifican y distribuyen las actividades
necesarias para el desarrollo de **Jaguar Retail System**.

Para esta primera revisión no se establece una fecha límite específica para cada
actividad, debido a que el equipo se encuentra en una etapa inicial de
organización y definición del proyecto.

## Método de estimación

Para estimar el esfuerzo de cada actividad se utiliza un método basado en el
tamaño de la tarea. El tamaño representa la dificultad y el esfuerzo aproximado
requerido para completarla.

| Tamaño | Dificultad |
|---:|---|
| 1 | Normal |
| 3 | Media |
| 5 | Alta |

Un valor mayor representa una actividad que requiere mayor esfuerzo, análisis,
diseño o tiempo de ejecución.

## Actividades del proyecto

**SEPTIEMBRE**

| ID de tarea | Descripción | Tamaño |
|---|---|---:|
| A1.0 | Organización inicial del repositorio de GitHub y definición de la estructura de carpetas del proyecto. | 3 |
| A2.0 | Definición del objetivo, alcance y limitaciones de Jaguar Retail System. | 3 |
| B1.0 | Identificación y organización de los requisitos funcionales proporcionados por el cliente. | 3 |
| B2.0 | Identificación y organización de los requisitos no funcionales. | 3 |
| B3.0 | Validación de los requisitos con la información proporcionada por el cliente. | 3 |
| C1.0 | Investigación y definición del método de priorización de requisitos. | 3 |
| C2.0 | Construcción de la matriz de priorización ponderada. | 3 |
| C3.0 | Priorización de los requisitos funcionales y no funcionales. | 3 |
| D1.0 | Organización del Product Backlog inicial. | 3 |
| D2.0 | Definición y organización de las épicas del sistema. | 3 |
| D3.0 | Documentación de las épicas y ámbitos del sistema. | 3 |
| E1.0 | Elaboración del diagrama de clases inicial. | 5 |
| E2.0 | Revisión y ajuste de las relaciones entre las clases del sistema. | 5 |
| F1.0 | Definición de la arquitectura inicial del sistema. | 5 |
| F2.0 | Documentación de las decisiones de diseño y arquitectura. | 3 |
| G1.0 | Organización de los diagramas dentro del repositorio. | 3 |
| G2.0 | Documentación de los diagramas mediante archivos Markdown. | 3 |
| H1.0 | Creación y organización de la documentación de requisitos. | 3 |
| H2.0 | Creación de la bitácora del proyecto. | 3 |
| H3.0 | Definición de métricas para el seguimiento del proyecto. | 3 |
| I1.0 | Registro de las competencias desarrolladas durante el proyecto. | 3 |
| J1.0 | Revisión general de la estructura y documentación del repositorio. | 3 |
| J2.0 | Preparación de la documentación y evidencias para las revisiones del proyecto. | 3 |
| K1.0 | Preparación de la presentación del proyecto. | 3 |
| K2.0 | Preparación de las evidencias de avance del proyecto. | 3 |
| K3.0 | Grabación del video de presentación del proyecto. | 5 |

**OCTUBRE**

| ID de tarea | Descripción | Tamaño | 
|---|---|---:|
| L1.0 | Refinamiento de Requisitos Funcionales (RF) y No Funcionales (RNF) especificando criterios de aceptación detallados para el POS físico, Inventario inter-campus e Interuady. | 3 | 
| L2.0 | Delimitación del alcance fuera de línea (exclusión de E-commerce y recolección BOPIS). | 3 |
| M1.0 | Reevaluación y actualización de la Matriz de Priorización Ponderada (60% Importancia / 40% Factibilidad). | 3 | 
| M2.0 | Desglose y reestructuración del Product Backlog en Épicas activas (EPIC-01, EPIC-02, EPIC-04 y Transversal). | 3 |
| N1.0 | Especificación del Diagrama de Casos de Uso actualizando los 4 roles (Administrador Central, Ventas CDU, Ventas Sociales y Ventas Matemáticas). | 5 |
| N2.0 | Refinamiento y consolidación del Diagrama de Clases UML (entidades comerciales, atributos, métodos, relaciones y asociatividades). | 5 | 
| N3.0 | Definición y modelado de la arquitectura de sistema cliente-servidor y base de datos centralizada. | 5 | 
| O1.0 | Actualización y refinamiento de la documentación técnica en Markdown (`producto.md`, `requisitos.md`, `proceso.md`, `metricas-y-bitacora.md`, `competencias.md`). | 3 | 
| O2.0 | Auditoría y control de evidencias mediante el tablero Kanban dinámico en GitHub Projects y gestión de PRs. | 3 | 
| P1.0 | Preparación de láminas y material gráfico de apoyo visual para la exposición final/avance de la Etapa 2. | 3 | 
| P2.0 | Ensayos y control del ritmo de presentación ajustado al tiempo límite (5 minutos). | 3 | 

**NOVIEMBRE**
| ID de tarea | Descripción | Tamaño | 
|---|---|---:|
|Q1.0|Organización inicial del repositorio de GitHub y definición de la estructura de carpetas.|3|
|R1.0|Levantamiento, especificación (RF/RNF) y validación de requisitos con cliente (FMAT / Boutique Central)|3|
|S1.0|BD, Auth y Permisos: Esquema de 7 tablas e índice en codigo_barras, seed.sql (3 bodegas, 4 usuarios por rol, ~10 productos), conexión (src/db/), login con contraseña cifrada y sesión, y control de permisos por rol.|5|
|T1.0|Inventario: clases Producto, Almacen e Inventario vía BaseDatos, alta de producto para CDU con código único (UNIQUE) y existencia inicial transaccional, consulta de inventario con filtro de sesión y traspasos transaccionales desde CDU (WHERE existencia >= n).|5|
|U1.0|POS: clases Venta, DetalleVenta y Pago, carrito en sesión con BigDecimal (subtotal, IVA 16 % y total), búsqueda por lector USB (Enter) y por nombre con sugerencias, pantalla de venta con validación de stock y cobro atómico (efectivo, tarjeta o Interuady).|5|
|V1.0|MVC, Interuady y Boleto: modelos, controladores, vistas, enrutador y arranque con variables JAGUAR_DB_* y /health; plantilla base y menú por rol (Permisos); CuentaPorCobrar y formulario obligatorio Interuady; pantalla de cuentas y liquidación atómica solo para Administrador Central (403 a otros roles); boleto térmico (80 mm) con subtotal, IVA 16 %, total e impresión.|5|
|W1.0|Documentación final: README.md con instrucciones de instalación y ejecución (Java 17, Maven, PostgreSQL 16 con Docker, variables JAGUAR_DB_*, schema.sql y seed.sql), usuarios de prueba por rol y actualización de bitácora y métricas (4 integrantes, 25 % cada uno).|3|
|X1.0|Validación conjunta de pruebas del sistema con participación de Product Owner, Scrum Master y todos los integrantes del proyecto.|5|
|Y1.0|Grabación, edición y entrega del video de la última entrega del proyecto.|3|

---

## 3. Consolidador de Contribución por Integrante

Para demostrar el cumplimiento equitativo del trabajo académico, del **porcentaje de esfuerzo** totales se distribuyen proporcionalmente entre los 5 integrantes:

| Integrante | Rol | % Contribución Calculado | 
| :--- | :--- | :---: | 
| **Axel** | Líder / Product Owner | **25%** | 
| **Mariana** | Scrum Master | **25%** | 
| **Rodrigo** | Diseñador | **25%** | 
| **Hiram** | Diseñador | **25%** | 
| **TOTAL** | **100%** | 

**Nota de Ajuste de Metodología (Control de Cambios):**  
*OCTUBRE*
Tras la baja formal de la integrante Jennifer, el equipo redistribuyó el 100% de la carga del proyecto entre los 5 miembros activos. Hiram asumio las tareas del área de diseño visual, reajustando los porcentajes de esfuerzo correspondientes para respaldar objetivamente la Métrica de Contribución Individual.
*NOVIEMBRE*
Tras la baja formal del integrante Salomón, el equipo redistribuyó el 100% de la carga del proyecto entre los 4 miembros activos, quedando cada integrante con una contribución equitativa del 25 %.