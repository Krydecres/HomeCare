package vn.homecare.notification.config;

import java.time.Clock;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;
import org.springframework.cloud.client.loadbalancer.LoadBalancerInterceptor;
import org.springframework.cloud.client.loadbalancer.LoadBalancerRequestFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.javamail.JavaMailSender;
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
import tools.jackson.databind.json.JsonMapper;
import vn.homecare.common.security.WsTicketCodec;
import vn.homecare.notification.client.CareContextClient;
import vn.homecare.notification.client.EmailSender;
import vn.homecare.notification.client.IdentityAccountClient;
import vn.homecare.notification.client.LoggingEmailSender;
import vn.homecare.notification.client.MaskedCallProvider;
import vn.homecare.notification.client.MockMaskedCallProvider;
import vn.homecare.notification.client.MockSmsSender;
import vn.homecare.notification.client.SmsSender;
import vn.homecare.notification.client.SmtpEmailSender;
import vn.homecare.notification.client.VapidWebPushSender;
import vn.homecare.notification.client.WebPushSender;

/**
 * Outgoing side of notification-service: internal calls with its own service account (client credentials, never the
 * user's token), and the channel senders (mock SMS / masked calls, SMTP or logged e-mail, JDK Web Push).
 */
@Configuration
@EnableConfigurationProperties(NotificationProperties.class)
public class NotificationClientConfig {

    static final String REGISTRATION_ID = "notification-service";

    @Bean
    public AuthorizedClientServiceOAuth2AuthorizedClientManager serviceAccountClientManager(
            ClientRegistrationRepository registrations, OAuth2AuthorizedClientService authorizedClients) {
        var manager = new AuthorizedClientServiceOAuth2AuthorizedClientManager(registrations, authorizedClients);
        manager.setAuthorizedClientProvider(OAuth2AuthorizedClientProviderBuilder.builder()
                .clientCredentials()
                .build());
        return manager;
    }

    private static OAuth2ClientHttpRequestInterceptor serviceAccount(
            AuthorizedClientServiceOAuth2AuthorizedClientManager manager) {
        OAuth2ClientHttpRequestInterceptor interceptor = new OAuth2ClientHttpRequestInterceptor(manager);
        interceptor.setClientRegistrationIdResolver(request -> REGISTRATION_ID);
        interceptor.setPrincipalResolver(request -> new AnonymousAuthenticationToken(
                REGISTRATION_ID, REGISTRATION_ID, AuthorityUtils.createAuthorityList("ROLE_SYSTEM")));
        return interceptor;
    }

    /**
     * Eureka load balancing only for our own clients. Deliberately NOT a {@code @LoadBalanced RestClient.Builder} bean:
     * the Eureka client would pick that builder up and try to resolve "discovery-server" as a service id, so the
     * service never registers.
     */
    private static <T> T client(
            LoadBalancerClient loadBalancer,
            LoadBalancerRequestFactory requestFactory,
            String service,
            AuthorizedClientServiceOAuth2AuthorizedClientManager manager,
            Class<T> type) {
        RestClient restClient = RestClient.builder()
                .baseUrl("http://" + service)
                .requestInterceptor(new LoadBalancerInterceptor(loadBalancer, requestFactory))
                .requestInterceptor(serviceAccount(manager))
                .build();
        return HttpServiceProxyFactory.builderFor(RestClientAdapter.create(restClient))
                .build()
                .createClient(type);
    }

    @Bean
    public IdentityAccountClient identityAccountClient(
            LoadBalancerClient loadBalancer,
            LoadBalancerRequestFactory requestFactory,
            AuthorizedClientServiceOAuth2AuthorizedClientManager manager) {
        return client(loadBalancer, requestFactory, "identity-service", manager, IdentityAccountClient.class);
    }

    @Bean
    public CareContextClient careContextClient(
            LoadBalancerClient loadBalancer,
            LoadBalancerRequestFactory requestFactory,
            AuthorizedClientServiceOAuth2AuthorizedClientManager manager) {
        return client(loadBalancer, requestFactory, "customer-service", manager, CareContextClient.class);
    }

    @Bean
    public SmsSender smsSender(NotificationProperties properties) {
        if (!"log".equals(properties.smsMode())) {
            throw new IllegalStateException("Only the mock SMS sender exists (OQ-043): set SMS_MODE=log");
        }
        return new MockSmsSender();
    }

    @Bean
    public EmailSender emailSender(
            @Value("${spring.mail.host:}") String smtpHost,
            ObjectProvider<JavaMailSender> mailSender,
            NotificationProperties properties) {
        JavaMailSender sender = mailSender.getIfAvailable();
        return smtpHost.isBlank() || sender == null
                ? new LoggingEmailSender()
                : new SmtpEmailSender(sender, properties.mailFrom());
    }

    @Bean
    public WebPushSender webPushSender(Clock clock) {
        return new VapidWebPushSender(clock);
    }

    @Bean
    public MaskedCallProvider maskedCallProvider(NotificationProperties properties, Clock clock) {
        return new MockMaskedCallProvider(properties.hotline(), clock);
    }

    /** Same secret as api-gateway (env WS_TICKET_SECRET). */
    @Bean
    public WsTicketCodec wsTicketCodec(
            @Value("${homecare.security.ws-ticket-secret:}") String secret, JsonMapper jsonMapper, Clock clock) {
        return new WsTicketCodec(secret, jsonMapper, clock);
    }
}
