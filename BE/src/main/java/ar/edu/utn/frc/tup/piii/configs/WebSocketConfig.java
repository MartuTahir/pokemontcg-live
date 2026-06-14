package ar.edu.utn.frc.tup.piii.configs;

import ar.edu.utn.frc.tup.piii.auth.JwtChannelInterceptor;
import ar.edu.utn.frc.tup.piii.auth.JwtService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

/**
 * STOMP broker wiring (#215) — base de Fase 5.
 *
 * <p>Habilita el endpoint {@code /ws} con fallback SockJS y un simple broker en
 * memoria con los prefijos de la convención Spring:</p>
 *
 * <ul>
 *   <li>{@code /topic} — broadcast (todos los suscriptos a la partida).</li>
 *   <li>{@code /queue} — colas privadas.</li>
 *   <li>{@code /user} — destinos per-usuario; Spring rutea al cliente cuyo
 *       {@code Principal.getName()} coincide con el id en la URL.</li>
 *   <li>{@code /app} — mensajes entrantes del cliente (los toma un
 *       {@code @MessageMapping}).</li>
 * </ul>
 *
 * <p>La autenticación es responsabilidad de {@link JwtChannelInterceptor}: lee el
 * Bearer del frame {@code CONNECT}, lo valida contra el {@link JwtService} y
 * deja el {@code Principal} bindeado para todos los frames posteriores. El
 * handshake HTTP de {@code /ws} queda en {@code permitAll} en {@code
 * SecurityConfig}; sin eso, Spring Security rechazaría el upgrade antes de que
 * el interceptor pueda leer el token.</p>
 *
 * <p>El {@link TaskScheduler} habilita heartbeats del simple broker — sin él,
 * conexiones rotas (ej. wifi caído sin TCP RST) tardarían en detectarse. Se
 * configura 10s en ambos sentidos para alinear con los defaults de los
 * clientes STOMP browser (incluido el FE de Fase 5).</p>
 */
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    private static final long[] HEARTBEAT_INTERVALS_MS = {10_000L, 10_000L};

    private final JwtService jwtService;
    private final String[] allowedOrigins;

    public WebSocketConfig(JwtService jwtService,
                           @Value("${cors.allowed-origins:http://localhost:4200}") String[] allowedOrigins) {
        this.jwtService = jwtService;
        this.allowedOrigins = allowedOrigins.clone();
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws")
                // CORS: leemos la misma key de cors.allowed-origins que usa el
                // CorsConfig para REST, así una única env var controla los dos.
                // Patterns (no Origins) para que SockJS acepte el preflight con
                // credentials habilitado (Spring 6 ya no soporta "*" con creds).
                .setAllowedOriginPatterns(allowedOrigins)
                .withSockJS();
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.enableSimpleBroker("/topic", "/queue")
                .setHeartbeatValue(HEARTBEAT_INTERVALS_MS)
                .setTaskScheduler(heartbeatScheduler());
        registry.setApplicationDestinationPrefixes("/app");
        registry.setUserDestinationPrefix("/user");
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(new JwtChannelInterceptor(jwtService));
    }

    @Bean
    public TaskScheduler heartbeatScheduler() {
        ThreadPoolTaskScheduler scheduler = new ThreadPoolTaskScheduler();
        scheduler.setPoolSize(1);
        scheduler.setThreadNamePrefix("ws-heartbeat-");
        scheduler.initialize();
        return scheduler;
    }
}
