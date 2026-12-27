package vn.homecare.dispatch.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.LocalDate;

@JsonIgnoreProperties(ignoreUnknown = true)
public record CareContextView(
        Double latitude,
        Double longitude,
        boolean livesAlone,
        String dependencyLevel,
        LocalDate dateOfBirth,
        String gender,
        String mobilityLevel,
        boolean infectiousPpeRequired,
        boolean hasIndoorCamera,
        boolean hasPets,
        String wardCode) {}
