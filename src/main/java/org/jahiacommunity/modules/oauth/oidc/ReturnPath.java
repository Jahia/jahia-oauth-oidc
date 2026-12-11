package org.jahiacommunity.modules.oauth.oidc;

import java.net.URI;
import java.net.URISyntaxException;

/**
 * Validates a return target that comes from the browser (the return cookie): only a path on this
 * server is accepted, never a URL that a browser would resolve to another host.
 */
public final class ReturnPath {
    private ReturnPath() {
    }

    /**
     * @param value the candidate return target
     * @return true when the value is an absolute path of this server, with no scheme and no host
     */
    public static boolean isLocalPath(String value) {
        if (value == null || value.isEmpty() || value.charAt(0) != '/') {
            return false;
        }
        // "//host" and "/\host" are protocol-relative for browsers
        if (value.length() > 1 && (value.charAt(1) == '/' || value.charAt(1) == '\\')) {
            return false;
        }
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            // browsers drop tabs and newlines from URLs ("/\t/host" becomes "//host"),
            // and read a backslash as a slash
            if (c < 0x20 || c == 0x7f || c == '\\') {
                return false;
            }
        }
        try {
            URI uri = new URI(value);
            return uri.getScheme() == null && uri.getRawAuthority() == null;
        } catch (URISyntaxException e) {
            return false;
        }
    }
}
