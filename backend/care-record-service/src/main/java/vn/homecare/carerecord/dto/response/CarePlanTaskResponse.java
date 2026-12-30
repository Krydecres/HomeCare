package vn.homecare.carerecord.dto.response;

import java.time.LocalTime;
import java.util.UUID;

/** A care-plan task visible to an assigned caregiver or the recipient's customer. */
public record CarePlanTaskResponse(
        UUID id,
        String name,
        LocalTime scheduledTime,
        boolean required,
        String instructions,
        boolean requiresMedical) {}
