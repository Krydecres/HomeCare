package vn.homecare.caregiver.dto.response;

/** Decrypted private identity image returned only through the authenticated Admin endpoint. */
public record IdentityImageResponse(byte[] content, String contentType) {}
