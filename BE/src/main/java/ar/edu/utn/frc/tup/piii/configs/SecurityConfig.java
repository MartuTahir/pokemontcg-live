package ar.edu.utn.frc.tup.piii.configs;

import ar.edu.utn.frc.tup.piii.auth.JwtAuthenticationFilter;
import ar.edu.utn.frc.tup.piii.auth.JwtService;
import ar.edu.utn.frc.tup.piii.auth.RestAuthenticationEntryPoint;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Spring Security wiring for the REST API (#138).
 *
 * <p>The API is fully stateless: no session cookies, no CSRF token, every
 * authenticated request carries a JWT in {@code Authorization: Bearer}. CORS
 * stays managed by {@link CorsConfig}; this config only restores Spring
 * Security's CORS integration so preflight requests reach the existing
 * configurer.</p>
 *
 * <p>Public endpoints (no token required):</p>
 * <ul>
 *   <li>{@code /api/v1/auth/**} — register/login, populated by #139.</li>
 *   <li>Swagger surface: {@code /swagger-ui/**}, {@code /swagger-ui.html},
 *       {@code /v3/api-docs/**}.</li>
 *   <li>{@code /actuator/health} — used by CI as the readiness gate.</li>
 * </ul>
 *
 * <p>Everything else requires authentication. Unauthenticated calls are
 * funnelled through {@link RestAuthenticationEntryPoint} so the 401 body keeps
 * the same {@code ErrorApi} shape as the rest of the API.</p>
 */
@Configuration
@RequiredArgsConstructor
public class SecurityConfig {

    @Bean
    public JwtAuthenticationFilter jwtAuthenticationFilter(JwtService jwtService) {
        return new JwtAuthenticationFilter(jwtService);
    }

    @Bean
    public RestAuthenticationEntryPoint restAuthenticationEntryPoint(ObjectMapper objectMapper) {
        return new RestAuthenticationEntryPoint(objectMapper);
    }

    @Bean
    @SuppressWarnings("PMD.SignatureDeclareThrowsException") // HttpSecurity.build() declares `throws Exception`; the signature is imposed by Spring Security.
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   JwtAuthenticationFilter jwtAuthenticationFilter,
                                                   RestAuthenticationEntryPoint restAuthenticationEntryPoint)
            throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(cors -> { })
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/api/v1/auth/**",
                                "/swagger-ui/**",
                                "/swagger-ui.html",
                                "/v3/api-docs/**",
                                "/actuator/health",
                                // STOMP handshake (#215). El JWT no viaja en el handshake HTTP
                                // sino en el frame CONNECT; el JwtChannelInterceptor valida
                                // la conexión recién ahí. Si pidiéramos auth a nivel HTTP
                                // bloquearíamos el upgrade antes de poder leer el token.
                                "/ws/**",
                                "/error"
                        ).permitAll()
                        .anyRequest().authenticated())
                .exceptionHandling(eh -> eh.authenticationEntryPoint(restAuthenticationEntryPoint))
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
