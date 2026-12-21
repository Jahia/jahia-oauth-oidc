package org.jahiacommunity.modules.oauth.oidc;

import java.net.URI;
import java.net.URISyntaxException;

/**
 * Validates a return target that comes from the browser (the return cookie or the {@code redirect}
 * parameter): only a path on this server is accepted, never a URL that a browser would resolve to
 * another host.
 */
public final class ReturnPath {
    static final int MAX_LENGTH = 2048;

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

    /**
     * The rule jahia-authentication applies to the return URL of a login entry: a local path that
     * starts with the context path and cannot leave it.
     *
     * @param value       the candidate return target
     * @param contextPath the context path of the request, empty at the root
     * @return true when the value is a local path under the context path, with no space, no
     * {@code .} or {@code ..} segment and at most {@value #MAX_LENGTH} characters
     */
    public static boolean isPathUnderContext(String value, String contextPath) {
        if (!isLocalPath(value) || value.length() > MAX_LENGTH || !value.startsWith(contextPath + "/")
                || value.indexOf(' ') >= 0) {
            return false;
        }
        String path = value.split("[?#]", 2)[0];
        for (String segment : path.split("/", -1)) {
            // browsers read %2e as a dot; Tomcat reads "..;x" as ".."
            String name = segment.replaceAll("(?i)%2e", ".");
            int semicolon = name.indexOf(';');
            name = semicolon < 0 ? name : name.substring(0, semicolon);
            if (".".equals(name) || "..".equals(name)) {
                return false;
            }
        }
        return true;
    }
}
