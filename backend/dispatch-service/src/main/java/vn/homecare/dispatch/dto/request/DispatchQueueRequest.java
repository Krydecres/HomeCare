package vn.homecare.dispatch.dto.request;

public record DispatchQueueRequest(String status, Boolean urgent, int page, int size) {}
