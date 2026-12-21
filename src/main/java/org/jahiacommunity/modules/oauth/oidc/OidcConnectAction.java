package org.jahiacommunity.modules.oauth.oidc;

import org.apache.commons.lang.StringUtils;
import org.apache.jackrabbit.util.Text;
import org.jahia.api.Constants;
import org.jahia.bin.Action;
import org.jahia.bin.ActionResult;
import org.jahia.bin.Render;
import org.jahia.modules.jahiaauth.service.ConnectorConfig;
import org.jahia.modules.jahiaauth.service.SettingsService;
import org.jahia.modules.jahiaoauth.service.JahiaOAuthService;
import org.jahia.services.content.JCRSessionWrapper;
import org.jahia.services.render.RenderContext;
import org.jahia.services.render.Resource;
import org.jahia.services.render.URLResolver;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

@Component(service = Action.class)
public class OidcConnectAction extends Action {
    private static final Logger logger = LoggerFactory.getLogger(OidcConnectAction.class);

    static final String NAME = "oidc-connect";
    static final String REDIRECT_PARAMETER = "redirect";

    @Reference
    private SettingsService settingsService;
    @Reference
    private JahiaOAuthService jahiaOAuthService;

    public OidcConnectAction() {
        setName(NAME);
        setRequireAuthenticatedUser(false);
        setRequiredMethods(Render.METHOD_GET + "," + Render.METHOD_POST);
    }

    @Override
    public ActionResult doExecute(HttpServletRequest httpServletRequest, RenderContext renderContext, Resource resource, JCRSessionWrapper session, Map<String, List<String>> parameters, URLResolver urlResolver) {
        ConnectorConfig connectConfig = settingsService.getConnectorConfig(renderContext.getSite().getSiteKey(), OidcConnector.KEY);
        if (connectConfig == null) {
            logger.error("Connector configuration not found for site {}", renderContext.getSite().getSiteKey());
            return ActionResult.BAD_REQUEST;
        }
        String returnPath = requestedReturnPath(parameters, httpServletRequest.getContextPath());
        // jahia-oauth sends its second argument as the OAuth state: a random value bound to the
        // session, never the session id itself
        String state = OidcState.create(httpServletRequest.getSession(true), returnPath);
        return new ActionResult(HttpServletResponse.SC_OK, jahiaOAuthService.getAuthorizationUrl(connectConfig, state), true, null);
    }

    /**
     * Reads the {@code redirect} parameter, which the browser controls.
     *
     * @param parameters  the parameters of the request
     * @param contextPath the context path of the request, empty at the root
     * @return the parameter when it is a path under the context path, or null when it is absent or
     * unsafe, so the callback falls back to the connector settings
     */
    static String requestedReturnPath(Map<String, List<String>> parameters, String contextPath) {
        List<String> values = parameters.get(REDIRECT_PARAMETER);
        String value = values == null || values.isEmpty() ? null : values.get(0);
        if (StringUtils.isEmpty(value)) {
            return null;
        }
        if (!ReturnPath.isPathUnderContext(value, contextPath)) {
            // the value is browser-controlled: log the parameter name only
            logger.warn("Ignoring the {} parameter: its value is not a path under the context path", REDIRECT_PARAMETER);
            return null;
        }
        return value;
    }

    /**
     * Builds the URL of this action on a page of the live site, which starts a login when the
     * browser opens it.
     *
     * @param contextPath the context path of the request, empty at the root
     * @param language    the language of the render URL
     * @param pagePath    the JCR path of a page of the site, such as its home page
     * @param returnUrl   the path to return to after the login, or null to let the connector
     *                    settings choose
     * @return a path that starts with the context path
     */
    static String entryUrl(String contextPath, String language, String pagePath, String returnUrl) {
        StringBuilder url = new StringBuilder(contextPath)
                .append("/cms/render/").append(Constants.LIVE_WORKSPACE)
                .append(Text.escapePath("/" + language + pagePath))
                .append('.').append(NAME).append(".do");
        if (returnUrl != null) {
            url.append('?').append(REDIRECT_PARAMETER).append('=').append(URLEncoder.encode(returnUrl, StandardCharsets.UTF_8));
        }
        return url.toString();
    }
}
