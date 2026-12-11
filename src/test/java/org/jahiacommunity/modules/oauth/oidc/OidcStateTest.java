package org.jahiacommunity.modules.oauth.oidc;

import org.junit.Test;

import javax.servlet.http.HttpSession;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class OidcStateTest {

    @Test
    public void stateIsRandomAndNotTheSessionId() {
        HttpSession session = FakeSession.create("SESSION-ID");
        String first = OidcState.create(session);
        String second = OidcState.create(session);
        assertNotEquals("SESSION-ID", first);
        assertNotEquals(first, second);
        // 32 random bytes, base64url without padding
        assertEquals(43, first.length());
    }

    @Test
    public void matchingStateIsAcceptedOnce() {
        HttpSession session = FakeSession.create("SESSION-ID");
        String state = OidcState.create(session);
        assertTrue(OidcState.consume(session, state));
        assertNull(session.getAttribute(OidcState.SESSION_ATTRIBUTE));
        assertFalse("a state must not be replayed", OidcState.consume(session, state));
    }

    @Test
    public void missingStateIsRejected() {
        HttpSession session = FakeSession.create("SESSION-ID");
        OidcState.create(session);
        assertFalse(OidcState.consume(session, null));
        assertFalse(OidcState.consume(session, ""));
    }

    @Test
    public void missingStateConsumesTheKeptOne() {
        HttpSession session = FakeSession.create("SESSION-ID");
        String state = OidcState.create(session);
        assertFalse(OidcState.consume(session, null));
        assertFalse("a failed callback ends the login", OidcState.consume(session, state));
    }

    @Test
    public void wrongStateIsRejected() {
        HttpSession session = FakeSession.create("SESSION-ID");
        OidcState.create(session);
        assertFalse(OidcState.consume(session, "unknown-state"));
    }

    @Test
    public void sessionIdIsNotAcceptedAsState() {
        HttpSession session = FakeSession.create("SESSION-ID");
        OidcState.create(session);
        assertFalse(OidcState.consume(session, "SESSION-ID"));
    }

    @Test
    public void callbackWithoutStartedLoginIsRejected() {
        assertFalse(OidcState.consume(FakeSession.create("SESSION-ID"), "anything"));
        assertFalse(OidcState.consume(null, "anything"));
    }
}
