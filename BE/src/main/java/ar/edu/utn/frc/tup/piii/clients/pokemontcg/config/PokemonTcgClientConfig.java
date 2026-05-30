package ar.edu.utn.frc.tup.piii.clients.pokemontcg.config;

import java.time.Duration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.client.RestClientCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * Wires the {@link RestClient} used by
 * {@link ar.edu.utn.frc.tup.piii.clients.pokemontcg.PokemonTcgClient}.
 *
 * <p>The bean is qualified with {@code pokemonTcgRestClient} so other future
 * external clients can have their own {@code RestClient} with different
 * timeouts/interceptors without colliding with this one.</p>
 */
@Configuration
@EnableConfigurationProperties(PokemonTcgProperties.class)
public class PokemonTcgClientConfig {

    @Bean("pokemonTcgRestClient")
    public RestClient pokemonTcgRestClient(PokemonTcgProperties props,
                                           RestClient.Builder builder,
                                           RestClientCustomizer... customizers) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofMillis(props.connectTimeoutMs()));
        factory.setReadTimeout(Duration.ofMillis(props.readTimeoutMs()));

        RestClient.Builder local = builder.clone()
                .baseUrl(props.baseUrl())
                .requestFactory(factory);
        for (RestClientCustomizer customizer : customizers) {
            customizer.customize(local);
        }
        return local.build();
    }
}
