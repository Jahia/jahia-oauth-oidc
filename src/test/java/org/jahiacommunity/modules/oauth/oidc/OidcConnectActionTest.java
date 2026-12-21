package org.jahiacommunity.modules.oauth.oidc;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class OidcConnectActionTest {

    @Test
    public void entryUrlAtTheRoot() {
        assertEquals("/cms/render/live/en/sites/digitall/home.oidc-connect.do",
                OidcConnectAction.entryUrl("", "en", "/sites/digitall/home", null));
    }

    @Test
    public void entryUrlUnderAContextPath() {
        assertEquals("/dx/cms/render/live/fr/sites/digitall/home.oidc-connect.do",
                OidcConnectAction.entryUrl("/dx", "fr", "/sites/digitall/home", null));
    }

    @Test
    public void entryUrlCarriesTheReturnUrlEncoded() {
        assertEquals("/dx/cms/render/live/en/sites/digitall/home.oidc-connect.do?redirect=%2Fdx%2Fsites%2Fdigitall%2Fhome%2Fnews.html%3Ftab%3D2",
                OidcConnectAction.entryUrl("/dx", "en", "/sites/digitall/home", "/dx/sites/digitall/home/news.html?tab=2"));
    }

    @Test
    public void entryUrlEscapesThePagePath() {
        assertEquals("/cms/render/live/en/sites/digitall/ma%20page.oidc-connect.do",
                OidcConnectAction.entryUrl("", "en", "/sites/digitall/ma page", null));
    }

    @Test
    public void safeRedirectIsKept() {
        assertEquals("/sites/digitall/home/news.html?tab=2",
                OidcConnectAction.requestedReturnPath(redirect("/sites/digitall/home/news.html?tab=2"), ""));
        assertEquals("/dx/sites/digitall/home/news.html",
                OidcConnectAction.requestedReturnPath(redirect("/dx/sites/digitall/home/news.html"), "/dx"));
    }

    @Test
    public void unsafeRedirectIsDropped() {
        for (String value : Arrays.asList("https://evil.example/", "//evil.example", "/\\evil.example",
                "javascript:alert(1)", "/dx/../evil", "/sites/digitall/home.html")) {
            assertNull(value, OidcConnectAction.requestedReturnPath(redirect(value), "/dx"));
        }
    }

    @Test
    public void absentRedirectGivesNoReturnPath() {
        assertNull(OidcConnectAction.requestedReturnPath(Collections.emptyMap(), ""));
        assertNull(OidcConnectAction.requestedReturnPath(redirect(""), ""));
        assertNull(OidcConnectAction.requestedReturnPath(Collections.singletonMap(OidcConnectAction.REDIRECT_PARAMETER, Collections.emptyList()), ""));
    }

    private static Map<String, List<String>> redirect(String value) {
        return Collections.singletonMap(OidcConnectAction.REDIRECT_PARAMETER, Collections.singletonList(value));
    }
}
