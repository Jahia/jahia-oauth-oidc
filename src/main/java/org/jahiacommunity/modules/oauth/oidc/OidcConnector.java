package org.jahiacommunity.modules.oauth.oidc;

import com.github.scribejava.core.oauth.AuthorizationUrlBuilder;
import org.apache.commons.lang3.StringUtils;
import org.jahia.api.Constants;
import org.jahia.api.content.JCRTemplate;
import org.jahia.modules.jahiaauth.service.ConnectorConfig;
import org.jahia.modules.jahiaauth.service.ConnectorPropertyInfo;
import org.jahia.modules.jahiaauth.service.ConnectorService;
import org.jahia.modules.jahiaauth.service.JahiaAuthConstants;
import org.jahia.modules.jahiaauth.service.SettingsService;
import org.jahia.modules.jahiaoauth.service.JahiaOAuthService;
import org.jahia.modules.jahiaoauth.service.OAuthConnectorService;
import org.jahia.services.content.JCRNodeWrapper;
import org.jahia.services.content.decorator.JCRSiteNode;
import org.jahia.services.sites.JahiaSitesService;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;

import javax.jcr.RepositoryException;
import javax.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

@Component(service = {OidcConnector.class, OAuthConnectorService.class, ConnectorService.class}, property = {JahiaAuthConstants.CONNECTOR_SERVICE_NAME + "=" + OidcConnector.KEY}, immediate = true)
public class OidcConnector implements OAuthConnectorService {
    private static final Logger logger = LoggerFactory.getLogger(OidcConnector.class);

    public static final String KEY = "OidcConnector";
    private static final String PKCE_BUILDER_ATTR = OidcConnector.class.getName() + ".authorizationUrlBuilder";
    // the settings the login needs before it can reach the identity provider and come back
    private static final String[] LOGIN_SETTINGS = {"apiKey", "authorizationBaseUrl", "accessTokenEndpoint", "callbackUrl"};

    @Reference
    private JahiaOAuthService jahiaOAuthService;
    @Reference
    private SettingsService settingsService;
    @Reference
    private JahiaSitesService jahiaSitesService;
    @Reference
    private JCRTemplate jcrTemplate;

    @Activate
    private void onActivate() {
        jahiaSitesService.getSitesNames().forEach(siteName -> {
            ConnectorConfig connectorConfig = settingsService.getConnectorConfig(siteName, KEY);
            if (connectorConfig != null) {
                try {
                    connectorConfig.getValues().setProperty(JahiaAuthConstants.PROPERTY_SITE_KEY, siteName);
                    validateSettings(connectorConfig);
                } catch (IOException e) {
                    logger.error("", e);
                }
            }
        });
    }

    @Override
    public void validateSettings(ConnectorConfig connectorConfig) throws IOException {
        String siteKey = connectorConfig.getSiteKey();
        jahiaOAuthService.addOAuthDefaultApi20(KEY + "-" + siteKey, config -> OidcApi.instance(
                siteKey,
                config.getBooleanProperty("withPKCE"),
                config.getProperty("accessTokenEndpoint"),
                config.getProperty("authorizationBaseUrl"),
                config.getProperty("authentication")));
    }

    @Deactivate
    private void onDeactivate() {
        jahiaSitesService.getSitesNames().forEach(siteName -> jahiaOAuthService.removeOAuthDefaultApi20(KEY + "-" + siteName));
    }

    @Override
    public String getProtectedResourceUrl(ConnectorConfig connectorConfig) {
        if (StringUtils.isNotBlank(connectorConfig.getProperty("profileUrl"))) {
            return connectorConfig.getProperty("profileUrl");
        }
        return null;
    }

    @Override
    public List<String> getProtectedResourceUrls(ConnectorConfig connectorConfig) {
        String profileUrl = getProtectedResourceUrl(connectorConfig);
        return profileUrl == null ? Collections.emptyList() : Collections.singletonList(profileUrl);
    }

    @Override
    public List<ConnectorPropertyInfo> getAvailableProperties() {
        return Collections.emptyList();
    }

    /**
     * Gives the URL of the {@code oidc-connect} action on the home page of the live site, in the
     * default language of the site. Only that action creates the OAuth state, so the entry URL never
     * points to the identity provider.
     */
    @Override
    public Optional<String> getLoginEntryUrl(ConnectorConfig config, HttpServletRequest request, String returnUrl) {
        if (Stream.of(LOGIN_SETTINGS).anyMatch(setting -> StringUtils.isBlank(config.getProperty(setting)))) {
            return Optional.empty();
        }
        String siteKey = config.getSiteKey();
        try {
            return jcrTemplate.doExecuteWithSystemSessionAsUser(null, Constants.LIVE_WORKSPACE, null, session -> {
                if (!jahiaSitesService.siteExists(siteKey, session)) {
                    return Optional.<String>empty();
                }
                JCRSiteNode site = jahiaSitesService.getSiteByKey(siteKey, session);
                JCRNodeWrapper home = site.getHome();
                String language = site.getDefaultLanguage();
                if (home == null || StringUtils.isBlank(language)) {
                    return Optional.<String>empty();
                }
                return Optional.of(OidcConnectAction.entryUrl(request.getContextPath(), language, home.getPath(), returnUrl));
            });
        } catch (RepositoryException e) {
            logger.warn("Cannot read the live site {} to give its OIDC login entry URL", siteKey, e);
            return Optional.empty();
        }
    }

    public void setAuthorizationUrlBuilder(AuthorizationUrlBuilder authorizationUrlBuilder) {
        RequestContextHolder.getRequestAttributes().setAttribute(PKCE_BUILDER_ATTR, authorizationUrlBuilder, RequestAttributes.SCOPE_SESSION);
    }

    public AuthorizationUrlBuilder getAuthorizationUrlBuilder() {
        return (AuthorizationUrlBuilder) RequestContextHolder.getRequestAttributes().getAttribute(PKCE_BUILDER_ATTR, RequestAttributes.SCOPE_SESSION);
    }
}
