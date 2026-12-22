package vn.homecare.dispatch.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record CareContextView(Double latitude, Double longitude, boolean livesAlone, String dependencyLevel) {}
