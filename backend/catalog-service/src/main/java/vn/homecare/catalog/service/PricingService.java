package vn.homecare.catalog.service;

import java.util.List;
import java.util.UUID;
import vn.homecare.catalog.dto.request.PriceQuoteRequest;
import vn.homecare.catalog.dto.request.UpdateServicePricesRequest;
import vn.homecare.catalog.dto.request.UpdateSurchargesRequest;
import vn.homecare.catalog.dto.response.PriceQuoteResponse;
import vn.homecare.catalog.dto.response.ServicePriceResponse;
import vn.homecare.catalog.dto.response.SurchargeResponse;

public interface PricingService {
    List<ServicePriceResponse> updateServicePrices(UUID careServiceId, UpdateServicePricesRequest request);

    List<SurchargeResponse> listSurcharges(boolean activeOnly);

    List<SurchargeResponse> updateSurcharges(UpdateSurchargesRequest request);

    PriceQuoteResponse quote(PriceQuoteRequest request);
}
