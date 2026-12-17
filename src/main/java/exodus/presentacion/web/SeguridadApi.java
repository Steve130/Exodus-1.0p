package exodus.presentacion.web;

import exodus.aplicacion.ServicioAcceso;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;

@Configuration
public class SeguridadApi {
    @Bean
    @Order(1)
    public SecurityFilterChain cadenaSeguridadApi(HttpSecurity http, ProveedorAcceso proveedor,
            ServicioAcceso servicio) throws Exception {
        http.securityMatcher("/api/**").authenticationProvider(proveedor)
                .addFilterBefore(new FiltroSesion(servicio), AuthorizationFilter.class)
                .requestCache(cache -> cache.disable())
                .exceptionHandling(errores -> errores
                        .authenticationEntryPoint((s, r, e) -> mensaje(r, 401, "Inicie sesión."))
                        .accessDeniedHandler((s, r, e) -> mensaje(r, 403, "Permiso o token CSRF no válido.")))
                .authorizeHttpRequests(reglas -> reglas
                        .requestMatchers(HttpMethod.GET, "/api/csrf").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/acceso").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/inventario", "/api/productos/*").hasRole("CONSULTAR_INVENTARIO")
                        .requestMatchers(HttpMethod.POST, "/api/productos").hasRole("REGISTRAR_PRODUCTOS")
                        .requestMatchers(HttpMethod.PUT, "/api/productos/*").hasRole("EDITAR_PRODUCTOS")
                        .requestMatchers(HttpMethod.DELETE, "/api/productos/*").hasRole("ELIMINAR_PRODUCTOS")
                        .requestMatchers("/api/movimientos").hasRole("REGISTRAR_MOVIMIENTOS")
                        .requestMatchers(HttpMethod.GET, "/api/alertas").hasRole("CONSULTAR_ALERTAS")
                        .requestMatchers(HttpMethod.GET, "/api/reportes").hasRole("GENERAR_REPORTES")
                        .requestMatchers("/api/usuarios", "/api/usuarios/**").hasRole("GESTIONAR_USUARIOS")
                        .requestMatchers("/api/respaldos", "/api/respaldos/**").hasRole("GESTIONAR_RESPALDOS")
                        .requestMatchers(HttpMethod.GET, "/api/bitacora").hasRole("CONSULTAR_BITACORA")
                        .requestMatchers(HttpMethod.GET, "/api/catalogos").authenticated()
                        .anyRequest().denyAll())
                .formLogin(acceso -> acceso.loginPage("/api/csrf").loginProcessingUrl("/api/acceso")
                        .usernameParameter("correo").passwordParameter("clave")
                        .successHandler((s, r, a) -> mensaje(r, 200, "Autenticación satisfactoria."))
                        .failureHandler((s, r, e) -> mensaje(r,
                                e instanceof org.springframework.security.authentication.AuthenticationServiceException ? 503 : 401,
                                "No se pudo iniciar sesión.")))
                .logout(salida -> salida.logoutUrl("/api/salir")
                        .logoutSuccessHandler((s, r, a) -> mensaje(r, 200, "Sesión cerrada."))
                        .invalidateHttpSession(true).deleteCookies("JSESSIONID"))
                .sessionManagement(sesion -> sesion.sessionFixation().changeSessionId());
        return http.build();
    }

    static void mensaje(HttpServletResponse respuesta, int estado, String texto) throws IOException {
        respuesta.setStatus(estado);
        respuesta.setContentType("application/json;charset=UTF-8");
        respuesta.getWriter().write("{\"mensaje\":\"" + texto + "\"}");
    }
}
