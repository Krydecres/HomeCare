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
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

/** Internal HTTP interface clients for care-record-service (R-07). Calls caregiver-service and customer-service
 * through Eureka with timeouts. Replaced by Stub* beans under @Profile("stub") (R-37). */
@Configuration
public class InternalClientConfig {

    private static final String CAREGIVER_URL = "http://caregiver-service";
    private static final String CUSTOMER_URL = "http://customer-service";

    @Bean
    @Profile("!stub")
    public CaregiverProfileClient caregiverProfileClient(
            ObjectProvider<LoadBalancerClient> loadBalancerClient,
            ObjectProvider<LoadBalancerRequestFactory> loadBalancerRequestFactory,
            @Value("${homecare.internal.client-connect-timeout:PT2S}") Duration connectTimeout,
            @Value("${homecare.internal.client-read-timeout:PT5S}") Duration readTimeout) {
        return buildClient(
                CAREGIVER_URL,
                CaregiverProfileClient.class,
                loadBalancerClient,
                loadBalancerRequestFactory,
                connectTimeout,
                readTimeout);
    }

    @Bean
    @Profile("!stub")
    public CustomerCareRecipientClient customerCareRecipientClient(
            ObjectProvider<LoadBalancerClient> loadBalancerClient,
            ObjectProvider<LoadBalancerRequestFactory> loadBalancerRequestFactory,
            @Value("${homecare.internal.client-connect-timeout:PT2S}") Duration connectTimeout,
            @Value("${homecare.internal.client-read-timeout:PT5S}") Duration readTimeout) {
        return buildClient(
                CUSTOMER_URL,
                CustomerCareRecipientClient.class,
                loadBalancerClient,
                loadBalancerRequestFactory,
                connectTimeout,
                readTimeout);
    }

    private static <T> T buildClient(
            String baseUrl,
            Class<T> clientType,
            ObjectProvider<LoadBalancerClient> loadBalancerClient,
            ObjectProvider<LoadBalancerRequestFactory> loadBalancerRequestFactory,
            Duration connectTimeout,
            Duration readTimeout) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout((int) connectTimeout.toMillis());
        requestFactory.setReadTimeout((int) readTimeout.toMillis());

        RestClient.Builder builder = RestClient.builder().baseUrl(baseUrl).requestFactory(requestFactory);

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
