package vn.homecare.dispatch.client;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
@Component @Profile("stub")
public class BookingOwnershipClientStub implements BookingOwnershipClient {
    @Override public boolean canSelectCaregiver(UUID bookingId, UUID accountId) { return true; }
}
