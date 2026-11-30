package cl.duoc.fichasocial.config;

import cl.duoc.fichasocial.security.JwtAuthFilter;
import cl.duoc.fichasocial.security.RespuestasSeguridad;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableMethodSecurity // activa @PreAuthorize en los controladores
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;
    private final RespuestasSeguridad respuestasSeguridad;

    @Value("${app.cors.origenes}")
    private String[] origenesPermitidos;

    public SecurityConfig(JwtAuthFilter jwtAuthFilter, RespuestasSeguridad respuestasSeguridad) {
        this.jwtAuthFilter = jwtAuthFilter;
        this.respuestasSeguridad = respuestasSeguridad;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                // API sin sesion de servidor: cada peticion trae su JWT.
                // CSRF se desactiva porque el access token va en un header (no en cookie);
                // la unica cookie (refresh) es SameSite=Strict y solo se manda a /api/v1/auth.
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(e -> e
                        .authenticationEntryPoint(respuestasSeguridad.sinAutenticacion())
                        .accessDeniedHandler(respuestasSeguridad.sinPermiso()))
                .authorizeHttpRequests(auth -> auth
                        // Swagger
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        // Login, registro y renovacion de token
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/login", "/api/v1/auth/registro",
                                "/api/v1/auth/refresh", "/api/v1/auth/logout").permitAll()
                        // Parte publica ("la tienda"): consultar una ficha por RUT y ver regiones
                        .requestMatchers(HttpMethod.GET, "/api/v1/fichas/{rut}").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/regiones", "/api/v1/regiones/{id}").permitAll()
                        // Listados de fichas: solo personal (admin y funcionario)
                        .requestMatchers(HttpMethod.GET, "/api/v1/fichas", "/api/v2/fichas")
                                .hasAnyRole("ADMIN", "FUNCIONARIO")
                        // Gestion de usuarios: solo admin
                        .requestMatchers("/api/v1/usuarios/**").hasRole("ADMIN")
                        // El resto necesita sesion; el rol fino se revisa con @PreAuthorize
                        .anyRequest().authenticated())
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    // El filtro JWT es un @Component, y Spring Boot registra solo cualquier Filter como filtro
    // del servidor. Eso haria que corriera dos veces (una fuera de Spring Security) y se perderia
    // la autenticacion. Con esto queda SOLO dentro de la cadena de seguridad.
    @Bean
    public FilterRegistrationBean<JwtAuthFilter> desactivarRegistroAutomatico(JwtAuthFilter filtro) {
        FilterRegistrationBean<JwtAuthFilter> registro = new FilterRegistrationBean<>(filtro);
        registro.setEnabled(false);
        return registro;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // Permite que el frontend (localhost:3000) llame a la API y mande la cookie del refresh
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.of(origenesPermitidos));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        config.setAllowCredentials(true);
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", config);
        return source;
    }
}
