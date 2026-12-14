package vn.homecare.payment.config;

import java.time.Clock;
import java.time.Duration;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;
import org.springframework.cloud.client.loadbalancer.LoadBalancerInterceptor;
import org.springframework.cloud.client.loadbalancer.LoadBalancerRequestFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.security.oauth2.client.AuthorizedClientServiceOAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientProviderBuilder;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;
import vn.homecare.payment.client.BookingAmountClient;
import vn.homecare.payment.client.CaregiverAffiliationClient;
import vn.homecare.payment.client.CatalogPolicyClient;

/**
 * Registers HTTP service-account clients with Eureka dynamic discovery and explicit timeouts, plus scheduler clock
 * for payment-service (R-07, R-37).
 */
@Configuration
@EnableScheduling
@EnableConfigurationProperties(PaymentProperties.class)
public class PaymentClientConfig {

    @Bean
    @ConditionalOnMissingBean
    Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    @Profile("!stub")
    @ConditionalOnMissingBean(OAuth2AuthorizedClientManager.class)
    OAuth2AuthorizedClientManager authorizedClientManager(
            ClientRegistrationRepository registrations, OAuth2AuthorizedClientService clientService) {
        var provider = OAuth2AuthorizedClientProviderBuilder.builder()
                .clientCredentials()
                .build();
        var manager = new AuthorizedClientServiceOAuth2AuthorizedClientManager(registrations, clientService);
        manager.setAuthorizedClientProvider(provider);
        return manager;
    }

    @Bean
    @Profile("!stub")
    @ConditionalOnMissingBean(BookingAmountClient.class)
    BookingAmountClient bookingAmountClient(
            ObjectProvider<LoadBalancerClient> lbClient,
            ObjectProvider<LoadBalancerRequestFactory> lbRequestFactory,
            ObjectProvider<OAuth2AuthorizedClientManager> authManager,
            @Value("${homecare.payment.client-connect-timeout:PT2S}") Duration connectTimeout,
            @Value("${homecare.payment.client-read-timeout:PT5S}") Duration readTimeout) {
        return buildClient(
                        "http://booking-service", lbClient, lbRequestFactory, authManager, connectTimeout, readTimeout)
                .createClient(BookingAmountClient.class);
    }

    @Bean
    @Profile("!stub")
    @ConditionalOnMissingBean(CatalogPolicyClient.class)
    CatalogPolicyClient catalogPolicyClient(
            ObjectProvider<LoadBalancerClient> lbClient,
            ObjectProvider<LoadBalancerRequestFactory> lbRequestFactory,
            ObjectProvider<OAuth2AuthorizedClientManager> authManager,
            @Value("${homecare.payment.client-connect-timeout:PT2S}") Duration connectTimeout,
            @Value("${homecare.payment.client-read-timeout:PT5S}") Duration readTimeout) {
        return buildClient(
                        "http://catalog-service", lbClient, lbRequestFactory, authManager, connectTimeout, readTimeout)
                .createClient(CatalogPolicyClient.class);
    }

    @Bean
    @Profile("!stub")
    @ConditionalOnMissingBean(CaregiverAffiliationClient.class)
    CaregiverAffiliationClient caregiverAffiliationClient(
            ObjectProvider<LoadBalancerClient> lbClient,
            ObjectProvider<LoadBalancerRequestFactory> lbRequestFactory,
            ObjectProvider<OAuth2AuthorizedClientManager> authManager,
            @Value("${homecare.payment.client-connect-timeout:PT2S}") Duration connectTimeout,
            @Value("${homecare.payment.client-read-timeout:PT5S}") Duration readTimeout) {
        return buildClient(
                        "http://caregiver-service",
                        lbClient,
                        lbRequestFactory,
                        authManager,
                        connectTimeout,
                        readTimeout)
                .createClient(CaregiverAffiliationClient.class);
    }

    private static HttpServiceProxyFactory buildClient(
            String baseUrl,
            ObjectProvider<LoadBalancerClient> lbClientProvider,
            ObjectProvider<LoadBalancerRequestFactory> lbRequestFactoryProvider,
            ObjectProvider<OAuth2AuthorizedClientManager> authManager,
            Duration connectTimeout,
            Duration readTimeout) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(connectTimeout);
        requestFactory.setReadTimeout(readTimeout);

        RestClient.Builder builder = RestClient.builder().baseUrl(baseUrl).requestFactory(requestFactory);

        // Attach Eureka load balancing per client only (never register a global @LoadBalanced RestClient.Builder bean
        // which would interfere with Eureka client self-registration).
        LoadBalancerClient lbClient = lbClientProvider.getIfAvailable();
        LoadBalancerRequestFactory lbRequestFactory = lbRequestFactoryProvider.getIfAvailable();
        if (lbClient != null && lbRequestFactory != null) {
            builder.requestInterceptor(new LoadBalancerInterceptor(lbClient, lbRequestFactory));
        }

        OAuth2AuthorizedClientManager manager = authManager.getIfAvailable();
        if (manager != null) {
            builder.requestInterceptor((req, body, exec) -> {
                OAuth2AuthorizeRequest authReq = OAuth2AuthorizeRequest.withClientRegistrationId("payment-service")
                        .principal("payment-service")
                        .build();
                OAuth2AuthorizedClient client = manager.authorize(authReq);
                if (client != null && client.getAccessToken() != null) {
                    req.getHeaders().setBearerAuth(client.getAccessToken().getTokenValue());
                }
                return exec.execute(req, body);
            });
        }
        return HttpServiceProxyFactory.builderFor(RestClientAdapter.create(builder.build()))
                .build();
    }
}
