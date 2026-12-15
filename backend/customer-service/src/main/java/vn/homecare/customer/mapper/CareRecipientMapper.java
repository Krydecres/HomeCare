package vn.homecare.customer.mapper;

import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import vn.homecare.customer.dto.response.CareAddressResponse;
import vn.homecare.customer.dto.response.CareRecipientResponse;
import vn.homecare.customer.dto.response.CareRecipientSummaryResponse;
import vn.homecare.customer.dto.response.EmergencyContactResponse;
import vn.homecare.customer.dto.response.GuardianshipResponse;
import vn.homecare.customer.dto.response.HealthProfileResponse;
import vn.homecare.customer.dto.response.RecipientConsentResponse;
import vn.homecare.customer.entity.CareRecipient;
import vn.homecare.customer.entity.Guardianship;
import vn.homecare.customer.entity.HealthProfile;
import vn.homecare.customer.entity.RecipientConsent;

/** CareRecipient, HealthProfile, Guardianship, and RecipientConsent mappers (NM-0224). */
@Mapper(componentModel = "spring")
public interface CareRecipientMapper {

    @Mapping(target = "id", source = "recipient.id")
    @Mapping(target = "gender", expression = "java(recipient.getGender().name())")
    @Mapping(target = "recipientType", expression = "java(recipient.getRecipientType().name())")
    @Mapping(target = "mobilityLevel", expression = "java(recipient.getMobilityLevel().name())")
    @Mapping(target = "cognitiveStatus", expression = "java(recipient.getCognitiveStatus().name())")
    @Mapping(target = "dependencyLevel", expression = "java(recipient.getDependencyLevel().name())")
    @Mapping(target = "requiresTwoCaregiversWarning", expression = "java(recipient.requiresTwoCaregiversWarning())")
    CareRecipientSummaryResponse toSummary(
            CareRecipient recipient, String guardianRole, String primaryWardCode, boolean readyForBooking);

    @Mapping(target = "id", source = "recipient.id")
    @Mapping(target = "createdAt", source = "recipient.createdAt")
    @Mapping(target = "updatedAt", source = "recipient.updatedAt")
    @Mapping(target = "gender", expression = "java(recipient.getGender().name())")
    @Mapping(target = "recipientType", expression = "java(recipient.getRecipientType().name())")
    @Mapping(target = "mobilityLevel", expression = "java(recipient.getMobilityLevel().name())")
    @Mapping(target = "cognitiveStatus", expression = "java(recipient.getCognitiveStatus().name())")
    @Mapping(target = "dependencyLevel", expression = "java(recipient.getDependencyLevel().name())")
    @Mapping(target = "requiresTwoCaregiversWarning", expression = "java(recipient.requiresTwoCaregiversWarning())")
    CareRecipientResponse toResponse(
            CareRecipient recipient,
            String bhytNumberMasked,
            boolean highDependencyAloneSuggestion,
            List<String> safetyProtocols,
            HealthProfileResponse healthProfile,
            List<CareAddressResponse> addresses,
            List<EmergencyContactResponse> emergencyContacts);

    @Mapping(target = "id", source = "profile.id")
    @Mapping(target = "updatedAt", source = "profile.updatedAt")
    @Mapping(target = "infectiousDetail", source = "effectiveInfectiousDetail")
    @Mapping(target = "dischargeDocumentKeys", source = "dischargeDocuments")
    HealthProfileResponse toHealthProfileResponse(
            HealthProfile profile, String effectiveInfectiousDetail, List<String> dischargeDocuments);

    @Mapping(target = "id", source = "guardianship.id")
    @Mapping(target = "guardianRole", expression = "java(guardianship.getGuardianRole().name())")
    GuardianshipResponse toGuardianshipResponse(
            Guardianship guardianship, String guardianFullName, String invitedPhoneMasked, String inviteToken);

    @Mapping(target = "consentType", expression = "java(consent.getConsentType().name())")
    RecipientConsentResponse toConsentResponse(RecipientConsent consent);
}
