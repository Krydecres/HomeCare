package vn.homecare.payment.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import vn.homecare.payment.dto.response.PayoutBatchResponse;
import vn.homecare.payment.dto.response.PayoutResponse;
import vn.homecare.payment.entity.Payout;
import vn.homecare.payment.entity.PayoutBatch;

@Mapper
public interface PayoutMapper {

    @Mapping(target = "status", expression = "java(payout.getStatus().name())")
    PayoutResponse toPayout(Payout payout);

    @Mapping(target = "status", expression = "java(batch.getStatus().name())")
    PayoutBatchResponse toBatch(PayoutBatch batch);
}
