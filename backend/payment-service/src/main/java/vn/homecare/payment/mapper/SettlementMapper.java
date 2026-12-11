package vn.homecare.payment.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import vn.homecare.payment.dto.response.PartnerSettlementLineResponse;
import vn.homecare.payment.dto.response.PartnerSettlementResponse;
import vn.homecare.payment.dto.response.ReconciliationExceptionResponse;
import vn.homecare.payment.entity.EarningLine;
import vn.homecare.payment.entity.PartnerSettlement;
import vn.homecare.payment.entity.ReconciliationException;

@Mapper
public interface SettlementMapper {

    @Mapping(target = "status", expression = "java(settlement.getStatus().name())")
    PartnerSettlementResponse toSettlement(PartnerSettlement settlement);

    @Mapping(target = "status", expression = "java(line.getStatus().name())")
    PartnerSettlementLineResponse toSettlementLine(EarningLine line);

    @Mapping(target = "source", expression = "java(ex.getSource().name())")
    @Mapping(target = "status", expression = "java(ex.getStatus().name())")
    ReconciliationExceptionResponse toException(ReconciliationException ex);
}
