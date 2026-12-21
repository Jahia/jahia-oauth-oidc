package org.jahiacommunity.modules.oauth.oidc;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class OidcCallbackActionTest {

    @Test
    public void siteParameterStartsOrExtendsTheQuery() {
        assertEquals("/dx/sites/digitall/home.html?site=digitall",
                OidcCallbackAction.withSiteParameter("/dx/sites/digitall/home.html", "digitall"));
        assertEquals("/dx/sites/digitall/home.html?tab=2&site=digitall",
                OidcCallbackAction.withSiteParameter("/dx/sites/digitall/home.html?tab=2", "digitall"));
    }

    @Test
    public void siteParameterGoesBeforeTheFragment() {
        assertEquals("/dx/sites/digitall/home.html?tab=2&site=digitall#news",
                OidcCallbackAction.withSiteParameter("/dx/sites/digitall/home.html?tab=2#news", "digitall"));
    }
}
