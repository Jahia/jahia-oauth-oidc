package org.jahiacommunity.modules.oauth.oidc;

import com.github.scribejava.core.model.OAuthResponseException;
import org.apache.commons.lang.StringUtils;
import org.jahia.api.content.JCRTemplate;
import org.jahia.bin.Action;
import org.jahia.bin.ActionResult;
import org.jahia.bin.Render;
import org.jahia.modules.jahiaauth.service.ConnectorConfig;
import org.jahia.modules.jahiaauth.service.SettingsService;
import org.jahia.modules.jahiaoauth.service.JahiaOAuthConstants;
import org.jahia.modules.jahiaoauth.service.JahiaOAuthService;
import org.jahia.services.content.JCRSessionWrapper;
import org.jahia.services.render.RenderContext;
import org.jahia.services.render.Resource;
import org.jahia.services.render.URLResolver;
import org.jahia.services.sites.JahiaSitesService;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Component(service = Action.class)
public class OidcCallbackAction extends Action {
    private static final Logger logger = LoggerFactory.getLogger(OidcCallbackAction.class);

    @Reference
    private SettingsService settingsService;
    @Reference
    private JahiaOAuthService jahiaOAuthService;
    @Reference
    private JCRTemplate jcrTemplate;
    @Reference
    private JahiaSitesService jahiaSitesService;

    public OidcCallbackAction() {
        setName("oidc-callback");
        setRequireAuthenticatedUser(false);
        setRequiredMethods(Render.METHOD_GET);
    }

    @Override
    public ActionResult doExecute(HttpServletRequest httpServletRequest, RenderContext renderContext, Resource resource, JCRSessionWrapper session, Map<String, List<String>> parameters, URLResolver urlResolver) {
        // the endpoint is anonymous: a callback without a session cannot belong to a login
        HttpSession httpSession = httpServletRequest.getSession(false);
        if (httpSession == null) {
            logger.debug("OIDC callback rejected: no HTTP session");
            return ActionResult.BAD_REQUEST;
        }

        // fail closed: a callback is accepted only for a login started in this session, with its state
        List<String> stateValues = parameters.get(JahiaOAuthConstants.STATE);
        String state = stateValues == null || stateValues.isEmpty() ? null : stateValues.get(0);
        if (!OidcState.consume(httpSession, state)) {
            logger.warn("OIDC callback rejected: the {} parameter is missing or does not match a login started in this session", JahiaOAuthConstants.STATE);
            return ActionResult.BAD_REQUEST;
        }

        if (parameters.containsKey("code")) {
            final String token = getRequiredParameter(parameters, "code");
            if (StringUtils.isBlank(token)) {
                logger.warn("OIDC callback rejected: the authorization code is blank");
                return ActionResult.BAD_REQUEST;
            }

            try {
                String siteKey = renderContext.getSite().getSiteKey();
                ConnectorConfig connectorConfig = settingsService.getConnectorConfig(siteKey, OidcConnector.KEY);
                jahiaOAuthService.extractAccessTokenAndExecuteMappers(connectorConfig, token, httpSession.getId());
                String returnMode = connectorConfig.getProperty("returnMode");
                String returnUrl = null;
                if ("url".equals(returnMode)) {
                    returnUrl = connectorConfig.getProperty("returnUrl");
                } else if ("cookie".equals(returnMode)) {
                    String cookieName = connectorConfig.getProperty("returnCookie");
                    if (StringUtils.isNotBlank(cookieName)) {
                        // read cookie
                        String cookieRedirect = Optional.ofNullable(httpServletRequest.getCookies()).flatMap(cookies -> Arrays.stream(cookies)
                                .filter(cookie -> cookie.getName().equals(cookieName))
                                .map(Cookie::getValue)
                                .findFirst()).orElse(null);
                        if (!ReturnPath.isLocalPath(cookieRedirect)) {
                            // the value is browser-controlled: log the cookie name only
                            logger.warn("Ignoring the return cookie {}: its value is not a local path", cookieName);
                        } else {
                            returnUrl = cookieRedirect;
                        }
                    }
                }
                if (StringUtils.isBlank(returnUrl)) {
                    // by default redirect to site homepage
                    returnUrl = jcrTemplate.doExecuteWithSystemSessionAsUser(null, renderContext.getWorkspace(), renderContext.getMainResourceLocale(), systemSession ->
                            jahiaSitesService.getSiteByKey(siteKey, systemSession).getHome().getUrl());
                }
                // site query param is mandatory for the SSOValve in jahia-authentication module
                return new ActionResult(HttpServletResponse.SC_OK, returnUrl + (StringUtils.contains(returnUrl, "?") ? "&" : "?") + "site=" + siteKey, true, null);
            } catch (OAuthResponseException e) {
                // the identity provider refused the code (invalid, expired or replayed): an expected,
                // caller-triggered outcome, logged without its stack trace
                logger.warn("OIDC callback rejected: the identity provider refused the authorization code ({})", e.getMessage());
                logger.debug("Token endpoint error", e);
            } catch (Exception e) {
                logger.error("OIDC callback failed", e);
            }
        } else {
            logger.warn("Could not authenticate user with SSO, the callback from the server was missing mandatory parameters");
        }
        return ActionResult.BAD_REQUEST;
    }
}
