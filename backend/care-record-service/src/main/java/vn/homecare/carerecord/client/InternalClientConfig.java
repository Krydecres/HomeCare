package vn.homecare.carerecord.client;

import java.time.Duration;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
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

/** Internal HTTP interface clients for care-record-service (R-07). Calls caregiver-service and customer-service
 * through Eureka with timeouts. Every internal call carries a service account token (client_credentials). Replaced by
 * Stub* beans under @Profile("stub") (R-37). */
@Configuration
public class InternalClientConfig {

    private static final String CAREGIVER_URL = "http://caregiver-service";
    private static final String CUSTOMER_URL = "http://customer-service";
    private static final String BOOKING_URL = "http://booking-service";
    private static final String REGISTRATION_ID = "care-record-service";

    @Bean
    @Profile("!stub")
    public CaregiverProfileClient caregiverProfileClient(
            ObjectProvider<LoadBalancerClient> loadBalancerClient,
            ObjectProvider<LoadBalancerRequestFactory> loadBalancerRequestFactory,
            AuthorizedClientServiceOAuth2AuthorizedClientManager manager,
            @Value("${homecare.internal.client-connect-timeout:PT2S}") Duration connectTimeout,
            @Value("${homecare.internal.client-read-timeout:PT5S}") Duration readTimeout) {
        return buildClient(
                CAREGIVER_URL,
                CaregiverProfileClient.class,
                loadBalancerClient,
                loadBalancerRequestFactory,
                manager,
                connectTimeout,
                readTimeout);
    }

    @Bean
    @Profile("!stub")
    public CustomerCareRecipientClient customerCareRecipientClient(
            ObjectProvider<LoadBalancerClient> loadBalancerClient,
            ObjectProvider<LoadBalancerRequestFactory> loadBalancerRequestFactory,
            AuthorizedClientServiceOAuth2AuthorizedClientManager manager,
            @Value("${homecare.internal.client-connect-timeout:PT2S}") Duration connectTimeout,
            @Value("${homecare.internal.client-read-timeout:PT5S}") Duration readTimeout) {
        return buildClient(
                CUSTOMER_URL,
                CustomerCareRecipientClient.class,
                loadBalancerClient,
                loadBalancerRequestFactory,
                manager,
                connectTimeout,
                readTimeout);
    }

    @Bean
    @Profile("!stub")
    public ShiftClient shiftClient(
            ObjectProvider<LoadBalancerClient> loadBalancerClient,
            ObjectProvider<LoadBalancerRequestFactory> loadBalancerRequestFactory,
            AuthorizedClientServiceOAuth2AuthorizedClientManager manager,
            @Value("${homecare.internal.client-connect-timeout:PT2S}") Duration connectTimeout,
            @Value("${homecare.internal.client-read-timeout:PT5S}") Duration readTimeout) {
        return buildClient(
                BOOKING_URL,
                ShiftClient.class,
                loadBalancerClient,
                loadBalancerRequestFactory,
                manager,
                connectTimeout,
                readTimeout);
    }

    @Bean
    public AuthorizedClientServiceOAuth2AuthorizedClientManager serviceAccountClientManager(
            ClientRegistrationRepository registrations, OAuth2AuthorizedClientService authorizedClients) {
        var manager = new AuthorizedClientServiceOAuth2AuthorizedClientManager(registrations, authorizedClients);
        manager.setAuthorizedClientProvider(OAuth2AuthorizedClientProviderBuilder.builder()
                .clientCredentials()
                .build());
        return manager;
    }

    private static <T> T buildClient(
            String baseUrl,
            Class<T> clientType,
            ObjectProvider<LoadBalancerClient> loadBalancerClient,
            ObjectProvider<LoadBalancerRequestFactory> loadBalancerRequestFactory,
            AuthorizedClientServiceOAuth2AuthorizedClientManager manager,
            Duration connectTimeout,
            Duration readTimeout) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout((int) connectTimeout.toMillis());
        requestFactory.setReadTimeout((int) readTimeout.toMillis());

        OAuth2ClientHttpRequestInterceptor auth = new OAuth2ClientHttpRequestInterceptor(manager);
        auth.setClientRegistrationIdResolver(request -> REGISTRATION_ID);
        auth.setPrincipalResolver(request -> new AnonymousAuthenticationToken(
                REGISTRATION_ID, REGISTRATION_ID, AuthorityUtils.createAuthorityList("ROLE_SYSTEM")));

        RestClient.Builder builder = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .requestInterceptor(auth);

        LoadBalancerClient lbClient = loadBalancerClient.getIfAvailable();
        LoadBalancerRequestFactory lbRequestFactory = loadBalancerRequestFactory.getIfAvailable();
        if (lbClient != null && lbRequestFactory != null) {
            builder.requestInterceptor(new LoadBalancerInterceptor(lbClient, lbRequestFactory));
        }

        return HttpServiceProxyFactory.builderFor(RestClientAdapter.create(builder.build()))
                .build()
                .createClient(clientType);
    }
}
