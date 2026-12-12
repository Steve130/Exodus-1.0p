package exodus;

import exodus.aplicacion.ServicioProductos;
import exodus.aplicacion.ServicioMovimientos;
import exodus.infraestructura.ConexionMySql;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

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
    public ServicioMovimientos servicioMovimientos(ConexionMySql conexion) {
        return new ServicioMovimientos(conexion);
    }

    @Bean
    public ServicioProductos servicioProductos(ConexionMySql conexion) {
        return new ServicioProductos(conexion);
    }
}
