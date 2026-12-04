package vn.homecare.catalog.mapper;

import org.mapstruct.Mapper;
import vn.homecare.catalog.dto.response.HospitalResponse;
import vn.homecare.catalog.entity.Hospital;

/** Hospital entity → DTO mapper (NM-0241). */
@Mapper(componentModel = "spring")
public interface HospitalMapper {

    HospitalResponse toResponse(Hospital hospital);
}
