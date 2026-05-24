package ar.edu.utn.frc.tup.piii.dtos.common;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class ErrorApiTest {

    @Test
    void builderAndGettersExposeAllFields() {
        ErrorApi error = ErrorApi.builder()
                .timestamp("2026-05-24T12:00:00")
                .status(404)
                .error("Not Found")
                .message("Card not found")
                .build();

        assertEquals("2026-05-24T12:00:00", error.getTimestamp());
        assertEquals(404, error.getStatus());
        assertEquals("Not Found", error.getError());
        assertEquals("Card not found", error.getMessage());
    }

    @Test
    void noArgsConstructorWithSetters() {
        ErrorApi error = new ErrorApi();
        error.setTimestamp("2026-05-24T12:00:00");
        error.setStatus(500);
        error.setError("Internal Server Error");
        error.setMessage("Unexpected failure");

        assertEquals(500, error.getStatus());
        assertEquals("Internal Server Error", error.getError());
    }

    @Test
    void allArgsConstructorEqualsHashCodeAndToString() {
        ErrorApi a = new ErrorApi("2026-05-24T12:00:00", 400, "Bad Request", "Invalid deck");
        ErrorApi b = new ErrorApi("2026-05-24T12:00:00", 400, "Bad Request", "Invalid deck");
        ErrorApi other = new ErrorApi("2026-05-24T12:00:00", 401, "Unauthorized", "No token");

        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertNotEquals(a, other);
        assertNotNull(a.toString());
    }
}
