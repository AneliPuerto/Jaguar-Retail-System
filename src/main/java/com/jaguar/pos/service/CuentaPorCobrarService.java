
package com.jaguar.pos.service;

import com.jaguar.modelo.CuentaPorCobrar;
import com.jaguar.pos.repository.CuentaPorCobrarJdbcRepository;
import com.jaguar.seguridad.Accion;
import com.jaguar.seguridad.Permisos;
import com.jaguar.sesion.Sesion;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CuentaPorCobrarService {

    private final CuentaPorCobrarJdbcRepository repositorio;
    private final Clock clock;

    @Autowired
    public CuentaPorCobrarService(CuentaPorCobrarJdbcRepository repositorio) {
        this(repositorio, Clock.systemUTC());
    }

    public CuentaPorCobrarService(
            CuentaPorCobrarJdbcRepository repositorio,
            Clock clock) {

        this.repositorio = repositorio;
        this.clock = clock;
    }

    public List<CuentaPorCobrar> listar(Sesion sesion) {

        if (sesion == null) {
            throw new IllegalArgumentException(
                    "Inicia sesión para consultar cuentas por cobrar.");
        }

        Permisos.exigir(sesion.getRol(), Accion.CONSULTAR_CUENTAS);

        return repositorio.listarTodas();
    }

    @Transactional
    public void liquidar(Sesion sesion, long cuentaId) {

        if (sesion == null) {
            throw new IllegalArgumentException(
                    "Inicia sesión para liquidar cuentas por cobrar.");
        }

        Permisos.exigir(sesion.getRol(), Accion.LIQUIDAR_CUENTA);

        if (cuentaId <= 0) {
            throw new IllegalArgumentException(
                    "Identificador de cuenta inválido.");
        }

        Instant ahora = Instant.now(clock);

        boolean actualizada = repositorio.liquidarSiPendiente(
                cuentaId,
                ahora);

        if (!actualizada) {
            throw new IllegalStateException(
                    "La cuenta ya fue liquidada o no existe en estado Pendiente.");
        }
    }
}
