package vn.homecare.catalog.mapper;

import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import vn.homecare.catalog.dto.response.CareServiceDetailResponse;
import vn.homecare.catalog.dto.response.CareServiceSummaryResponse;
import vn.homecare.catalog.dto.response.ServicePackageResponse;
import vn.homecare.catalog.dto.response.ServicePriceResponse;
import vn.homecare.catalog.dto.response.ServiceRequirementResponse;
import vn.homecare.catalog.dto.response.SurchargeResponse;
import vn.homecare.catalog.entity.CareService;

/** CareService → DTOs (R-06, NM-0241). */
@Mapper(componentModel = "spring")
public interface CareServiceMapper {

    @Mapping(target = "id", source = "service.id")
    @Mapping(target = "category", expression = "java(service.getCategory().name())")
    CareServiceSummaryResponse toSummary(CareService service, long startingPriceVnd, String startingPriceUnit);

    @Mapping(target = "id", source = "service.id")
    @Mapping(target = "category", expression = "java(service.getCategory().name())")
    CareServiceDetailResponse toDetail(
            CareService service,
            List<ServicePriceResponse> prices,
            List<SurchargeResponse> surcharges,
            List<ServicePackageResponse> packages);

    @Mapping(target = "careServiceId", source = "id")
    @Mapping(target = "category", expression = "java(service.getCategory().name())")
    ServiceRequirementResponse toRequirement(CareService service);
}
