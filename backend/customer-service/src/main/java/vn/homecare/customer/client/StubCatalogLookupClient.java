package vn.homecare.customer.client;

import java.util.UUID;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Local stand-in for {@link CatalogLookupClient} enabled ONLY under {@code @Profile("stub")} (R-37). */
@Component
@Primary
@Profile("stub")
public class StubCatalogLookupClient implements CatalogLookupClient {

    @Override
    public CatalogAreaView getServiceArea(String wardCode) {
        String normalized = wardCode == null ? "GL-QNN" : wardCode.trim().toUpperCase();
        String status = "GL-QNN".equals(normalized) ? "ACTIVE" : "COMING_SOON";
        return new CatalogAreaView(normalized, "GL", "Tỉnh Gia Lai", "Phường Quy Nhơn Nam", status);
    }

    @Override
    public CatalogHospitalView getHospital(UUID id) {
        return new CatalogHospitalView(
                id, "Bệnh viện Đa khoa Tỉnh Gia Lai – Cơ sở Quy Nhơn", "GL-QNN", 13.7695, 109.2286, true);
    }
}
