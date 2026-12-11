package vn.homecare.booking.config;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cloud.client.loadbalancer.LoadBalancerInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.oauth2.client.AuthorizedClientServiceOAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientProviderBuilder;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.client.OAuth2ClientHttpRequestInterceptor;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;
import vn.homecare.booking.client.CatalogPricingClient;
import vn.homecare.booking.client.CustomerContextClient;

/**
 * Synchronous HTTP Interface clients of booking-service (R-07): calls catalog-service and customer-service through
 * Eureka with the {@code booking-service} service account (client credentials). Replaced by {@code Stub*} beans under
 * {@code @Profile("stub")} (R-37).
 */
@Configuration
@EnableConfigurationProperties(BookingProperties.class)
public class BookingClientConfig {

    static final String REGISTRATION_ID = "booking-service";

    @Bean
    public AuthorizedClientServiceOAuth2AuthorizedClientManager bookingServiceAccountClientManager(
            ClientRegistrationRepository registrations, OAuth2AuthorizedClientService authorizedClients) {
        var manager = new AuthorizedClientServiceOAuth2AuthorizedClientManager(registrations, authorizedClients);
        manager.setAuthorizedClientProvider(OAuth2AuthorizedClientProviderBuilder.builder()
                .clientCredentials()
                .build());
        return manager;
    }

    private static OAuth2ClientHttpRequestInterceptor serviceAccountInterceptor(
            AuthorizedClientServiceOAuth2AuthorizedClientManager manager) {
        OAuth2ClientHttpRequestInterceptor interceptor = new OAuth2ClientHttpRequestInterceptor(manager);
        interceptor.setClientRegistrationIdResolver(request -> REGISTRATION_ID);
        interceptor.setPrincipalResolver(request -> new AnonymousAuthenticationToken(
                REGISTRATION_ID, REGISTRATION_ID, AuthorityUtils.createAuthorityList("ROLE_SYSTEM")));
        return interceptor;
    }

    private static <T> T buildInternalClient(
            String baseUrl,
            Class<T> clientType,
            AuthorizedClientServiceOAuth2AuthorizedClientManager manager,
            ObjectProvider<LoadBalancerInterceptor> loadBalancerInterceptor) {
        RestClient.Builder builder =
                RestClient.builder().baseUrl(baseUrl).requestInterceptor(serviceAccountInterceptor(manager));
        loadBalancerInterceptor.ifAvailable(builder::requestInterceptor);
        return HttpServiceProxyFactory.builderFor(RestClientAdapter.create(builder.build()))
                .build()
                .createClient(clientType);
    }

    @Bean
    @Profile("!stub")
    public CatalogPricingClient catalogPricingClient(
            AuthorizedClientServiceOAuth2AuthorizedClientManager manager,
            ObjectProvider<LoadBalancerInterceptor> loadBalancerInterceptor) {
        return buildInternalClient(
                "http://catalog-service", CatalogPricingClient.class, manager, loadBalancerInterceptor);
    }

    @Bean
    @Profile("!stub")
    public CustomerContextClient customerContextClient(
            AuthorizedClientServiceOAuth2AuthorizedClientManager manager,
            ObjectProvider<LoadBalancerInterceptor> loadBalancerInterceptor) {
        return buildInternalClient(
                "http://customer-service", CustomerContextClient.class, manager, loadBalancerInterceptor);
    }
}
