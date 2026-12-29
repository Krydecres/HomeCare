package vn.homecare.dispatch.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.dispatch.service.MatchingService;

class InternalDispatchControllerTest {
    @Test
    void createRejectsCallersOtherThanBookingService() {
        MatchingService matchingService = mock(MatchingService.class);
        InternalDispatchController controller = new InternalDispatchController(matchingService);
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "none")
                .claim("azp", "untrusted-client")
                .build();

        BusinessException error = assertThrows(BusinessException.class, () -> controller.create(jwt, null));

        assertEquals("CALLER_NOT_ALLOWED", error.getErrorCode());
        assertEquals(403, error.getStatus().value());
        verifyNoInteractions(matchingService);
    }

    @Test
    void availabilityCountRejectsCallersOtherThanBookingService() {
        MatchingService matchingService = mock(MatchingService.class);
        InternalDispatchController controller = new InternalDispatchController(matchingService);
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "none")
                .claim("azp", "untrusted-client")
                .build();

        BusinessException error = assertThrows(
                BusinessException.class,
                () -> controller.availabilityCount(
                        jwt, UUID.randomUUID(), Instant.now(), Instant.now().plusSeconds(3600)));

        assertEquals("CALLER_NOT_ALLOWED", error.getErrorCode());
        assertEquals(403, error.getStatus().value());
        verifyNoInteractions(matchingService);
    }
}
