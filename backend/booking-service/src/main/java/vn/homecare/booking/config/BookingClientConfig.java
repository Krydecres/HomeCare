package vn.homecare.booking.config;

import java.time.Duration;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;
import org.springframework.cloud.client.loadbalancer.LoadBalancerInterceptor;
import org.springframework.cloud.client.loadbalancer.LoadBalancerRequestFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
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
import vn.homecare.booking.client.DispatchAvailabilityClient;

/**
 * Synchronous HTTP Interface clients of booking-service (R-07): calls catalog-service and customer-service through
 * Eureka with explicit timeouts and {@code booking-service} client credentials. Replaced by {@code Stub*} beans under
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
            ObjectProvider<LoadBalancerClient> loadBalancerClient,
            ObjectProvider<LoadBalancerRequestFactory> loadBalancerRequestFactory,
            Duration connectTimeout,
            Duration readTimeout) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(connectTimeout);
        requestFactory.setReadTimeout(readTimeout);

        RestClient.Builder builder = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .requestInterceptor(serviceAccountInterceptor(manager));

        // Attach Eureka load balancing per client only (never register a global @LoadBalanced RestClient.Builder bean
        // which would interfere with Eureka client self-registration).
        LoadBalancerClient lbClient = loadBalancerClient.getIfAvailable();
        LoadBalancerRequestFactory lbRequestFactory = loadBalancerRequestFactory.getIfAvailable();
        if (lbClient != null && lbRequestFactory != null) {
            builder.requestInterceptor(new LoadBalancerInterceptor(lbClient, lbRequestFactory));
        }

        return HttpServiceProxyFactory.builderFor(RestClientAdapter.create(builder.build()))
                .build()
                .createClient(clientType);
    }

    @Bean
    @Profile("!stub")
    public CatalogPricingClient catalogPricingClient(
            AuthorizedClientServiceOAuth2AuthorizedClientManager manager,
            ObjectProvider<LoadBalancerClient> loadBalancerClient,
            ObjectProvider<LoadBalancerRequestFactory> loadBalancerRequestFactory,
            @Value("${homecare.booking.client-connect-timeout:PT2S}") Duration connectTimeout,
            @Value("${homecare.booking.client-read-timeout:PT5S}") Duration readTimeout) {
        return buildInternalClient(
                "http://catalog-service",
                CatalogPricingClient.class,
                manager,
                loadBalancerClient,
                loadBalancerRequestFactory,
                connectTimeout,
                readTimeout);
    }

    @Bean
    @Profile("!stub")
    public CustomerContextClient customerContextClient(
            AuthorizedClientServiceOAuth2AuthorizedClientManager manager,
            ObjectProvider<LoadBalancerClient> loadBalancerClient,
            ObjectProvider<LoadBalancerRequestFactory> loadBalancerRequestFactory,
            @Value("${homecare.booking.client-connect-timeout:PT2S}") Duration connectTimeout,
            @Value("${homecare.booking.client-read-timeout:PT5S}") Duration readTimeout) {
        return buildInternalClient(
                "http://customer-service",
                CustomerContextClient.class,
                manager,
                loadBalancerClient,
                loadBalancerRequestFactory,
                connectTimeout,
                readTimeout);
    }

    @Bean
    @Profile("!stub")
    public DispatchAvailabilityClient dispatchAvailabilityClient(
            AuthorizedClientServiceOAuth2AuthorizedClientManager manager,
            ObjectProvider<LoadBalancerClient> loadBalancerClient,
            ObjectProvider<LoadBalancerRequestFactory> loadBalancerRequestFactory,
            @Value("${homecare.booking.client-connect-timeout:PT2S}") Duration connectTimeout,
            @Value("${homecare.booking.client-read-timeout:PT5S}") Duration readTimeout) {
        return buildInternalClient(
                "http://dispatch-service",
                DispatchAvailabilityClient.class,
                manager,
                loadBalancerClient,
                loadBalancerRequestFactory,
                connectTimeout,
                readTimeout);
    }
}
