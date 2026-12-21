package org.jahiacommunity.modules.oauth.oidc;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ReturnPathTest {

    @Test
    public void localPathsAreAccepted() {
        assertTrue(ReturnPath.isLocalPath("/"));
        assertTrue(ReturnPath.isLocalPath("/sites/digitall/home.html"));
        assertTrue(ReturnPath.isLocalPath("/cms/render/live/en/sites/a/home.html?x=1#top"));
        assertTrue(ReturnPath.isLocalPath("/a//b"));
        assertTrue(ReturnPath.isLocalPath("/%2F%2Fother.example"));
    }

    @Test
    public void protocolRelativeTargetsAreRejected() {
        assertFalse(ReturnPath.isLocalPath("//other.example"));
        assertFalse(ReturnPath.isLocalPath("//other.example/path"));
        assertFalse(ReturnPath.isLocalPath("/\\other.example"));
        assertFalse(ReturnPath.isLocalPath("/\t/other.example"));
        assertFalse(ReturnPath.isLocalPath("/\n/other.example"));
        assertFalse(ReturnPath.isLocalPath("/\r/other.example"));
        assertFalse(ReturnPath.isLocalPath("/path\\..\\other"));
    }

    @Test
    public void absoluteUrlsAndNonPathsAreRejected() {
        assertFalse(ReturnPath.isLocalPath(null));
        assertFalse(ReturnPath.isLocalPath(""));
        assertFalse(ReturnPath.isLocalPath("https://other.example/"));
        assertFalse(ReturnPath.isLocalPath("javascript:alert(1)"));
        assertFalse(ReturnPath.isLocalPath("other.example"));
        assertFalse(ReturnPath.isLocalPath(" /home"));
    }

    @Test
    public void pathsUnderTheContextPathAreAccepted() {
        assertTrue(ReturnPath.isPathUnderContext("/sites/digitall/home.html", ""));
        assertTrue(ReturnPath.isPathUnderContext("/dx/sites/digitall/home.html?tab=2#top", "/dx"));
        assertTrue(ReturnPath.isPathUnderContext("/dx/", "/dx"));
    }

    @Test
    public void pathsOutsideTheContextPathAreRejected() {
        assertFalse(ReturnPath.isPathUnderContext("/sites/digitall/home.html", "/dx"));
        assertFalse(ReturnPath.isPathUnderContext("/dx", "/dx"));
        assertFalse(ReturnPath.isPathUnderContext("/dxother/home.html", "/dx"));
        assertFalse(ReturnPath.isPathUnderContext("//evil.example", ""));
        assertFalse(ReturnPath.isPathUnderContext("/\\evil.example", ""));
        assertFalse(ReturnPath.isPathUnderContext("https://evil.example/", ""));
        assertFalse(ReturnPath.isPathUnderContext(null, ""));
    }

    @Test
    public void dotSegmentsAreRejected() {
        assertFalse(ReturnPath.isPathUnderContext("/dx/../evil", "/dx"));
        assertFalse(ReturnPath.isPathUnderContext("/dx/%2e%2e/evil", "/dx"));
        assertFalse(ReturnPath.isPathUnderContext("/dx/%2E./evil", "/dx"));
        assertFalse(ReturnPath.isPathUnderContext("/dx/..;x/evil", "/dx"));
        assertFalse(ReturnPath.isPathUnderContext("/dx/./home.html", "/dx"));
        assertFalse(ReturnPath.isPathUnderContext("/.//evil.example", ""));
        assertTrue("a dot in the query is no segment", ReturnPath.isPathUnderContext("/dx/home.html?x=..", "/dx"));
    }

    @Test
    public void spacesAndLongPathsAreRejected() {
        assertFalse(ReturnPath.isPathUnderContext("/dx/a b.html", "/dx"));
        StringBuilder longPath = new StringBuilder("/dx/");
        while (longPath.length() <= ReturnPath.MAX_LENGTH) {
            longPath.append('a');
        }
        assertFalse(ReturnPath.isPathUnderContext(longPath.toString(), "/dx"));
    }
}
