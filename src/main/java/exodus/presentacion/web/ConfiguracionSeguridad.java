package exodus.presentacion.web;

import exodus.aplicacion.ServicioAcceso;
import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;

@Configuration
public class ConfiguracionSeguridad {
    @Bean
    @org.springframework.core.annotation.Order(2)
    public SecurityFilterChain seguridad(HttpSecurity http, ProveedorAcceso proveedor, ServicioAcceso servicio) throws Exception {
        http.authenticationProvider(proveedor)
                .addFilterBefore(new FiltroSesion(servicio), AuthorizationFilter.class)
                .exceptionHandling(errores -> errores.accessDeniedHandler((solicitud, respuesta, error) -> {
                    respuesta.setStatus(403);
                    solicitud.setAttribute("error", "No tienes permisos para acceder a esta sección.");
                    solicitud.getRequestDispatcher("/WEB-INF/vistas/error.jsp").forward(solicitud, respuesta);
                }))
                .authorizeHttpRequests(reglas -> reglas
                        .dispatcherTypeMatchers(DispatcherType.FORWARD, DispatcherType.ERROR).permitAll()
                        .requestMatchers("/acceso", "/estilos.css", "/acceso.js", "/exodus-icon.svg",
                                "/exodus-icon-64.png", "/exodus-icon-512.png", "/vendor/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/").authenticated()
                        .requestMatchers(HttpMethod.GET, "/productos", "/inventario").hasRole("CONSULTAR_INVENTARIO")
                        .requestMatchers(HttpMethod.POST, "/productos").hasAnyRole("REGISTRAR_PRODUCTOS",
                                "EDITAR_PRODUCTOS", "ELIMINAR_PRODUCTOS")
                        .requestMatchers("/usuarios").hasRole("GESTIONAR_USUARIOS")
                        .requestMatchers("/movimientos", "/movimientos.js").hasRole("REGISTRAR_MOVIMIENTOS")
                        .requestMatchers(HttpMethod.GET, "/alertas").hasRole("CONSULTAR_ALERTAS")
                        .requestMatchers(HttpMethod.GET, "/reportes", "/reportes/descargar").hasRole("GENERAR_REPORTES")
                        .requestMatchers(HttpMethod.GET, "/bitacora").hasRole("CONSULTAR_BITACORA")
                        .requestMatchers(HttpMethod.GET, "/respaldos", "/respaldos/descargar").hasRole("GESTIONAR_RESPALDOS")
                        .requestMatchers(HttpMethod.POST, "/respaldos").hasRole("GESTIONAR_RESPALDOS")
                        .anyRequest().denyAll())
                .formLogin(acceso -> acceso.loginPage("/acceso").loginProcessingUrl("/acceso")
                        .usernameParameter("correo").passwordParameter("clave")
                        .defaultSuccessUrl("/", true).failureUrl("/acceso?error"))
                .logout(salida -> salida.logoutUrl("/salir").logoutSuccessUrl("/acceso?salida")
                        .invalidateHttpSession(true).deleteCookies("JSESSIONID"))
                .sessionManagement(sesion -> sesion.sessionFixation().changeSessionId());
        // Spring Security comprueba el token CSRF de los formularios antes de ejecutar los controladores.
        return http.build();
    }
}
