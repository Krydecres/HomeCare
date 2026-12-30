package vn.homecare.carerecord.client.dto;

/** Phản hồi từ customer-service: kiểm tra quyền sở hữu care-recipient (API-SV05-018). */
public record CareRecipientOwnershipResponse(boolean owned) {}
