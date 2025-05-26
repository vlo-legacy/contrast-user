package vn.f19.contrast.config;

import org.keycloak.admin.client.Keycloak;
import org.keycloak.admin.client.KeycloakBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.config.AbstractFactoryBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Scope;
import org.springframework.context.annotation.ScopedProxyMode;

@Configuration
public class KeycloakConfig {

	@Value("${keycloak.auth-server-url}")
	private String authServerUrl;

	@Value("${keycloak.realm}")
	private String realm;

	@Value("${keycloak.clientId}")
	private String clientId;

	@Value("${keycloak.clientSecret}")
	private String clientSecret;

	@Bean
	@Scope(proxyMode = ScopedProxyMode.TARGET_CLASS)
	public KeycloakFactoryBean keycloak() {
		return new KeycloakFactoryBean(authServerUrl, realm, clientId, clientSecret);
	}

	public static class KeycloakFactoryBean extends AbstractFactoryBean<Keycloak> {
		private final String authServerUrl;
		private final String realm;
		private final String clientId;
		private final String clientSecret;
		private Keycloak keycloakInstance;

		public KeycloakFactoryBean(String authServerUrl, String realm, String clientId, String clientSecret) {
			this.authServerUrl = authServerUrl;
			this.realm = realm;
			this.clientId = clientId;
			this.clientSecret = clientSecret;
			setSingleton(true);
		}

		@Override
		public Class<?> getObjectType() {
			return Keycloak.class;
		}

		@Override
		protected Keycloak createInstance() {
			if (keycloakInstance == null) {
				keycloakInstance = KeycloakBuilder.builder()
					.serverUrl(authServerUrl)
					.realm(realm)
					.grantType("client_credentials")
					.clientId(clientId)
					.clientSecret(clientSecret)
					.build();
			}
			return keycloakInstance;
		}

		@Override
		protected void destroyInstance(Keycloak instance) {
			if (instance != null) {
				try {
					instance.close();
				} catch (Exception e) {
				}
				keycloakInstance = null;
			}
		}
	}
}