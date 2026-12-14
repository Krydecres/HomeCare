package vn.homecare.customer.config;

import java.util.List;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;
import org.springframework.cloud.client.loadbalancer.LoadBalancerInterceptor;
import org.springframework.cloud.client.loadbalancer.LoadBalancerRequestFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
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
import vn.homecare.customer.client.CatalogLookupClient;

/** Outgoing HTTP clients (Eureka + service account) and RabbitMQ consumer queues for customer-service. */
@Configuration
public class CustomerServiceConfig {

    static final String REGISTRATION_ID = "customer-service";

    @Bean
    public AuthorizedClientServiceOAuth2AuthorizedClientManager serviceAccountClientManager(
            ClientRegistrationRepository registrations, OAuth2AuthorizedClientService authorizedClients) {
        var manager = new AuthorizedClientServiceOAuth2AuthorizedClientManager(registrations, authorizedClients);
        manager.setAuthorizedClientProvider(OAuth2AuthorizedClientProviderBuilder.builder()
                .clientCredentials()
                .build());
        return manager;
    }

    @Bean
    public CatalogLookupClient catalogLookupClient(
            LoadBalancerClient loadBalancer,
            LoadBalancerRequestFactory requestFactory,
            AuthorizedClientServiceOAuth2AuthorizedClientManager manager) {
        OAuth2ClientHttpRequestInterceptor auth = new OAuth2ClientHttpRequestInterceptor(manager);
        auth.setClientRegistrationIdResolver(request -> REGISTRATION_ID);
        auth.setPrincipalResolver(request -> new AnonymousAuthenticationToken(
                REGISTRATION_ID, REGISTRATION_ID, AuthorityUtils.createAuthorityList("ROLE_SYSTEM")));

        RestClient restClient = RestClient.builder()
                .baseUrl("http://catalog-service")
                .requestInterceptor(new LoadBalancerInterceptor(loadBalancer, requestFactory))
                .requestInterceptor(auth)
                .build();
        return HttpServiceProxyFactory.builderFor(RestClientAdapter.create(restClient))
                .build()
                .createClient(CatalogLookupClient.class);
    }

    @Bean
    public Declarables customerEventQueues(TopicExchange homecareEventsExchange) {
        List<String> keys = List.of("account.registered", "account.deleted", "dispatch.assigned", "booking.cancelled");
        return new Declarables(keys.stream()
                .flatMap(key -> {
                    String qName = "customer-service." + key;
                    Queue dlq = QueueBuilder.durable(qName + ".dlq").build();
                    Queue queue = QueueBuilder.durable(qName)
                            .deadLetterExchange("")
                            .deadLetterRoutingKey(dlq.getName())
                            .build();
                    Binding binding = BindingBuilder.bind(queue)
                            .to(homecareEventsExchange)
                            .with(key);
                    return java.util.stream.Stream.of(dlq, queue, binding);
                })
                .toList());
    }
}
