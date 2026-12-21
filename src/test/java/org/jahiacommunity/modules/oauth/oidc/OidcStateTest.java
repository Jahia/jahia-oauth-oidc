package org.jahiacommunity.modules.oauth.oidc;

import org.junit.Test;

import javax.servlet.http.HttpSession;
import java.util.Optional;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class OidcStateTest {

    @Test
    public void stateIsRandomAndNotTheSessionId() {
        HttpSession session = FakeSession.create("SESSION-ID");
        String first = OidcState.create(session, null);
        String second = OidcState.create(session, null);
        assertNotEquals("SESSION-ID", first);
        assertNotEquals(first, second);
        // 32 random bytes, base64url without padding
        assertEquals(43, first.length());
    }

    @Test
    public void matchingStateIsAcceptedOnce() {
        HttpSession session = FakeSession.create("SESSION-ID");
        String state = OidcState.create(session, null);
        assertTrue(OidcState.consume(session, state).isPresent());
        assertNull(session.getAttribute(OidcState.SESSION_ATTRIBUTE));
        assertFalse("a state must not be replayed", OidcState.consume(session, state).isPresent());
    }

    @Test
    public void missingStateIsRejected() {
        HttpSession session = FakeSession.create("SESSION-ID");
        OidcState.create(session, null);
        assertFalse(OidcState.consume(session, null).isPresent());
        assertFalse(OidcState.consume(session, "").isPresent());
    }

    @Test
    public void missingStateConsumesTheKeptOne() {
        HttpSession session = FakeSession.create("SESSION-ID");
        String state = OidcState.create(session, null);
        assertFalse(OidcState.consume(session, null).isPresent());
        assertFalse("a failed callback ends the login", OidcState.consume(session, state).isPresent());
    }

    @Test
    public void wrongStateIsRejected() {
        HttpSession session = FakeSession.create("SESSION-ID");
        OidcState.create(session, null);
        assertFalse(OidcState.consume(session, "unknown-state").isPresent());
    }

    @Test
    public void sessionIdIsNotAcceptedAsState() {
        HttpSession session = FakeSession.create("SESSION-ID");
        OidcState.create(session, null);
        assertFalse(OidcState.consume(session, "SESSION-ID").isPresent());
    }

    @Test
    public void callbackWithoutStartedLoginIsRejected() {
        assertFalse(OidcState.consume(FakeSession.create("SESSION-ID"), "anything").isPresent());
        assertFalse(OidcState.consume(null, "anything").isPresent());
    }

    @Test
    public void returnPathComesBackWithTheLogin() {
        HttpSession session = FakeSession.create("SESSION-ID");
        String state = OidcState.create(session, "/dx/sites/digitall/home/news.html");
        Optional<OidcState.Login> login = OidcState.consume(session, state);
        assertTrue(login.isPresent());
        assertEquals(Optional.of("/dx/sites/digitall/home/news.html"), login.get().getReturnPath());
        assertNull(session.getAttribute(OidcState.RETURN_PATH_ATTRIBUTE));
    }

    @Test
    public void loginWithoutReturnPathLetsTheSettingsChoose() {
        HttpSession session = FakeSession.create("SESSION-ID");
        OidcState.create(session, "/dx/sites/digitall/home/news.html");
        String state = OidcState.create(session, null);
        assertEquals("a new login replaces the previous return path",
                Optional.empty(), OidcState.consume(session, state).get().getReturnPath());
    }

    @Test
    public void failedCallbackDropsTheReturnPath() {
        HttpSession session = FakeSession.create("SESSION-ID");
        OidcState.create(session, "/dx/sites/digitall/home/news.html");
        assertFalse(OidcState.consume(session, "unknown-state").isPresent());
        assertNull(session.getAttribute(OidcState.RETURN_PATH_ATTRIBUTE));
    }
}
