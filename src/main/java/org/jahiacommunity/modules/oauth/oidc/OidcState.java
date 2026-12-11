package org.jahiacommunity.modules.oauth.oidc;

import javax.servlet.http.HttpSession;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * The OAuth {@code state} of one login: a random value bound to the HTTP session when the login
 * starts, and checked once when the identity provider calls back.
 * <p>
 * The state is never derived from the session id, so the authorization URL, the identity provider
 * logs and the browser history do not carry the session id.
 */
public final class OidcState {
    static final String SESSION_ATTRIBUTE = OidcState.class.getName() + ".state";

    private static final int STATE_BYTES = 32;
    private static final SecureRandom RANDOM = new SecureRandom();

    private OidcState() {
    }

    /**
     * Creates a new state for a login and keeps it in the session, replacing any previous one.
     *
     * @param session the HTTP session of the user starting the login
     * @return the state to send to the identity provider
     */
    public static String create(HttpSession session) {
        byte[] bytes = new byte[STATE_BYTES];
        RANDOM.nextBytes(bytes);
        String state = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        session.setAttribute(SESSION_ATTRIBUTE, state);
        return state;
    }

    /**
     * Checks the state returned by the identity provider against the one kept in the session, and
     * removes the kept state, so a state is accepted at most once.
     *
     * @param session the HTTP session of the callback, may be null
     * @param state   the state parameter of the callback, may be null
     * @return true only when a login was started in this session and the state matches it
     */
    public static boolean consume(HttpSession session, String state) {
        if (session == null) {
            return false;
        }
        Object expected = session.getAttribute(SESSION_ATTRIBUTE);
        session.removeAttribute(SESSION_ATTRIBUTE);
        if (!(expected instanceof String) || state == null || state.isEmpty()) {
            return false;
        }
        return MessageDigest.isEqual(((String) expected).getBytes(StandardCharsets.UTF_8),
                state.getBytes(StandardCharsets.UTF_8));
    }
}
