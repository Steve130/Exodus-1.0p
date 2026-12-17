package exodus;

import exodus.aplicacion.ServicioProductos;
import exodus.aplicacion.ServicioAcceso;
import exodus.aplicacion.ServicioUsuarios;
import exodus.aplicacion.ServicioAlertas;
import exodus.aplicacion.ServicioMovimientos;
import exodus.aplicacion.ServicioReportes;
import exodus.infraestructura.ConexionMySql;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@org.springframework.scheduling.annotation.EnableScheduling
@SpringBootApplication
public class ExodusAplicacion {
    public static void main(String[] args) {
        SpringApplication.run(ExodusAplicacion.class, args);
    }

    @Bean
    public ConexionMySql conexionMySql(@Value("${EXODUS_DB_URL}") String url,
            @Value("${EXODUS_DB_USER}") String usuario,
            @Value("${EXODUS_DB_PASSWORD}") String clave) {
        return new ConexionMySql(url, usuario, clave);
    }

    @Bean
    public ServicioAcceso servicioAcceso(ConexionMySql conexion) {
        return new ServicioAcceso(conexion);
    }

    @Bean
    public ServicioUsuarios servicioUsuarios(ConexionMySql conexion) {
        return new ServicioUsuarios(conexion);
    }

    @Bean
    public ServicioMovimientos servicioMovimientos(ConexionMySql conexion) {
        return new ServicioMovimientos(conexion);
    }

    @Bean
    public ServicioAlertas servicioAlertas(ConexionMySql conexion) {
        return new ServicioAlertas(conexion);
    }

    @Bean
    public ApplicationRunner prepararAlertas(ServicioAlertas alertas) {
        return argumentos -> alertas.actualizarExistentes();
    }

    @Bean
    public ServicioProductos servicioProductos(ConexionMySql conexion) {
        return new ServicioProductos(conexion);
    }

    @Bean
    public ServicioReportes servicioReportes(ServicioProductos productos,
            ServicioMovimientos movimientos) {
        return new ServicioReportes(productos, movimientos);
    }
}
