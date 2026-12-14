package vn.homecare.customer.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import vn.homecare.common.security.PiiMasker;
import vn.homecare.customer.dto.response.CareAddressResponse;
import vn.homecare.customer.dto.response.EmergencyContactResponse;
import vn.homecare.customer.entity.CareAddress;
import vn.homecare.customer.entity.EmergencyContact;

/** CareAddress and EmergencyContact mappers (NM-0224). */
@Mapper(componentModel = "spring", imports = PiiMasker.class)
public interface CareAddressMapper {

    @Mapping(target = "id", source = "address.id")
    @Mapping(target = "locationType", expression = "java(address.getLocationType().name())")
    CareAddressResponse toResponse(CareAddress address, String serviceAreaWarning);

    @Mapping(target = "phoneMasked", expression = "java(PiiMasker.maskPhone(contact.getPhone()))")
    EmergencyContactResponse toEmergencyContactResponse(EmergencyContact contact);
}
