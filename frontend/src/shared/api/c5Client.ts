import { ApiError, CSRF_COOKIE, CSRF_HEADER, readCookie, type ProblemDetail } from './apiClient';

/**
 * Typed BFF HTTP helper and C5 contract types aligned with booking-service (API-SV08)
 * and payment-service (API-SV11) plus R-37 stub types for catalog/customer/caregiver.
 */
export function getC5ErrorMessage(error: unknown, fallback: string): string {
  if (error instanceof ApiError) return error.message;
  if (error instanceof Error && error.message) return error.message;
  return fallback;
}

export async function c5Request<T>(path: string, init: RequestInit = {}): Promise<T> {
  const method = (init.method ?? 'GET').toUpperCase();
  const headers = new Headers(init.headers);
  if (init.body && !headers.has('Content-Type')) {
    headers.set('Content-Type', 'application/json');
  }
  if (method !== 'GET' && method !== 'HEAD' && method !== 'OPTIONS') {
    const csrf = readCookie(CSRF_COOKIE);
    if (csrf) headers.set(CSRF_HEADER, decodeURIComponent(csrf));
  }
  const response = await globalThis.fetch(new URL(path, window.location.origin), {
    ...init,
    method,
    credentials: 'same-origin',
    headers,
  });
  if (!response.ok) {
    let problem: ProblemDetail | undefined;
    try {
      problem = (await response.json()) as ProblemDetail;
    } catch {
      problem = undefined;
    }
    throw new ApiError(response.status, problem);
  }
  if (response.status === 204) {
    return undefined as T;
  }
  const contentType = response.headers.get('Content-Type') ?? '';
  if (contentType.includes('application/json') || contentType.includes('application/problem+json')) {
    return (await response.json()) as T;
  }
  if (contentType.includes('spreadsheetml') || contentType.includes('octet-stream')) {
    return (await response.blob()) as unknown as T;
  }
  return (await response.text()) as unknown as T;
}

export type PageResponse<T> = {
  content: T[];
  page: {
    size: number;
    number: number;
    totalElements: number;
    totalPages: number;
  };
};

// --- R-37 stub DTOs for Customer / Catalog / Caregiver ---
export type CareRecipientOption = {
  id: string;
  fullName: string;
  ageGroup: 'ELDERLY' | 'PATIENT' | 'MOTHER_BABY';
  wardCode: string;
  wardName: string;
  locationType: 'HOME' | 'HOSPITAL';
  hospitalName?: string;
  hasEmergencyContact: boolean;
  consentSigned: boolean;
};

export type CareServiceOption = {
  id: string;
  name: string;
  category: 'CARE' | 'MEDICAL' | 'HOSPITAL_SITTING';
  /** Starting price per `priceUnit` (per hour when absent). */
  hourlyRateVnd: number;
  priceUnit?: CreateQuotePayload['priceUnit'];
  minDurationHours: number;
  requiresPrescription: boolean;
};

export type CaregiverOption = {
  id: string;
  fullName: string;
  level: string;
  rating: number;
  completedShifts: number;
  partnerOrgName: string;
};

// --- booking-service (API-SV08) ---
export type BookingTypeValue = 'ONE_TIME' | 'RECURRING' | 'LONG_TERM' | 'URGENT' | 'HOSPITAL_SITTING';

export type QuoteLineItem = {
  code: string;
  label: string;
  amountVnd: number;
  rateBps?: number | null;
};

export type PlannedShiftSlot = {
  startAt: string;
  endAt: string;
};

export type CreateQuotePayload = {
  careRecipientId: string;
  careServiceId: string;
  bookingType: BookingTypeValue;
  startAt: string;
  endAt: string;
  priceUnit?: 'HOUR' | 'SHIFT_12H' | 'SHIFT_24H' | 'DAY';
  caregiverLevel?: string;
  promotionCode?: string;
  selectedCaregiverId?: string | null;
  recurrenceDays?: string[];
  untilDate?: string;
  nightRestAvailable?: boolean;
};

