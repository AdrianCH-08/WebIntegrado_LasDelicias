package com.delicias.webintegrado.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {


    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable()) // Deshabilitado, aunque es mejor habilitarlo en producción
                .authorizeHttpRequests(requests -> requests
                        // Rutas que SIEMPRE son accesibles (recursos, páginas públicas, login, registro)
                        .requestMatchers(
                                "/css/**", "/js/**", "/images/**", "/static/**",
                                "/", "/index", "/catalogo", "/registro", "/login", "/iniciarsesion", "/h2-console/**"
                        ).permitAll()

                        // Rutas que SÓLO requieren autenticación (carrito, checkout, perfil de usuario, etc.)
                        .requestMatchers("/carrito", "/perfil").authenticated()

                        // Cualquier otra solicitud que no esté arriba, la permitimos temporalmente.
                        // Lo ideal sería usar .anyRequest().authenticated()
                        .anyRequest().permitAll()
                )
                .formLogin(form -> form
                        .loginPage("/login") // Indica que usaremos la URL /login para el formulario
                        .loginProcessingUrl("/iniciarsesion") // La URL a donde se envía el formulario
                        .defaultSuccessUrl("/catalogo", true) // Redirige aquí después de un login exitoso
                        .failureUrl("/login?error") // URL a donde redirigir si el login falla
                        .permitAll()
                )
                .logout(logout -> logout
                        // Ahora usamos solo la URL para cerrar sesión, Spring Security 6+ lo maneja
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login?logout") // Redirige aquí después de cerrar sesión
                        .permitAll()
                );


        http.headers(headers -> headers.frameOptions(frameOptions -> frameOptions.sameOrigin()));

        return http.build();
    }
}