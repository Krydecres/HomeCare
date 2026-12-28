package vn.homecare.caregiver.dto.request;

import java.util.List;
import org.springframework.web.multipart.MultipartFile;

/** Additional fields for medical license and degree uploads (US-03-003). */
public record ProfessionalDocumentDetails(
        String issuingAuthority,
        List<String> scopeServiceCodes,
        String degreeSchool,
        String degreeMajor,
        Integer graduationYear,
        MultipartFile backFile) {}
