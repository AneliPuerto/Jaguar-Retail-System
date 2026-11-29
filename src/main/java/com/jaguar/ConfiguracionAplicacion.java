package com.jaguar;

import com.jaguar.dao.UsuarioDAO;
import com.jaguar.db.BaseDatos;
import com.jaguar.db.FabricaDataSource;
import com.jaguar.sesion.ServicioAutenticacion;
import javax.sql.DataSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Puente de inyección entre las clases JDBC existentes y los componentes web Spring. */
@Configuration
public class ConfiguracionAplicacion {

    @Bean
    DataSource dataSource() {
        return FabricaDataSource.desdeEntorno();
    }

    @Bean
    BaseDatos baseDatos(DataSource dataSource) {
        return new BaseDatos(dataSource);
    }

    @Bean
    UsuarioDAO usuarioDAO(BaseDatos baseDatos) {
        return new UsuarioDAO(baseDatos);
    }

    @Bean
    ServicioAutenticacion servicioAutenticacion(UsuarioDAO usuarioDAO) {
        return new ServicioAutenticacion(usuarioDAO);
    }
}
