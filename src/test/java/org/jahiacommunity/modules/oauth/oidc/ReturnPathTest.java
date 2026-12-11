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
}
