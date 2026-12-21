package org.jahiacommunity.modules.oauth.oidc;

import javax.servlet.http.HttpSession;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Optional;

/**
 * The OAuth {@code state} of one login: a random value bound to the HTTP session when the login
 * starts, and checked once when the identity provider calls back. The session also keeps the path
 * the user asked to return to, next to the state, so it never travels to the identity provider.
 * <p>
 * The state is never derived from the session id, so the authorization URL, the identity provider
 * logs and the browser history do not carry the session id.
 */
public final class OidcState {
    static final String SESSION_ATTRIBUTE = OidcState.class.getName() + ".state";
    static final String RETURN_PATH_ATTRIBUTE = OidcState.class.getName() + ".returnPath";

    private static final int STATE_BYTES = 32;
    private static final SecureRandom RANDOM = new SecureRandom();

    private OidcState() {
    }

    /**
     * Creates a new state for a login and keeps it in the session, replacing any previous login.
     *
     * @param session    the HTTP session of the user starting the login
     * @param returnPath the path to send the user to after the login, already checked, or null to
     *                   let the connector settings choose
     * @return the state to send to the identity provider
     */
    public static String create(HttpSession session, String returnPath) {
        byte[] bytes = new byte[STATE_BYTES];
        RANDOM.nextBytes(bytes);
        String state = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        session.setAttribute(SESSION_ATTRIBUTE, state);
        if (returnPath == null) {
            session.removeAttribute(RETURN_PATH_ATTRIBUTE);
        } else {
            session.setAttribute(RETURN_PATH_ATTRIBUTE, returnPath);
        }
        return state;
    }

    /**
     * Checks the state returned by the identity provider against the one kept in the session, and
     * removes the kept login, so a state is accepted at most once.
     *
     * @param session the HTTP session of the callback, may be null
     * @param state   the state parameter of the callback, may be null
     * @return the login, only when one was started in this session and the state matches it
     */
    public static Optional<Login> consume(HttpSession session, String state) {
        if (session == null) {
            return Optional.empty();
        }
        Object expected = session.getAttribute(SESSION_ATTRIBUTE);
        Object returnPath = session.getAttribute(RETURN_PATH_ATTRIBUTE);
        session.removeAttribute(SESSION_ATTRIBUTE);
        session.removeAttribute(RETURN_PATH_ATTRIBUTE);
        if (!(expected instanceof String) || state == null || state.isEmpty()
                || !MessageDigest.isEqual(((String) expected).getBytes(StandardCharsets.UTF_8),
                state.getBytes(StandardCharsets.UTF_8))) {
            return Optional.empty();
        }
        return Optional.of(new Login(returnPath instanceof String ? (String) returnPath : null));
    }

    /**
     * A login that a callback completes.
     */
    public static final class Login {
        private final String returnPath;

        private Login(String returnPath) {
            this.returnPath = returnPath;
        }

        /**
         * @return the path the user asked to return to, checked when the login started, or empty
         * to let the connector settings choose
         */
        public Optional<String> getReturnPath() {
            return Optional.ofNullable(returnPath);
        }
    }
}
