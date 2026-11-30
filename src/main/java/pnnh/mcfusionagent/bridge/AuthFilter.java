package pnnh.mcfusionagent.bridge;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * Bearer token checks for protected HTTP endpoints.
 */
public final class AuthFilter {
    private AuthFilter() {}

    /**
     * @param authorizationHeader raw {@code Authorization} header value, may be null
     * @param expectedToken       process token
     * @return true if the header carries a matching bearer token
     */
    public static boolean isAuthorized(String authorizationHeader, String expectedToken) {
        if (expectedToken == null || expectedToken.isEmpty()) {
            return false;
        }
        String presented = extractBearer(authorizationHeader);
        if (presented == null) {
            return false;
        }
        return constantTimeEquals(presented, expectedToken);
    }

    public static String extractBearer(String authorizationHeader) {
        if (authorizationHeader == null) {
            return null;
        }
        String trimmed = authorizationHeader.trim();
        if (trimmed.length() < 8 || !trimmed.regionMatches(true, 0, "Bearer ", 0, 7)) {
            return null;
        }
        String token = trimmed.substring(7).trim();
        return token.isEmpty() ? null : token;
    }

    /** Also accepts {@code ?token=} for MCP clients that cannot set headers easily. */
    public static boolean isAuthorizedHeaderOrQuery(String authorizationHeader, String queryToken, String expectedToken) {
        if (isAuthorized(authorizationHeader, expectedToken)) {
            return true;
        }
        if (queryToken == null || queryToken.isEmpty() || expectedToken == null) {
            return false;
        }
        return constantTimeEquals(queryToken, expectedToken);
    }

    static boolean constantTimeEquals(String a, String b) {
        byte[] x = a.getBytes(StandardCharsets.UTF_8);
        byte[] y = b.getBytes(StandardCharsets.UTF_8);
        if (x.length != y.length) {
            return false;
        }
        return MessageDigest.isEqual(x, y);
    }
}
