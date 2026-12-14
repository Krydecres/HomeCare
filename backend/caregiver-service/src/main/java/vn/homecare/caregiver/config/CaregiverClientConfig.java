package vn.homecare.caregiver.config;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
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
import vn.homecare.caregiver.client.IdentityRoleClient;
import vn.homecare.caregiver.client.BookingProfileAccessClient;
@Configuration
public class CaregiverClientConfig {
    @Bean
    public AuthorizedClientServiceOAuth2AuthorizedClientManager caregiverServiceAccountManager(
            ClientRegistrationRepository registrations, OAuth2AuthorizedClientService authorizedClients) {
        var manager = new AuthorizedClientServiceOAuth2AuthorizedClientManager(registrations, authorizedClients);
        manager.setAuthorizedClientProvider(OAuth2AuthorizedClientProviderBuilder.builder().clientCredentials().build());
        return manager;
    }
    @Bean @LoadBalanced
    public RestClient.Builder caregiverLoadBalancedRestClientBuilder() { return RestClient.builder(); }
    @Bean @Profile("!stub")
    public IdentityRoleClient identityRoleClient(RestClient.Builder caregiverLoadBalancedRestClientBuilder,
            AuthorizedClientServiceOAuth2AuthorizedClientManager manager) {
        OAuth2ClientHttpRequestInterceptor interceptor = new OAuth2ClientHttpRequestInterceptor(manager);
        interceptor.setClientRegistrationIdResolver(request -> "caregiver-service");
        interceptor.setPrincipalResolver(request -> new AnonymousAuthenticationToken("caregiver-service",
                "caregiver-service", AuthorityUtils.createAuthorityList("ROLE_SYSTEM")));
        RestClient client = caregiverLoadBalancedRestClientBuilder.clone().baseUrl("http://identity-service")
                .requestInterceptor(interceptor).build();
        return HttpServiceProxyFactory.builderFor(RestClientAdapter.create(client)).build().createClient(IdentityRoleClient.class);
    }
    @Bean @Profile("!stub")
    public BookingProfileAccessClient bookingProfileAccessClient(RestClient.Builder caregiverLoadBalancedRestClientBuilder,
            AuthorizedClientServiceOAuth2AuthorizedClientManager manager) {
        OAuth2ClientHttpRequestInterceptor interceptor = new OAuth2ClientHttpRequestInterceptor(manager);
        interceptor.setClientRegistrationIdResolver(request -> "caregiver-service");
        interceptor.setPrincipalResolver(request -> new AnonymousAuthenticationToken("caregiver-service",
                "caregiver-service", AuthorityUtils.createAuthorityList("ROLE_SYSTEM")));
        RestClient client = caregiverLoadBalancedRestClientBuilder.clone().baseUrl("http://booking-service")
                .requestInterceptor(interceptor).build();
        return HttpServiceProxyFactory.builderFor(RestClientAdapter.create(client)).build().createClient(BookingProfileAccessClient.class);
    }
}
