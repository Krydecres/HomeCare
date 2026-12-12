package vn.homecare.payment.client;

import java.util.function.Supplier;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import vn.homecare.common.exception.BusinessException;

/**
 * Resilience4j circuit-breaker executor for synchronous inter-service calls from payment-service to booking-service,
 * catalog-service, and caregiver-service (fault isolation / self-healing SOA).
 */
@Component
public class PaymentClientExecutor {

    private final CircuitBreakerFactory<?, ?> circuitBreakers;

    @Autowired
    public PaymentClientExecutor(ObjectProvider<CircuitBreakerFactory<?, ?>> circuitBreakersProvider) {
        this.circuitBreakers = circuitBreakersProvider.getIfAvailable();
    }

    public PaymentClientExecutor(CircuitBreakerFactory<?, ?> circuitBreakers) {
        this.circuitBreakers = circuitBreakers;
    }

    public <T> T execute(
            String serviceName,
            Supplier<T> supplier,
            String notFoundCode,
            String notFoundMessage,
            String unavailableCode,
            String unavailableMessage) {
        if (circuitBreakers == null) {
            try {
                return supplier.get();
            } catch (Throwable error) {
                throw mapFailure(error, notFoundCode, notFoundMessage, unavailableCode, unavailableMessage);
            }
        }
        return circuitBreakers.create(serviceName).run(supplier::get, error -> {
            throw mapFailure(error, notFoundCode, notFoundMessage, unavailableCode, unavailableMessage);
        });
    }

    /**
     * Executes an optional lookup where downstream {@code 404 Not Found} returns {@code null} instead of throwing,
     * while downstream unavailability/timeouts trip the circuit breaker and fail closed with {@code 503}.
     */
    public <T> T executeOptional(
            String serviceName, Supplier<T> supplier, String unavailableCode, String unavailableMessage) {
        Supplier<T> safeSupplier = () -> {
            try {
                return supplier.get();
            } catch (HttpClientErrorException.NotFound ignored) {
                return null;
            }
        };
        if (circuitBreakers == null) {
            try {
                return safeSupplier.get();
            } catch (Throwable error) {
                throw mapFailure(error, unavailableCode, unavailableMessage, unavailableCode, unavailableMessage);
            }
        }
        return circuitBreakers.create(serviceName).run(safeSupplier::get, error -> {
            throw mapFailure(error, unavailableCode, unavailableMessage, unavailableCode, unavailableMessage);
        });
    }

    private static BusinessException mapFailure(
            Throwable error,
            String notFoundCode,
            String notFoundMessage,
            String unavailableCode,
            String unavailableMessage) {
        if (error instanceof BusinessException be) {
            return be;
        }
        if (error instanceof HttpClientErrorException.NotFound) {
            return new BusinessException(HttpStatus.NOT_FOUND, notFoundCode, notFoundMessage);
        }
        if (error instanceof HttpClientErrorException hce
                && (hce.getStatusCode().value() == 400 || hce.getStatusCode().value() == 422)) {
            return new BusinessException(HttpStatus.UNPROCESSABLE_CONTENT, notFoundCode, notFoundMessage);
        }
        return new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, unavailableCode, unavailableMessage);
    }
}
