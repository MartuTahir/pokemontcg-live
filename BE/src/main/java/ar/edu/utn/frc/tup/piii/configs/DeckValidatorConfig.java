package ar.edu.utn.frc.tup.piii.configs;

import ar.edu.utn.frc.tup.piii.decks.validation.DeckValidator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Exposes {@link DeckValidator} as a Spring bean. The validator is kept
 * deliberately Spring-free (pure domain logic) so the wiring happens here
 * instead of annotating the class itself.
 */
@Configuration
public class DeckValidatorConfig {

    @Bean
    public DeckValidator deckValidator() {
        return new DeckValidator();
    }
}