export type QuoteResponse = {
  quoteId: string;
  careRecipientId: string;
  careServiceId: string;
  bookingType: BookingTypeValue;
  startAt: string;
  endAt: string;
  wardCode: string;
  unitPriceVnd: number;
  baseAmountVnd: number;
  surchargeAmountVnd: number;
  lines: QuoteLineItem[];
  discountAmountVnd: number;
  platformFeeVnd: number;
  totalVnd: number;
  policyVersion: number;
  cancelRules: Record<string, number>;
  requiresMedicalOrder: boolean;
  expiresAt: string;
  plannedShifts: PlannedShiftSlot[];
  shiftCount: number;
  safetyNotice?: string | null;
};

export type CreateBookingPayload = {
  quoteId: string;
  selectedCaregiverId?: string | null;
  notes?: string;
  acceptedCancellationPolicy: boolean;
  allowConcurrentDifferentService?: boolean;
  prescriptionFileKey?: string;
  prescriptionIssuedBy?: string;
  prescriptionValidUntil?: string;
  customerAccountId?: string;
  nightRestAvailable?: boolean;
  acceptBackupCaregiver?: boolean;
};

export type ShiftSummary = {
  id: string;
  bookingId: string;
  shiftCode: string;
  careRecipientId: string;
  careServiceId: string;
  startAt: string;
  endAt: string;
  status: string;
  caregiverId?: string | null;
  backupCaregiverId?: string | null;
  priceVnd: number;
  wardCode: string;
  holdExpiresAt?: string | null;
};

export type BookingSummary = {
  id: string;
  bookingCode: string;
  careRecipientId: string;
  careServiceId: string;
  bookingType: BookingTypeValue;
  status: string;
  totalVnd: number;
  wardCode: string;
  firstStartAt: string;
  lastEndAt: string;
  shiftCount: number;
  createdAt: string;
};

export type BookingTimelineItem = {
  id: string;
  shiftId?: string | null;
  fromStatus?: string | null;
  toStatus: string;
  reason?: string | null;
  occurredAt: string;
};

export type BookingResponse = {
  id: string;
  bookingCode: string;
  customerId: string;
  careRecipientId: string;
  careServiceId: string;
  bookingType: BookingTypeValue;
  status: string;
  policyVersion: number;
  totalVnd: number;
  wardCode: string;
  channel: 'WEB' | 'PHONE';
  selectedCaregiverId?: string | null;
  requiresMedicalOrder: boolean;
  paymentExpiresAt?: string | null;
  createdAt: string;
  shifts: ShiftSummary[];
  nightRestAvailable: boolean;
  rrule?: string | null;
  untilDate?: string | null;
  safetyNotice?: string | null;
};

export type BookingDetail = {
  id: string;
  bookingCode: string;
  customerId: string;
  careRecipientId: string;
  careServiceId: string;
  bookingType: BookingTypeValue;
  status: string;
  policyVersion: number;
  quoteBreakdown: QuoteLineItem[];
  totalVnd: number;
  promotionCode?: string | null;
  wardCode: string;
  locationSnapshot: string;
  notes?: string | null;
  channel: 'WEB' | 'PHONE';
  selectedCaregiverId?: string | null;
  requiresMedicalOrder: boolean;
  paymentExpiresAt?: string | null;
  createdAt: string;
  shifts: ShiftSummary[];
  timeline: BookingTimelineItem[];
};

export type CancellationResult = {
  bookingId: string;
  shiftId?: string | null;
  status: string;
  refundAmountVnd: number;
  cancellationFeeVnd: number;
  caregiverCompensationVnd: number;
  platformFeeVnd: number;
  refundPercent: number;
  reason: string;
  previewOnly: boolean;
  cancelledAt?: string | null;
};

export type WaitlistEntryResponse = {
  id: string;
  status: string;
  suggestedWindows: PlannedShiftSlot[];
  relaxCriteriaSuggestions: string[];
};

export type PrescriptionItem = {
  id: string;
  bookingId: string;
  fileKey: string;
  contentType?: string;
  issuedBy?: string;
  facilityName?: string;
  issuedDate?: string;
  validUntil?: string;
  summary?: string;
  createdAt: string;
};

