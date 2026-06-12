package ar.edu.utn.frc.tup.piii.configs;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * CORS configuration that lets browser-based clients (the Angular SPA) call the
 * REST API from a different origin.
 *
 * <p>The browser enforces the same-origin policy: a page served from
 * {@code http://localhost:4200} cannot read responses from
 * {@code http://localhost:8080} unless the API explicitly authorises that
 * origin via the {@code Access-Control-Allow-Origin} header. Without this, the
 * preflight {@code OPTIONS} request is rejected and the SPA only ever sees a
 * network error.</p>
 *
 * <p>Allowed origins are bound from {@code cors.allowed-origins} in
 * {@code application.yml} (comma-separated), defaulting to the local Angular
 * dev server. Override the property per environment for staging/production.</p>
 */
@Configuration
public class CorsConfig implements WebMvcConfigurer {

    /** Browser origins allowed to call the API (comma-separated). */
    @Value("${cors.allowed-origins:http://localhost:4200}")
    private String[] allowedOrigins;

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins(allowedOrigins)
                .allowedMethods("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS")
                .allowedHeaders("*");
    }
}
