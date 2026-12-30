package vn.homecare.dispatch.config;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;
import org.springframework.cloud.client.loadbalancer.LoadBalancerInterceptor;
import org.springframework.cloud.client.loadbalancer.LoadBalancerRequestFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.client.JdkClientHttpRequestFactory;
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
import vn.homecare.dispatch.client.BookingOwnershipClient;
import vn.homecare.dispatch.client.BookingShiftClient;
import vn.homecare.dispatch.client.CareContextClient;
import vn.homecare.dispatch.client.CaregiverAccountClient;
import vn.homecare.dispatch.client.CaregiverCandidateClient;
import vn.homecare.dispatch.client.CatalogRequirementClient;
import vn.homecare.dispatch.client.EarningEstimateClient;
import vn.homecare.dispatch.client.PartnerApproverClient;

@Configuration
public class DispatchClientConfig {
    @Bean
    @Profile("!stub")
    public AuthorizedClientServiceOAuth2AuthorizedClientManager dispatchServiceAccountManager(
            ClientRegistrationRepository registrations, OAuth2AuthorizedClientService authorizedClients) {
        var manager = new AuthorizedClientServiceOAuth2AuthorizedClientManager(registrations, authorizedClients);
        manager.setAuthorizedClientProvider(OAuth2AuthorizedClientProviderBuilder.builder()
                .clientCredentials()
                .build());
        return manager;
    }

    /**
     * Load balancing is attached to each client only. A global {@code @LoadBalanced RestClient.Builder} bean is also
     * picked up by the Eureka client, which then cannot resolve discovery-server and never registers this service.
     */
    private static RestClient.Builder loadBalancedBuilder(
            ObjectProvider<LoadBalancerClient> loadBalancer, ObjectProvider<LoadBalancerRequestFactory> requests) {
        var httpClient = java.net.http.HttpClient.newBuilder()
                .connectTimeout(java.time.Duration.ofSeconds(2))
                .build();
        var requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(java.time.Duration.ofSeconds(3));
        RestClient.Builder builder = RestClient.builder().requestFactory(requestFactory);
        LoadBalancerClient client = loadBalancer.getIfAvailable();
        LoadBalancerRequestFactory factory = requests.getIfAvailable();
        if (client != null && factory != null) {
            builder.requestInterceptor(new LoadBalancerInterceptor(client, factory));
        }
        return builder;
    }

    @Bean
    @Profile("!stub")
    public OAuth2ClientHttpRequestInterceptor dispatchServiceAccountInterceptor(
            AuthorizedClientServiceOAuth2AuthorizedClientManager manager) {
        OAuth2ClientHttpRequestInterceptor interceptor = new OAuth2ClientHttpRequestInterceptor(manager);
        interceptor.setClientRegistrationIdResolver(request -> "dispatch-service");
        interceptor.setPrincipalResolver(request -> new AnonymousAuthenticationToken(
                "dispatch-service", "dispatch-service", AuthorityUtils.createAuthorityList("ROLE_SYSTEM")));
        return interceptor;
    }

    @Bean
    @Profile("!stub")
    public CaregiverCandidateClient caregiverCandidateClient(
            ObjectProvider<LoadBalancerClient> loadBalancer,
            ObjectProvider<LoadBalancerRequestFactory> requests,
            OAuth2ClientHttpRequestInterceptor interceptor) {
        return create(
                loadBalancedBuilder(loadBalancer, requests),
                interceptor,
                "http://caregiver-service",
                CaregiverCandidateClient.class);
    }

    @Bean
    @Profile("!stub")
    public PartnerApproverClient partnerApproverClient(
            ObjectProvider<LoadBalancerClient> loadBalancer,
            ObjectProvider<LoadBalancerRequestFactory> requests,
            OAuth2ClientHttpRequestInterceptor interceptor) {
        return create(
                loadBalancedBuilder(loadBalancer, requests),
                interceptor,
                "http://caregiver-service",
                PartnerApproverClient.class);
    }

    @Bean
    @Profile("!stub")
    public CatalogRequirementClient catalogRequirementClient(
            ObjectProvider<LoadBalancerClient> loadBalancer,
            ObjectProvider<LoadBalancerRequestFactory> requests,
            OAuth2ClientHttpRequestInterceptor interceptor) {
        return create(
                loadBalancedBuilder(loadBalancer, requests),
                interceptor,
                "http://catalog-service",
                CatalogRequirementClient.class);
    }

    @Bean
    @Profile("!stub")
    public CareContextClient careContextClient(
            ObjectProvider<LoadBalancerClient> loadBalancer,
            ObjectProvider<LoadBalancerRequestFactory> requests,
            OAuth2ClientHttpRequestInterceptor interceptor) {
        return create(
                loadBalancedBuilder(loadBalancer, requests),
                interceptor,
                "http://customer-service",
                CareContextClient.class);
    }

    @Bean
    @Profile("!stub")
    public CaregiverAccountClient caregiverAccountClient(
            ObjectProvider<LoadBalancerClient> loadBalancer,
            ObjectProvider<LoadBalancerRequestFactory> requests,
            OAuth2ClientHttpRequestInterceptor interceptor) {
        return create(
                loadBalancedBuilder(loadBalancer, requests),
                interceptor,
                "http://caregiver-service",
                CaregiverAccountClient.class);
    }

    @Bean
    @Profile("!stub")
    public BookingOwnershipClient bookingOwnershipClient(
            ObjectProvider<LoadBalancerClient> loadBalancer,
            ObjectProvider<LoadBalancerRequestFactory> requests,
            OAuth2ClientHttpRequestInterceptor interceptor) {
        return create(
                loadBalancedBuilder(loadBalancer, requests),
                interceptor,
                "http://booking-service",
                BookingOwnershipClient.class);
    }

    @Bean
    @Profile("!stub")
    public BookingShiftClient bookingShiftClient(
            ObjectProvider<LoadBalancerClient> loadBalancer,
            ObjectProvider<LoadBalancerRequestFactory> requests,
            OAuth2ClientHttpRequestInterceptor interceptor) {
        return create(
                loadBalancedBuilder(loadBalancer, requests),
                interceptor,
                "http://booking-service",
                BookingShiftClient.class);
    }

    @Bean
    @Profile("!stub")
    public EarningEstimateClient earningEstimateClient(
            ObjectProvider<LoadBalancerClient> loadBalancer,
            ObjectProvider<LoadBalancerRequestFactory> requests,
            OAuth2ClientHttpRequestInterceptor interceptor) {
        return create(
                loadBalancedBuilder(loadBalancer, requests),
                interceptor,
                "http://payment-service",
                EarningEstimateClient.class);
    }

    private static <T> T create(
            RestClient.Builder builder, OAuth2ClientHttpRequestInterceptor interceptor, String url, Class<T> type) {
        RestClient client = builder.baseUrl(url).requestInterceptor(interceptor).build();
        return HttpServiceProxyFactory.builderFor(RestClientAdapter.create(client))
                .build()
                .createClient(type);
    }
}