// --- payment-service (API-SV11) ---
export type PaymentRedirect = {
  paymentId: string;
  gateway: 'VNPAY' | 'MOMO';
  gatewayTxnRef: string;
  amountVnd: number;
  purpose: 'BOOKING' | 'ADDITIONAL' | 'TIP';
  paymentUrl: string;
};

export type PaymentHistoryItem = {
  id: string;
  bookingId: string;
  gateway: 'VNPAY' | 'MOMO';
  gatewayTxnRef: string;
  amountVnd: number;
  refundedVnd: number;
  status: string;
  paymentPurpose: string;
  paidAt?: string | null;
  createdAt: string;
  invoiceId?: string | null;
};

export type InvoiceDetail = {
  id: string;
  paymentId: string;
  invoiceNumber: string;
  fileKey: string;
  eInvoiceRef?: string | null;
  companyName?: string | null;
  taxCode?: string | null;
  companyAddress?: string | null;
  email?: string | null;
  totalVnd: number;
  issuedAt: string;
};

export type WalletSummary = {
  id: string;
  ownerType: string;
  ownerId: string;
  pendingVnd: number;
  availableVnd: number;
  payoutLockedUntil?: string | null;
};

export type EarningLineItem = {
  id: string;
  bookingId: string;
  shiftId: string;
  shiftCode: string;
  partnerOrgId?: string | null;
  partnerOrgName?: string | null;
  grossVnd: number;
  commissionVnd: number;
  partnerShareVnd: number;
  taxVnd: number;
  netVnd: number;
  status: string;
  availableAt: string;
  completedAt: string;
};

export type BankAccountItem = {
  id: string;
  ownerType: string;
  bankCode: string;
  maskedAccountNumber: string;
  holderName: string;
  verified: boolean;
  updatedAt: string;
};

export type PayoutItem = {
  id: string;
  walletId: string;
  amountVnd: number;
  status: string;
  batchId?: string | null;
  requestedAt: string;
  rejectionReason?: string | null;
};

export type PayoutBatchItem = {
  id: string;
  batchCode: string;
  totalAmountVnd: number;
  payoutCount: number;
  createdBy: string;
  approvedBy?: string | null;
  secondApprovedBy?: string | null;
  status: string;
  transferFileKey?: string | null;
  externalBatchRef?: string | null;
  paidAt?: string | null;
  createdAt: string;
};

export type RefundItem = {
  id: string;
  paymentId: string;
  bookingId: string;
  amountVnd: number;
  reason: string;
  refundType: string;
  status: string;
  gatewayRefundRef?: string | null;
  createdBy?: string | null;
  approvedBy?: string | null;
  secondApprovedBy?: string | null;
  processedAt?: string | null;
  createdAt: string;
};

export type ReconciliationExceptionItem = {
  id: string;
  runDate: string;
  source: string;
  exceptionType: string;
  externalRef: string;
  diffVnd: number;
  status: string;
  resolutionNote?: string | null;
  resolvedAt?: string | null;
  createdAt: string;
};

export type RevenueReportData = {
  fromDate: string;
  toDate: string;
  period: string;
  grossCapturedVnd: number;
  totalRefundedVnd: number;
  caregiverEarningsVnd: number;
  partnerHospitalShareVnd: number;
  platformCommissionVnd: number;
  taxWithheldVnd: number;
  tipsVnd: number;
};

export type PartnerSettlementItem = {
  id: string;
  partnerOrgId: string;
  period: string;
  totalShifts: number;
  shareVnd: number;
  status: string;
  confirmedBy?: string | null;
  confirmedAt?: string | null;
};

export type PartnerSettlementLineItem = {
  id: string;
  shiftId: string;
  shiftCode: string;
  caregiverId: string;
  grossVnd: number;
  partnerShareVnd: number;
  status: string;
  completedAt: string;
};

export type CalendarFeedTokenItem = {
  id: string;
  feedPath: string;
  createdAt: string;
  revokedAt?: string | null;
};
