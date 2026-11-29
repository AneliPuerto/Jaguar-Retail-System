package com.jaguar.pos.domain;

public record DatosInteruady(String dependencia, String cpResponsable, String solicitanteAutoriza) {
    public DatosInteruady {
        dependencia = validar("Departamento/Dependencia", dependencia);
        cpResponsable = validar("CP responsable del pago", cpResponsable);
        solicitanteAutoriza = validar("Solicitante/Autoriza", solicitanteAutoriza);
    }

    private static String validar(String campo, String valor) {
        if (valor == null || valor.isBlank()) throw new IllegalArgumentException(campo + " es obligatorio.");
        return valor.trim();
    }
}

