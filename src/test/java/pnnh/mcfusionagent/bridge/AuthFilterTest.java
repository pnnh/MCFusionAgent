package pnnh.mcfusionagent.bridge;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class AuthFilterTest {
    @Test
    void acceptsMatchingBearer() {
        assertTrue(AuthFilter.isAuthorized("Bearer secret-token", "secret-token"));
        assertTrue(AuthFilter.isAuthorized("bearer secret-token", "secret-token"));
    }

    @Test
    void rejectsMissingOrWrong() {
        assertFalse(AuthFilter.isAuthorized(null, "secret-token"));
        assertFalse(AuthFilter.isAuthorized("", "secret-token"));
        assertFalse(AuthFilter.isAuthorized("Bearer other", "secret-token"));
        assertFalse(AuthFilter.isAuthorized("Basic secret-token", "secret-token"));
        assertFalse(AuthFilter.isAuthorized("Bearer secret-token", null));
    }

    @Test
    void queryTokenFallback() {
        assertTrue(AuthFilter.isAuthorizedHeaderOrQuery(null, "abc", "abc"));
        assertFalse(AuthFilter.isAuthorizedHeaderOrQuery(null, "nope", "abc"));
        assertTrue(AuthFilter.isAuthorizedHeaderOrQuery("Bearer abc", "nope", "abc"));
    }
}
