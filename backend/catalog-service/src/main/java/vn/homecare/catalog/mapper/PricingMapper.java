package vn.homecare.catalog.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import vn.homecare.catalog.dto.response.ServicePackageResponse;
import vn.homecare.catalog.dto.response.ServicePriceResponse;
import vn.homecare.catalog.dto.response.SurchargeResponse;
import vn.homecare.catalog.entity.ServicePackage;
import vn.homecare.catalog.entity.ServicePrice;
import vn.homecare.catalog.entity.Surcharge;

/** Pricing, surcharge, and package mappers (NM-0241). */
@Mapper(componentModel = "spring")
public interface PricingMapper {

    @Mapping(target = "priceUnit", expression = "java(price.getPriceUnit().name())")
    ServicePriceResponse toPriceResponse(ServicePrice price);

    @Mapping(target = "surchargeType", expression = "java(surcharge.getSurchargeType().name())")
    SurchargeResponse toSurchargeResponse(Surcharge surcharge);

    @Mapping(target = "id", source = "pkg.id")
    @Mapping(target = "name", source = "pkg.name")
    ServicePackageResponse toPackageResponse(ServicePackage pkg, String careServiceName);
}
