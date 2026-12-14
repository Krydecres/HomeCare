package vn.homecare.customer.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import vn.homecare.common.security.PiiMasker;
import vn.homecare.customer.dto.response.CaregiverPreferenceResponse;
import vn.homecare.customer.dto.response.CustomerProfileResponse;
import vn.homecare.customer.entity.CaregiverPreference;
import vn.homecare.customer.entity.Customer;

/** Customer and CaregiverPreference mappers (NM-0224). */
@Mapper(componentModel = "spring", imports = PiiMasker.class)
public interface CustomerMapper {

    @Mapping(target = "phoneMasked", expression = "java(PiiMasker.maskPhone(customer.getPhone()))")
    CustomerProfileResponse toProfileResponse(Customer customer);

    @Mapping(target = "preference", expression = "java(pref.getPreference().name())")
    CaregiverPreferenceResponse toPreferenceResponse(CaregiverPreference pref);
}
