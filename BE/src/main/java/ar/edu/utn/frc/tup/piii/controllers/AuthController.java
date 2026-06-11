package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.auth.AuthResponse;
import ar.edu.utn.frc.tup.piii.dtos.auth.LoginRequest;
import ar.edu.utn.frc.tup.piii.dtos.auth.RegisterRequest;
import ar.edu.utn.frc.tup.piii.dtos.common.ErrorApi;
import ar.edu.utn.frc.tup.piii.services.auth.AuthService;
import ar.edu.utn.frc.tup.piii.services.exceptions.InvalidCredentialsException;
import ar.edu.utn.frc.tup.piii.services.exceptions.UsernameAlreadyTakenException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public endpoints that issue JWTs (#139).
 *
 * <p>Register performs auto-login: the response of {@code POST /register} and
 * {@code POST /login} is identical so the FE keeps a single token-handling
 * path.</p>
 *
 * <p>Authentication failures share the same message and are translated by the
 * local advice below so unrelated {@code @WebMvcTest} slices do not need to
 * bring up this controller's collaborators.</p>
 */
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Auth", description = "Public endpoints that issue JWTs")
// Clears the global bearerAuth requirement (SpringDocConfig) for these public
// endpoints, so Swagger does not show register/login as if they needed a token.
@SecurityRequirements
public class AuthController {

    private final AuthService authService;

    @Operation(
            operationId = "register",
            summary = "Register a new user and return a JWT (auto-login)",
            description = "Creates the user with a BCrypt-hashed password and "
                    + "immediately issues a JWT so the FE has a single token-handling path."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "User created and authenticated",
                    content = @Content(schema = @Schema(implementation = AuthResponse.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Malformed request (missing fields, out-of-range length)",
                    content = @Content(schema = @Schema(implementation = ErrorApi.class))
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "Username already taken",
                    content = @Content(schema = @Schema(implementation = ErrorApi.class))
            )
    })
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@RequestBody @Valid RegisterRequest request) {
        return authService.register(request);
    }

    @Operation(
            operationId = "login",
            summary = "Exchange username + password for a JWT",
            description = "Verifies credentials against the BCrypt hash and issues a "
                    + "signed JWT. The failure response is intentionally identical for "
                    + "unknown usernames and wrong passwords to prevent enumeration."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Credentials accepted",
                    content = @Content(schema = @Schema(implementation = AuthResponse.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Malformed request",
                    content = @Content(schema = @Schema(implementation = ErrorApi.class))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Invalid credentials",
                    content = @Content(schema = @Schema(implementation = ErrorApi.class))
            )
    })
    @PostMapping("/login")
    public AuthResponse login(@RequestBody @Valid LoginRequest request) {
        return authService.login(request);
    }

    // -----------------------------------------------------------------
    // Local exception handlers — scoped to this controller, matching the
    // DeckController convention.
    // -----------------------------------------------------------------

    @ExceptionHandler(UsernameAlreadyTakenException.class)
    public ResponseEntity<ErrorApi> handleUsernameTaken(UsernameAlreadyTakenException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(errorApi(HttpStatus.CONFLICT, ex.getMessage()));
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<ErrorApi> handleInvalidCredentials(InvalidCredentialsException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(errorApi(HttpStatus.UNAUTHORIZED, ex.getMessage()));
    }

    private static ErrorApi errorApi(HttpStatus status, String message) {
        return ErrorApi.builder()
                .timestamp(Instant.now().toString())
                .status(status.value())
                .error(status.getReasonPhrase())
                .message(message)
                .build();
    }
}
