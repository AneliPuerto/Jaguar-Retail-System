# Casos de uso — Jaguar Retail System

Este documento describe los casos de uso representados en el diagrama actualizado. El sistema cubre ventas presenciales, inventario por bodega, traspasos y cuentas por cobrar de Interuady. El alcance no incluye comercio electrónico.

![Diagrama de casos de uso de Jaguar Retail System](Casos-de-uso.png)

## Actores y alcance

| Actor | Alcance según el diagrama |
| --- | --- |
| Ventas Sociales | Inicia sesión, vende y consulta o gestiona el inventario de su propia unidad. |
| Ventas Matemáticas | Inicia sesión, vende y consulta o gestiona el inventario de su propia unidad. |
| Ventas CDU | Inicia sesión y vende. También consulta el inventario consolidado y administra productos y existencias de distintos puntos de venta. Opera con la bodega `AlmacenCentral`, que es una bodega y no un rol. |
| Administrador Central | Puede realizar todos los casos de uso, incluida la consulta y gestión global del inventario y la administración de cuentas por cobrar. No tiene una bodega asignada. |
| Lector USB de código de barras | Actor externo que introduce el código en el campo de búsqueda; funciona como teclado (*keyboard wedge*). |

## CU-01 — Registrar una venta en mostrador

**Actores:** Ventas Sociales, Ventas Matemáticas, Ventas CDU y Administrador Central.

**Descripción:** Registra una venta presencial mediante búsqueda por código de barras o nombre, cálculo de importes, cobro, actualización de existencias y emisión del ticket.

### Flujo principal

1. El actor inicia sesión.
2. Busca un producto por código de barras o por nombre. El lector USB puede introducir el código y enviar Enter.
3. El sistema presenta el producto encontrado y su precio.
4. El actor agrega el producto al carrito y puede cambiar cantidades o quitar productos.
5. El sistema valida que haya existencias suficientes en la bodega donde se realiza la venta.
6. El actor cobra la venta.
7. El sistema calcula subtotal, IVA (16 %) y total.
8. En una sola operación, el sistema registra la venta y su detalle y descuenta las existencias de la bodega de venta.
9. El sistema emite el ticket.

### Alternativas y errores

- Si no se encuentra el producto, el sistema informa que no está disponible.
- Si la cantidad solicitada supera las existencias, el sistema impide continuar con el cobro.
- Si falla el registro o el descuento de existencias, se revierte la operación para evitar una venta parcial.
- Si el cobro usa Interuady, se ejecuta el CU-02 antes de completar la venta.

## CU-02 — Cobrar con Interuady

**Actor:** Cualquier actor autorizado para registrar ventas.

**Relación:** Extiende el cobro cuando se selecciona Interuady.

### Flujo principal

1. Durante el cobro, el actor selecciona Interuady.
2. El sistema solicita dependencia, CP responsable y solicitante/autoriza.
3. El actor captura los tres datos.
4. El sistema valida que estén completos.
5. Al confirmar la venta, registra la cuenta por cobrar asociada a la venta y actualiza existencias dentro de la misma transacción.

### Alternativas y errores

- Si falta algún dato obligatorio, el sistema no confirma la venta y solicita completarlo.
- Si falla la transacción, no se registra la venta ni la cuenta por cobrar y no se descuenta inventario.

## CU-03 — Consultar inventario consolidado

**Actores:** Ventas CDU y Administrador Central.

**Descripción:** Presenta existencias organizadas por producto y bodega, con cantidades por punto de venta y total consolidado.

### Flujo principal

1. El actor autenticado abre la consulta de inventario.
2. El sistema presenta las existencias de las bodegas permitidas para el actor.
3. El actor puede localizar productos por código de barras o nombre.

**Regla de acceso:** Ventas Sociales y Ventas Matemáticas consultan el inventario de su propia unidad. El Administrador Central y Ventas CDU pueden consultar el inventario consolidado.

## CU-04 — Administrar productos y existencias

**Actores:** Ventas CDU y Administrador Central.

**Descripción:** Permite agregar productos y existencias, actualizar cantidades y dar de baja existencias en los distintos puntos de venta.

### Flujo principal

1. El actor abre la gestión de inventario.
2. Selecciona el producto y la bodega o punto de venta.
3. Registra un producto o elige una operación para agregar, actualizar o dar de baja existencias.
4. El sistema valida los datos y permisos para la bodega seleccionada.
5. El sistema guarda el cambio y refleja las cantidades actualizadas en la consulta de inventario.

**Regla de acceso:** Ventas CDU puede administrar el inventario de distintos puntos de venta; el Administrador Central puede administrar inventario en cualquier bodega. Las unidades Sociales y Matemáticas se limitan a su propia unidad.

## CU-05 — Realizar traspaso entre bodegas

**Actores:** Ventas CDU y Administrador Central.

**Descripción:** Mueve existencias de una bodega de origen a una bodega destino.

### Flujo principal

1. El actor elige producto, origen, destino y cantidad.
2. El sistema valida que origen y destino sean distintos, que la cantidad sea mayor que cero y que exista stock suficiente.
3. En una sola transacción, el sistema resta la cantidad de la bodega origen y la suma en la bodega destino.
4. El sistema confirma el traspaso y muestra las existencias resultantes.

### Alternativas y errores

- Si falta stock o falla cualquiera de los cambios, se revierte el traspaso completo.
- Ventas CDU opera con `AlmacenCentral` y puede abastecer otros puntos de venta. El Administrador Central puede gestionar traspasos entre bodegas según sus permisos globales.

## CU-06 — Consultar y liquidar cuentas por cobrar

**Actor:** Administrador Central.

**Descripción:** Permite consultar las cuentas creadas por ventas Interuady y registrar su liquidación.

### Flujo principal

1. El Administrador Central abre el módulo de cuentas por cobrar.
2. Consulta las cuentas y sus estados.
3. Selecciona una cuenta pendiente y confirma la liquidación.
4. El sistema registra el cambio de estado y la fecha correspondiente.

**Regla de acceso:** La liquidación está restringida al Administrador Central.

## Notas de alcance

- `Ventas CDU` es un actor/rol de usuario. `AlmacenCentral` es una bodega. No son sinónimos.
- El Administrador Central no tiene una bodega propia; selecciona la bodega sobre la que opera.
- Las relaciones `<<include>>` y `<<extend>>` del diagrama representan pasos incluidos y flujos condicionales, respectivamente.
