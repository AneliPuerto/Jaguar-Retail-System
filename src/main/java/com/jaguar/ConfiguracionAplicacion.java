package com.jaguar;

import com.jaguar.dao.AlmacenDAO;
import com.jaguar.dao.InventarioDAO;
import com.jaguar.dao.ProductoDAO;
import com.jaguar.dao.UsuarioDAO;
import com.jaguar.db.BaseDatos;
import com.jaguar.db.FabricaDataSource;
import com.jaguar.inventario.ServicioInventario;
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

    // Tarea 2: inventario. Toda la persistencia pasa por la misma BaseDatos.

    @Bean
    ProductoDAO productoDAO(BaseDatos baseDatos) {
        return new ProductoDAO(baseDatos);
    }

    @Bean
    AlmacenDAO almacenDAO(BaseDatos baseDatos) {
        return new AlmacenDAO(baseDatos);
    }

    @Bean
    InventarioDAO inventarioDAO(BaseDatos baseDatos) {
        return new InventarioDAO(baseDatos);
    }

    @Bean
    ServicioInventario servicioInventario(BaseDatos baseDatos, ProductoDAO productoDAO, AlmacenDAO almacenDAO,
                                          InventarioDAO inventarioDAO) {
        return new ServicioInventario(baseDatos, productoDAO, almacenDAO, inventarioDAO);
    }
}
