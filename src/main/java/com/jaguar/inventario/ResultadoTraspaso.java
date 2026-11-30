package com.jaguar.inventario;

import com.jaguar.modelo.Almacen;

/** Respuesta de un traspaso confirmado, con las existencias resultantes en origen y destino. */
public record ResultadoTraspaso(
        String mensaje,
        int productoId,
        String producto,
        String codigoBarras,
        int cantidad,
        Almacen origen,
        int existenciaOrigen,
        Almacen destino,
        int existenciaDestino) { }
