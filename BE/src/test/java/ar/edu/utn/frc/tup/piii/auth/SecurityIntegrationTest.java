package ar.edu.utn.frc.tup.piii.auth;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.security.web.FilterChainProxy;

/**
 * Verifies the {@code SecurityFilterChain} from end to end (#138):
 *
 * <ul>
 *   <li>protected endpoints reject unauthenticated callers with the API's
 *       {@code ErrorApi} JSON shape, not Spring Security's default HTML;</li>
 *   <li>{@code /actuator/health} stays open so CI's readiness gate keeps
 *       working (issue #7);</li>
 *   <li>the OpenAPI surface stays open so the FE can keep autogenerating types;</li>
 *   <li>{@code /api/v1/auth/**} is open so #139's register/login endpoints
 *       (not present yet) will not be shadowed by a 401.</li>
 * </ul>
 */
@SpringBootTest
@ActiveProfiles("test")
class SecurityIntegrationTest {

    @Autowired
    private WebApplicationContext webContext;

    @Autowired
    private FilterChainProxy springSecurityFilterChain;

    private MockMvc mockMvc;

    @org.junit.jupiter.api.BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webContext)
                .addFilter(springSecurityFilterChain)
                .build();
    }

    @Test
    @DisplayName("GET /api/v1/decks sin Bearer → 401 con body JSON ErrorApi")
    void protectedEndpoint_noBearer_returnsJsonUnauthorized() throws Exception {
        mockMvc.perform(get("/api/v1/decks"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.message", containsString("iniciar sesión")));
    }

    @Test
    @DisplayName("GET /actuator/health sin auth → 200 (gate de readiness para CI)")
    void actuatorHealth_isPublic() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("GET /v3/api-docs sin auth → 200 (FE autogenera tipos)")
    void openApiDocs_isPublic() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("GET /api/v1/auth/anything → NO da 401 (reservado para #139)")
    void authPathIsPublic_evenWhenRouteUnknown() throws Exception {
        // Sin endpoint mapeado todavía, Spring devuelve 404 — el punto es que
        // NO devuelve 401, lo que confirma que el matcher lo dejó pasar.
        mockMvc.perform(get("/api/v1/auth/anything"))
                .andExpect(status().isNotFound());
    }
}
