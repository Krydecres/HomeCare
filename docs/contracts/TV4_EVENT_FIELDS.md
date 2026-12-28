# TV4 event payloads — caregiver-service and dispatch-service

All messages use the shared `EventEnvelope<T>` on `homecare.events`: `eventId`, `eventType`, `occurredAt` (UTC), `producer`, `correlationId`, `version` and `payload`. Consumers deduplicate by `eventId`. Payloads contain identifiers and operational values only; they must not contain personal, health, or precise location data in clear text.

This file records the current TV4 implementation payloads. Cross-package reporting and notification fields in OQ-045 remain open; the rows below identify the current gaps and do not silently change that contract.

## Events produced by caregiver-service

| Routing key | Current payload fields |
|---|---|
| `caregiver.license-expiring` | `caregiverId`, `documentType`, `expiresAt` (date), `daysRemaining` |
| `caregiver.medical-license-expired` | `caregiverId`, `documentType`, `expiresAt` (date) |
| `caregiver.suspended` | `caregiverId`, `reasonCode`, `permanent`; some producers add `documentType`, `suspendedUntil`, `decidedBy`, or `partnerOrgId` |
| `caregiver.verified` | `caregiverId`, `partnerOrgId`, `verifiedAt` (UTC instant) |
| `caregiver.availability-changed` | `caregiverId` |
| `partner.license-expiring` | `partnerOrgId`, `expiresAt` (date), `daysRemaining` |
| `partner.license-expired` | `partnerOrgId`, `expiresAt` (date) |

## Events consumed by caregiver-service

| Routing key | Required payload fields |
|---|---|
| `shift.completed` | `shiftId`, `caregiverId` |
| `review.submitted` | `targetType`, `targetId`, `rating` |
| `incident.closed` | `incidentId`, `caregiverId`, `caregiverAtFault` |

## Events produced by dispatch-service

| Routing key | Current payload fields | OQ-045 reporting/notification fields not present today |
|---|---|---|
| `dispatch.assigned` | `shiftId`, `bookingId`, `caregiverId` | `customerAccountId`, `caregiverAccountId`, `startTime`, `endTime` |
| `dispatch.no-match` | `shiftId`, `bookingId`, `reasonCode`, `replacementRequested`, `previousCaregiverId` (khi thay thế), `wardCode` (nếu có), `careServiceId`, `startTime` | `waitlisted` |
| `dispatch.replacement-needed` | `shiftId`, `bookingId`, `reasonCode`, `previousCaregiverId` (khi đã gán) | confirm any additional consumer fields under OQ-045 |
| `offer.sent` | `offerId`, `shiftId`, `caregiverId`, `expiresAt` | `caregiverAccountId`, `startTime` |

## Events consumed by dispatch-service

| Routing key | Required payload fields |
|---|---|
| `caregiver.suspended` | `caregiverId` |
| `caregiver.license-expiring` | `caregiverId`, `documentType`, `daysRemaining`, `expiresAt` |
| `caregiver.medical-license-expired` | `caregiverId` |
| `booking.cancelled` | `bookingId` |
| `care.no-show-detected` | `shiftId` |
| `caregiver.availability-changed` | `caregiverId` |

OQ-045 assigns `TV4` to add consumer-required fields where the owning service has the source data. Fields not available from the current local domain or API contract need the owning package to resolve; do not infer account identifiers, ward, service labels, or waitlist state from unrelated data.

## Replacement completion events (US-06-007)

| Routing key | Publisher | Payload | Consumer |
|---|---|---|---|
| `shift.replacement-started` | booking-service | `shiftId`, `bookingId`, `customerAccountId`, `reasonCode` | notification-service |
| `booking.replacement-unfilled` | booking-service | `shiftId`, `bookingId`, `customerAccountId`, `shiftPriceVnd` | payment-service, catalog-service, notification-service |
| `catalog.compensation-voucher-issued` | catalog-service | `shiftId`, `customerAccountId`, `code`, `amountVnd` | notification-service |

`dispatch.no-match` with `replacementRequested=true` does not trigger a full-booking refund. Payment refunds `shiftPriceVnd` from `booking.replacement-unfilled`; catalog issues a voucher worth 10% of that shift price, capped at 100,000 VND, valid for 30 days. Admin can change these values in `policy_versions.operational_params`.
