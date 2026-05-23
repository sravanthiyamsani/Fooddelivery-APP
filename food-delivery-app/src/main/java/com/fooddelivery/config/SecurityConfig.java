package com.fooddelivery.config;

import com.fooddelivery.Security.JwtAuthenticationFilter;
import com.fooddelivery.Security.CustomUserDetailsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.builders.AuthenticationManagerBuilder;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Autowired
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Autowired
    private CustomUserDetailsService customUserDetailsService;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(HttpSecurity http) throws Exception {
        AuthenticationManagerBuilder authenticationManagerBuilder = http.getSharedObject(AuthenticationManagerBuilder.class);
        authenticationManagerBuilder
                .userDetailsService(customUserDetailsService)
                .passwordEncoder(passwordEncoder());
        return authenticationManagerBuilder.build();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(authz -> authz
                        // ==================== PUBLIC ENDPOINTS ====================
                        .requestMatchers("/api/auth/**").permitAll()

                        // Swagger/OpenAPI Documentation
                        .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/swagger-ui-custom.html").permitAll()
                        .requestMatchers("/v3/api-docs/**", "/v3/api-docs").permitAll()
                        .requestMatchers("/swagger-resources/**", "/webjars/**").permitAll()

                        // H2 Console (development only)
                        .requestMatchers("/h2-console/**").permitAll()

                        // ==================== ADMIN ENDPOINTS ====================
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")

                        // ==================== RESTAURANT ENDPOINTS (PUBLIC READ) ====================
                        .requestMatchers("GET", "/api/restaurants", "/api/restaurants/**").hasAnyRole("USER", "DRIVER", "ADMIN")

                        // ==================== MENU ENDPOINTS ====================
                        // Read: All authenticated users
                        .requestMatchers("GET", "/api/menu", "/api/menu/**").hasAnyRole("USER", "DRIVER", "ADMIN")
                        // Write: ADMIN only
                        .requestMatchers("POST", "/api/menu/**").hasRole("ADMIN")
                        .requestMatchers("PUT", "/api/menu/**").hasRole("ADMIN")
                        .requestMatchers("DELETE", "/api/menu/**").hasRole("ADMIN")

                        // ==================== USER ENDPOINTS ====================
                        .requestMatchers("/api/users/**").hasAnyRole("USER", "ADMIN")

                        // ==================== DRIVER ENDPOINTS ====================
                        // /me paths MUST come before /{id} paths
                        .requestMatchers("GET", "/api/drivers/me/profile").hasRole("DRIVER")
                        .requestMatchers("GET", "/api/drivers/me/orders").hasRole("DRIVER")
                        .requestMatchers("PUT", "/api/drivers/me/orders/{orderId}/status").hasRole("DRIVER")
                        .requestMatchers("POST", "/api/drivers/register").hasRole("DRIVER")
                        // Other driver endpoints
                        .requestMatchers("/api/drivers/**").hasAnyRole("DRIVER", "ADMIN")

                        // ==================== ORDER ENDPOINTS ====================
                        // CRITICAL: Assign driver is ADMIN ONLY
                        .requestMatchers("PUT", "/api/orders/{orderId}/assign-driver/{driverId}").hasRole("ADMIN")
                        // All other order operations
                        .requestMatchers("/api/orders/**").hasAnyRole("USER", "DRIVER", "ADMIN")

                        .anyRequest().authenticated()
                )
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        http.headers(headers -> headers.frameOptions(frameOptions -> frameOptions.disable()));

        return http.build();
    }
}