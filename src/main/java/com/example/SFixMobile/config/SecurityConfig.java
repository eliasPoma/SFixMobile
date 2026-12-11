package com.example.SFixMobile.config;

import com.example.SFixMobile.security.JwtAuthenticationFilter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.http.HttpMethod;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import java.util.Arrays;
import java.util.List;

@Configuration
public class SecurityConfig {
    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final String corsAllowedOrigins;

    public SecurityConfig(
        JwtAuthenticationFilter jwtAuthenticationFilter,
        @Value("${cors.allowed-origins:http://localhost:5173,http://127.0.0.1:5173,https://*.vercel.app}") String corsAllowedOrigins
    ) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.corsAllowedOrigins = corsAllowedOrigins;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http.csrf(csrf -> csrf.disable())
            .cors(Customizer.withDefaults())
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/auth/login").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/public/seguimiento/**").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/webhooks/mercadopago").permitAll()
                .requestMatchers("/api/usuarios/**").hasAuthority("ROLE_ADMINISTRADOR")
                .requestMatchers("/api/dashboard/**")
                    .hasAnyAuthority("ROLE_ADMINISTRADOR", "DASHBOARD")
                .requestMatchers(HttpMethod.GET, "/api/clientes/**")
                    .hasAnyAuthority("ROLE_ADMINISTRADOR", "CLIENTS")
                .requestMatchers(HttpMethod.POST, "/api/clientes/**")
                    .hasAnyAuthority("ROLE_ADMINISTRADOR", "CLIENTS")
                .requestMatchers(HttpMethod.PUT, "/api/clientes/**")
                    .hasAnyAuthority("ROLE_ADMINISTRADOR", "CLIENTS")
                .requestMatchers(HttpMethod.DELETE, "/api/clientes/**")
                    .hasAnyAuthority("ROLE_ADMINISTRADOR", "CLIENTS")
                .requestMatchers(HttpMethod.GET, "/api/ordenes/*/repuestos/**")
                    .hasAnyAuthority("ROLE_ADMINISTRADOR", "PARTS_ASSIGNMENT")
                .requestMatchers(HttpMethod.POST, "/api/ordenes/*/repuestos/**")
                    .hasAnyAuthority("ROLE_ADMINISTRADOR", "PARTS_ASSIGNMENT")
                .requestMatchers(HttpMethod.DELETE, "/api/ordenes/*/repuestos/**")
                    .hasAnyAuthority("ROLE_ADMINISTRADOR", "PARTS_ASSIGNMENT")
                .requestMatchers(HttpMethod.GET, "/api/ordenes/**")
                    .hasAnyAuthority("ROLE_ADMINISTRADOR", "ORDERS")
                .requestMatchers(HttpMethod.PATCH, "/api/ordenes/*/estado")
                    .hasAnyAuthority("ROLE_ADMINISTRADOR", "ORDERS")
                .requestMatchers(HttpMethod.POST, "/api/ordenes/**")
                    .hasAuthority("ROLE_ADMINISTRADOR")
                .requestMatchers(HttpMethod.PUT, "/api/ordenes/**")
                    .hasAuthority("ROLE_ADMINISTRADOR")
                .requestMatchers(HttpMethod.DELETE, "/api/ordenes/**")
                    .hasAuthority("ROLE_ADMINISTRADOR")
                .requestMatchers(HttpMethod.GET, "/api/repuestos/**")
                    .hasAnyAuthority("ROLE_ADMINISTRADOR", "INVENTORY_READ", "PARTS_ASSIGNMENT")
                .requestMatchers("/api/repuestos/**")
                    .hasAnyAuthority("ROLE_ADMINISTRADOR", "INVENTORY_ADMIN")
                .requestMatchers("/api/cobros/**")
                    .hasAnyAuthority("ROLE_ADMINISTRADOR", "PAYMENTS")
                .requestMatchers("/api/**").denyAll()
                .anyRequest().permitAll());
        http.addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        List<String> patterns = Arrays.stream(corsAllowedOrigins.split(","))
            .map(String::trim)
            .filter(origin -> !origin.isEmpty())
            .toList();
        config.setAllowedOriginPatterns(patterns);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
