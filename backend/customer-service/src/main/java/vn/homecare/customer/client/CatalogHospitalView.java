package vn.homecare.customer.client;

import java.util.UUID;

/** Tolerant reader view of catalog-service {@code HospitalResponse} (US-02-012). */
public record CatalogHospitalView(
        UUID id, String name, String wardCode, double latitude, double longitude, boolean visible) {}
