package vn.homecare.catalog.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import vn.homecare.catalog.dto.response.PolicyVersionResponse;
import vn.homecare.catalog.dto.response.PromotionResponse;
import vn.homecare.catalog.dto.response.ServiceAreaResponse;
import vn.homecare.catalog.entity.PolicyVersion;
import vn.homecare.catalog.entity.Promotion;
import vn.homecare.catalog.entity.ServiceArea;

/** Policy, promotion, and service area mappers (NM-0241). */
@Mapper(componentModel = "spring")
public interface PolicyMapper {

    @Mapping(target = "status", expression = "java(policy.getStatus().name())")
    PolicyVersionResponse toPolicyResponse(PolicyVersion policy);

    @Mapping(target = "discountType", expression = "java(promotion.getDiscountType().name())")
    PromotionResponse toPromotionResponse(Promotion promotion);

    @Mapping(target = "id", source = "area.id")
    @Mapping(target = "status", expression = "java(area.getStatus().name())")
    ServiceAreaResponse toAreaResponse(ServiceArea area, long waitlistCount);
}
