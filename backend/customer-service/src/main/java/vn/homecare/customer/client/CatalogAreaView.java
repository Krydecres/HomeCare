package vn.homecare.customer.client;

/** Tolerant reader view of catalog-service {@code ServiceAreaResponse} (US-02-003). */
public record CatalogAreaView(String wardCode, String provinceCode, String provinceName, String name, String status) {}
