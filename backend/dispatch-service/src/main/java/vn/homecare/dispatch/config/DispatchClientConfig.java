package vn.homecare.dispatch.config;

import org.springframework.cloud.client.loadbalancer.LoadBalanced;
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

    @Bean
    @LoadBalanced
    public RestClient.Builder dispatchLoadBalancedRestClientBuilder() {
        var httpClient = java.net.http.HttpClient.newBuilder()
                .connectTimeout(java.time.Duration.ofSeconds(2))
                .build();
        var requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(java.time.Duration.ofSeconds(3));
        return RestClient.builder().requestFactory(requestFactory);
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
            RestClient.Builder builder, OAuth2ClientHttpRequestInterceptor interceptor) {
        return create(builder, interceptor, "http://caregiver-service", CaregiverCandidateClient.class);
    }

    @Bean
    @Profile("!stub")
    public PartnerApproverClient partnerApproverClient(
            RestClient.Builder builder, OAuth2ClientHttpRequestInterceptor interceptor) {
        return create(builder, interceptor, "http://caregiver-service", PartnerApproverClient.class);
    }

    @Bean
    @Profile("!stub")
    public CatalogRequirementClient catalogRequirementClient(
            RestClient.Builder builder, OAuth2ClientHttpRequestInterceptor interceptor) {
        return create(builder, interceptor, "http://catalog-service", CatalogRequirementClient.class);
    }

    @Bean
    @Profile("!stub")
    public CareContextClient careContextClient(
            RestClient.Builder builder, OAuth2ClientHttpRequestInterceptor interceptor) {
        return create(builder, interceptor, "http://customer-service", CareContextClient.class);
    }

    @Bean
    @Profile("!stub")
    public CaregiverAccountClient caregiverAccountClient(
            RestClient.Builder builder, OAuth2ClientHttpRequestInterceptor interceptor) {
        return create(builder, interceptor, "http://caregiver-service", CaregiverAccountClient.class);
    }

    @Bean
    @Profile("!stub")
    public BookingOwnershipClient bookingOwnershipClient(
            RestClient.Builder builder, OAuth2ClientHttpRequestInterceptor interceptor) {
        return create(builder, interceptor, "http://booking-service", BookingOwnershipClient.class);
    }

    @Bean
    @Profile("!stub")
    public BookingShiftClient bookingShiftClient(
            RestClient.Builder builder, OAuth2ClientHttpRequestInterceptor interceptor) {
        return create(builder, interceptor, "http://booking-service", BookingShiftClient.class);
    }

    @Bean
    @Profile("!stub")
    public EarningEstimateClient earningEstimateClient(
            RestClient.Builder builder, OAuth2ClientHttpRequestInterceptor interceptor) {
        return create(builder, interceptor, "http://payment-service", EarningEstimateClient.class);
    }

    private static <T> T create(
            RestClient.Builder builder, OAuth2ClientHttpRequestInterceptor interceptor, String url, Class<T> type) {
        RestClient client =
                builder.clone().baseUrl(url).requestInterceptor(interceptor).build();
        return HttpServiceProxyFactory.builderFor(RestClientAdapter.create(client))
                .build()
                .createClient(type);
    }
}
