package vn.homecare.gateway.dto.response;

/**
 * Response of GET /api/v1/me/ws-ticket (API-SV01-004): send {@code ticket} as STOMP CONNECT header {@code ticket}
 * within {@code expiresInSeconds}; it works once.
 */
public record WsTicketResponse(String ticket, long expiresInSeconds) {}
