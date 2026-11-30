package com.jaguar.inventario;

/**
 * Datos del formulario de traspaso (Tarea 2.4). El almacén de origen no se recibe del cliente:
 * siempre es el almacén asignado en la sesión del CDU.
 */
public record SolicitudTraspaso(Integer productoId, Integer almacenDestinoId, Integer cantidad) { }
