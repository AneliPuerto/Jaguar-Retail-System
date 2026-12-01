package com.jaguar.db;

import com.jaguar.dao.UsuarioDAO;
import com.jaguar.dao.AlmacenDAO;
import com.jaguar.dao.InventarioDAO;
import com.jaguar.dao.ProductoDAO;
import com.jaguar.inventario.ServicioInventario;
import com.jaguar.sesion.ServicioAutenticacion;
import javax.sql.DataSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;

/** Beans compartidos: pool de conexiones, acceso a datos, transacciones y autenticación. */
@Configuration
@EnableTransactionManagement
public class ConfiguracionAplicacion {

    @Bean
    public DataSource dataSource() {
        return FabricaDataSource.desdeEntorno();
    }

    @Bean
    public JdbcTemplate jdbcTemplate(DataSource dataSource) {
        return new JdbcTemplate(dataSource);
    }

    /**
     * Sin este gestor, {@code @Transactional} no hace nada (Aplicacion excluye la autoconfiguración):
     * la venta, su detalle y su cuenta por cobrar se guardarían por separado.
     */
    @Bean
    public PlatformTransactionManager transactionManager(DataSource dataSource) {
        return new DataSourceTransactionManager(dataSource);
    }

    @Bean
    public BaseDatos baseDatos(DataSource dataSource) {
        return new BaseDatos(dataSource);
    }

    @Bean
    public UsuarioDAO usuarioDAO(BaseDatos baseDatos) {
        return new UsuarioDAO(baseDatos);
    }

    @Bean
    public ServicioAutenticacion servicioAutenticacion(UsuarioDAO usuarioDAO) {
        return new ServicioAutenticacion(usuarioDAO);
    }

    @Bean
    public ProductoDAO productoDAO(BaseDatos baseDatos) {
        return new ProductoDAO(baseDatos);
    }

    @Bean
    public AlmacenDAO almacenDAO(BaseDatos baseDatos) {
        return new AlmacenDAO(baseDatos);
    }

    @Bean
    public InventarioDAO inventarioDAO(BaseDatos baseDatos) {
        return new InventarioDAO(baseDatos);
    }

    @Bean
    public ServicioInventario servicioInventario(BaseDatos baseDatos, ProductoDAO productoDAO,
                                                 AlmacenDAO almacenDAO, InventarioDAO inventarioDAO) {
        return new ServicioInventario(baseDatos, productoDAO, almacenDAO, inventarioDAO);
    }
}
