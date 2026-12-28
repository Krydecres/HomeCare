package vn.homecare.dispatch.dto.response;

/** Minimum information needed to decide on a shift before accepting an offer (US-06-003). */
public record OfferPreviewResponse(
        String wardCode,
        Double distanceKm,
        Integer age,
        String gender,
        String mobilityLevel,
        boolean infectiousPpeRequired,
        boolean hasIndoorCamera,
        boolean hasPets,
        boolean livesAlone,
        long grossVnd,
        long commissionVnd,
        long taxVnd,
        long netVnd,
        long incentiveVnd) {}
