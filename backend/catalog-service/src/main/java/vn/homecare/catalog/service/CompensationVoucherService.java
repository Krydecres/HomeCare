package vn.homecare.catalog.service;

import java.util.UUID;

public interface CompensationVoucherService {
    void issueForUnfilledReplacement(UUID shiftId, UUID customerAccountId, long shiftPriceVnd);
}
