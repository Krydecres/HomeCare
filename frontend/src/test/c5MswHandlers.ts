import { http, HttpResponse } from 'msw';
import type {
  BookingDetail,
  BookingSummary,
  CalendarFeedTokenItem,
  CaregiverOption,
  CareRecipientOption,
  CareServiceOption,
  EarningLineItem,
  InvoiceDetail,
  PartnerSettlementItem,
  PartnerSettlementLineItem,
  PaymentHistoryItem,
  PayoutBatchItem,
  PayoutItem,
  QuoteResponse,
  ReconciliationExceptionItem,
  RefundItem,
  RevenueReportData,
  WalletSummary,
} from '@/shared/api/c5Client';

/**
 * Stateful R-37 MSW handlers covering both unmerged sibling packages (customer/catalog/caregiver)
 * and every C5 booking-service / payment-service endpoint for tests & local dev.
 */
export const c5SeedData = {
  recipients: [
    {
      id: 'rec-lan-01',
      fullName: 'Bà Nguyễn Thị Lan',
      ageGroup: 'ELDERLY',
      wardCode: '21550',
      wardName: 'Phường Quy Nhơn Nam',
      locationType: 'HOME',
      hasEmergencyContact: true,
      consentSigned: true,
    },
    {
      id: 'rec-hung-02',
      fullName: 'Ông Trần Văn Hùng',
      ageGroup: 'PATIENT',
      wardCode: '21550',
      wardName: 'Phường Quy Nhơn Nam',
      locationType: 'HOSPITAL',
      hospitalName: 'BV Đa khoa Tỉnh Gia Lai',
      hasEmergencyContact: true,
      consentSigned: true,
    },
    {
      id: 'rec-missing-03',
      fullName: 'Bà Lê Thị Mai (chưa đủ hồ sơ)',
      ageGroup: 'ELDERLY',
      wardCode: '21550',
      wardName: 'Phường Quy Nhơn Nam',
      locationType: 'HOME',
      hasEmergencyContact: false,
      consentSigned: false,
    },
  ] satisfies CareRecipientOption[],

  services: [
    {
      id: 'svc-elderly-01',
      name: 'Chăm sóc sinh hoạt người cao tuổi',
      category: 'CARE',
      hourlyRateVnd: 120_000,
      minDurationHours: 2,
      requiresPrescription: false,
    },
    {
      id: 'svc-wound-02',
      name: 'Điều dưỡng thay băng & chăm sóc vết mổ',
      category: 'MEDICAL',
      hourlyRateVnd: 180_000,
      minDurationHours: 2,
      requiresPrescription: true,
    },
    {
      id: 'svc-hospital-03',
      name: 'Trông bệnh tại bệnh viện (ca 12h/24h)',
      category: 'HOSPITAL_SITTING',
      hourlyRateVnd: 100_000,
      minDurationHours: 4,
      requiresPrescription: false,
    },
  ] satisfies CareServiceOption[],

  caregivers: [
    {
      id: 'cg-an-01',
      fullName: 'ĐD. Nguyễn Văn An',
      level: 'C3',
      rating: 4.9,
      completedShifts: 142,
      partnerOrgName: 'BV Đa khoa Gia Lai',
    },
    {
      id: 'cg-binh-02',
      fullName: 'Trần Thị Bình',
      level: 'C2',
      rating: 4.8,
      completedShifts: 86,
      partnerOrgName: 'BV Bình Định',
    },
  ] satisfies CaregiverOption[],

  bookings: [
    {
      id: 'bk-1001',
      bookingCode: 'BK-000101',
      careRecipientId: 'rec-lan-01',
      careServiceId: 'svc-elderly-01',
      bookingType: 'ONE_TIME',
      status: 'CONFIRMED',
      totalVnd: 490_000,
      wardCode: '21550',
      firstStartAt: '2026-12-20T01:00:00Z',
      lastEndAt: '2026-12-20T05:00:00Z',
      shiftCount: 1,
      createdAt: '2026-12-11T08:00:00Z',
    },
    {
      id: 'bk-1002',
      bookingCode: 'BK-000102',
      careRecipientId: 'rec-lan-01',
      careServiceId: 'svc-elderly-01',
      bookingType: 'ONE_TIME',
      status: 'PENDING_PAYMENT',
      totalVnd: 370_000,
      wardCode: '21550',
      firstStartAt: '2026-12-21T02:00:00Z',
      lastEndAt: '2026-12-21T05:00:00Z',
      shiftCount: 1,
      createdAt: '2026-12-11T09:00:00Z',
    },
    {
      id: 'bk-1003',
      bookingCode: 'BK-000103',
      careRecipientId: 'rec-lan-01',
      careServiceId: 'svc-elderly-01',
      bookingType: 'ONE_TIME',
      status: 'COMPLETED',
      totalVnd: 490_000,
      wardCode: '21550',
      firstStartAt: '2026-12-09T01:00:00Z',
      lastEndAt: '2026-12-09T05:00:00Z',
      shiftCount: 1,
      createdAt: '2026-12-08T09:00:00Z',
    },
  ] satisfies BookingSummary[],

  bookingDetails: new Map<string, BookingDetail>([
    [
      'bk-1001',
      {
        id: 'bk-1001',
        bookingCode: 'BK-000101',
        customerId: 'cust-1',
        careRecipientId: 'rec-lan-01',
        careServiceId: 'svc-elderly-01',
        bookingType: 'ONE_TIME',
        status: 'CONFIRMED',
        policyVersion: 2,
        quoteBreakdown: [
          { code: 'BASE', label: 'Giá dịch vụ cơ bản (4 giờ)', amountVnd: 480_000 },
          { code: 'PLATFORM_FEE', label: 'Phí tiện ích nền tảng', amountVnd: 10_000 },
        ],
        totalVnd: 490_000,
        wardCode: '21550',
        locationSnapshot: 'Nhà riêng - Phường Quy Nhơn Nam',
        notes: 'Bà hơi lãng tai, nói chậm và rõ.',
        channel: 'WEB',
        selectedCaregiverId: 'cg-an-01',
        requiresMedicalOrder: false,
        createdAt: '2026-12-11T08:00:00Z',
        shifts: [
          {
            id: 'sh-1001',
            bookingId: 'bk-1001',
            shiftCode: 'SH-000201',
            careRecipientId: 'rec-lan-01',
            careServiceId: 'svc-elderly-01',
            startAt: '2026-12-20T01:00:00Z',
            endAt: '2026-12-20T05:00:00Z',
            status: 'ASSIGNED',
            caregiverId: 'cg-an-01',
            priceVnd: 490_000,
            wardCode: '21550',
          },
        ],
        timeline: [
          { id: 'tl-1', toStatus: 'PENDING_PAYMENT', reason: 'Booking created', occurredAt: '2026-12-11T08:00:00Z' },
          { id: 'tl-2', toStatus: 'SEARCHING', reason: 'Payment succeeded', occurredAt: '2026-12-11T08:02:00Z' },
          { id: 'tl-3', toStatus: 'CONFIRMED', reason: 'Caregiver assigned', occurredAt: '2026-12-11T08:05:00Z' },
        ],
      },
    ],
  ]),

  payments: [
    {
      id: 'pay-01',
      bookingId: 'bk-1001',
      gateway: 'VNPAY',
      gatewayTxnRef: 'HC99001122',
      amountVnd: 490_000,
      refundedVnd: 0,
      status: 'SUCCEEDED',
      paymentPurpose: 'BOOKING',
      paidAt: '2026-12-11T08:02:00Z',
      createdAt: '2026-12-11T08:00:30Z',
      invoiceId: 'inv-01',
    },
  ] satisfies PaymentHistoryItem[],

  invoices: new Map<string, InvoiceDetail>([
    [
      'inv-01',
      {
        id: 'inv-01',
        paymentId: 'pay-01',
        invoiceNumber: 'INV-202612-000001',
        fileKey: 'invoices/INV-202612-000001.pdf',
        eInvoiceRef: 'EINV-INV-202612-000001',
        companyName: 'Khách hàng cá nhân',
        totalVnd: 490_000,
        issuedAt: '2026-12-11T08:02:01Z',
      },
    ],
  ]),

  wallet: {
    id: 'wal-cg-01',
    ownerType: 'CAREGIVER',
    ownerId: 'cg-an-01',
    pendingVnd: 394_000,
    availableVnd: 1_250_000,
    payoutLockedUntil: null,
  } satisfies WalletSummary,

  earnings: [
    {
      id: 'earn-01',
      bookingId: 'bk-1001',
      shiftId: 'sh-1001',
      shiftCode: 'SH-000201',
      partnerOrgId: 'partner-01',
      partnerOrgName: 'BV Đa khoa Gia Lai',
      grossVnd: 500_000,
      commissionVnd: 100_000,
      partnerShareVnd: 25_000,
      taxVnd: 6_000,
      netVnd: 394_000,
      status: 'PENDING',
      availableAt: '2026-12-12T08:00:00Z',
      completedAt: '2026-12-11T08:00:00Z',
    },
  ] satisfies EarningLineItem[],

  payouts: [
    {
      id: 'po-01',
      walletId: 'wal-cg-01',
      amountVnd: 1_500_000,
      status: 'REQUESTED',
      batchId: null,
      requestedAt: '2026-12-11T07:00:00Z',
    },
    {
      id: 'po-02',
      walletId: 'wal-partner-01',
      amountVnd: 2_500_000,
      status: 'REQUESTED',
      batchId: null,
      requestedAt: '2026-12-11T07:30:00Z',
    },
  ] satisfies PayoutItem[],

  payoutBatches: [] as PayoutBatchItem[],

  refunds: [
    {
      id: 'rf-01',
      paymentId: 'pay-01',
      bookingId: 'bk-1001',
      amountVnd: 2_400_000,
      reason: 'Hoàn tiền ca nhập viện đột xuất',
      refundType: 'MANUAL',
      status: 'PENDING',
      createdBy: 'acc-creator-1',
      createdAt: '2026-12-11T09:00:00Z',
    },
  ] satisfies RefundItem[],

  exceptions: [
    {
      id: 'exc-01',
      runDate: '2026-12-11',
      source: 'VNPAY',
      exceptionType: 'AMOUNT_MISMATCH',
      externalRef: 'HC880011',
      diffVnd: 10_000,
      status: 'OPEN',
      createdAt: '2026-12-11T06:00:00Z',
    },
    {
      id: 'exc-02',
      runDate: '2026-12-11',
      source: 'PARTNER_REPORT',
      exceptionType: 'PARTNER_SETTLEMENT_DISCREPANCY',
      externalRef: '2026-11:sh-1001',
      diffVnd: 25_000,
      status: 'OPEN',
      createdAt: '2026-12-11T06:30:00Z',
    },
  ] satisfies ReconciliationExceptionItem[],

  revenueReport: {
    fromDate: '2026-12-01',
    toDate: '2026-12-31',
    period: '2026-12',
    grossCapturedVnd: 15_400_000,
    totalRefundedVnd: 350_000,
    caregiverEarningsVnd: 11_850_000,
    partnerHospitalShareVnd: 770_000,
    platformCommissionVnd: 2_310_000,
    taxWithheldVnd: 180_000,
    tipsVnd: 200_000,
  } satisfies RevenueReportData,

  settlements: [
    {
      id: 'ps-01',
      partnerOrgId: 'partner-01',
      period: '2026-11',
      totalShifts: 18,
      shareVnd: 450_000,
      status: 'OPEN',
    },
  ] satisfies PartnerSettlementItem[],

  settlementLines: [
    {
      id: 'psl-01',
      shiftId: 'sh-1001',
      shiftCode: 'SH-000201',
      caregiverId: 'cg-an-01',
      grossVnd: 500_000,
      partnerShareVnd: 25_000,
      status: 'AVAILABLE',
      completedAt: '2026-11-28T10:00:00Z',
    },
  ] satisfies PartnerSettlementLineItem[],
};

const page = <T>(items: T[]) => ({
  content: items,
  page: { size: 20, number: 0, totalElements: items.length, totalPages: 1 },
});

export function createC5MswHandlers() {
  let latestQuote: QuoteResponse | null = null;
  let bankAccount = {
    id: 'ba-01',
    ownerType: 'CAREGIVER',
    bankCode: 'VCB',
    maskedAccountNumber: '****6789',
    holderName: 'NGUYEN VAN AN',
    verified: true,
    updatedAt: '2026-12-01T00:00:00Z',
  };
  let calendarToken: CalendarFeedTokenItem | null = null;

  return [
    // R-37 sibling service mocks
    // Same shape as API-SV05-003 / API-SV07-001 (the pages map them to their own options)
    http.get('/api/v1/care-recipients', () =>
      HttpResponse.json(
        c5SeedData.recipients.map((r) => ({
          id: r.id,
          fullName: r.fullName,
          primaryWardCode: r.wardCode,
          readyForBooking: r.hasEmergencyContact && r.consentSigned,
        })),
      ),
    ),
    http.get('/api/v1/services', () =>
      HttpResponse.json(
        c5SeedData.services.map((s) => ({
          id: s.id,
          name: s.name,
          requiresMedical: s.category === 'MEDICAL',
          requiresPrescription: s.requiresPrescription,
          minDurationHours: s.minDurationHours,
          startingPriceVnd: s.hourlyRateVnd,
          startingPriceUnit: 'HOUR',
        })),
      ),
    ),
    http.get('/api/v1/caregivers/suggested', () => HttpResponse.json(c5SeedData.caregivers)),
    http.get('/api/v1/customers/lookup', ({ request }) => {
      const phone = new URL(request.url).searchParams.get('phone') ?? '';
      return HttpResponse.json({
        accountId: 'cust-phone-01',
        fullName: phone.endsWith('000') ? 'Khách mới qua hotline' : 'Nguyễn Thị Hạnh',
        phone,
        recipients: [c5SeedData.recipients[0]],
      });
    }),

    // booking-service (API-SV08)
    http.post('/api/v1/quotes', async ({ request }) => {
      const body = (await request.json()) as {
        careRecipientId: string;
        careServiceId: string;
        bookingType: QuoteResponse['bookingType'];
        startAt: string;
        endAt: string;
      };
      const svc = c5SeedData.services.find((s) => s.id === body.careServiceId) ?? c5SeedData.services[0]!;
      const base = svc.hourlyRateVnd * 4;
      const surcharge = body.bookingType === 'URGENT' ? Math.round(base * 0.2) : 0;
      const fee = 10_000;
      const shiftCount = body.bookingType === 'RECURRING' ? 3 : body.bookingType === 'LONG_TERM' ? 2 : 1;
      const total = (base + surcharge + fee) * shiftCount;
      latestQuote = {
        quoteId: 'qt-9001',
        careRecipientId: body.careRecipientId,
        careServiceId: body.careServiceId,
        bookingType: body.bookingType,
        startAt: body.startAt,
        endAt: body.endAt,
        wardCode: '21550',
        unitPriceVnd: svc.hourlyRateVnd,
        baseAmountVnd: base * shiftCount,
        surchargeAmountVnd: surcharge * shiftCount,
        lines: [
          { code: 'BASE', label: `Giá cơ bản (${shiftCount} ca)`, amountVnd: base * shiftCount },
          ...(surcharge > 0 ? [{ code: 'URGENT', label: 'Phụ phí đặt gấp (< 4 giờ)', amountVnd: surcharge }] : []),
          { code: 'PLATFORM_FEE', label: 'Phí tiện ích nền tảng', amountVnd: fee * shiftCount },
        ],
        discountAmountVnd: 0,
        platformFeeVnd: fee * shiftCount,
        totalVnd: total,
        policyVersion: 2,
        cancelRules: { gt24hRefundPct: 100, h4to24RefundPct: 70, lt4hRefundPct: 50 },
        requiresMedicalOrder: svc.requiresPrescription,
        expiresAt: new Date(Date.now() + 15 * 60_000).toISOString(),
        plannedShifts: [{ startAt: body.startAt, endAt: body.endAt }],
        shiftCount,
        safetyNotice:
          body.bookingType === 'URGENT'
            ? 'Nếu người bệnh đang nguy kịch, gọi 115.'
            : body.bookingType === 'HOSPITAL_SITTING'
              ? 'Người trông bệnh không thay thế điều dưỡng/bác sĩ của bệnh viện.'
              : null,
      };
      return HttpResponse.json(latestQuote, { status: 201 });
    }),

    http.post('/api/v1/bookings', async ({ request }) => {
      const body = (await request.json()) as {
        quoteId: string;
        acceptedCancellationPolicy: boolean;
        customerAccountId?: string;
      };
      if (!body.acceptedCancellationPolicy) {
        return HttpResponse.json(
          { errorCode: 'CANCELLATION_POLICY_NOT_ACCEPTED', detail: 'Bạn cần đồng ý chính sách hủy.' },
          { status: 422 },
        );
      }
      const total = latestQuote?.totalVnd ?? 490_000;
      return HttpResponse.json(
        {
          id: 'bk-new-01',
          bookingCode: 'BK-000199',
          customerId: body.customerAccountId ?? 'cust-1',
          careRecipientId: latestQuote?.careRecipientId ?? 'rec-lan-01',
          careServiceId: latestQuote?.careServiceId ?? 'svc-elderly-01',
          bookingType: latestQuote?.bookingType ?? 'ONE_TIME',
          status: 'PENDING_PAYMENT',
          policyVersion: 2,
          totalVnd: total,
          wardCode: '21550',
          channel: body.customerAccountId ? 'PHONE' : 'WEB',
          requiresMedicalOrder: latestQuote?.requiresMedicalOrder ?? false,
          paymentExpiresAt: new Date(Date.now() + 15 * 60_000).toISOString(),
          createdAt: new Date().toISOString(),
          shifts: [
            {
              id: 'sh-new-01',
              bookingId: 'bk-new-01',
              shiftCode: 'SH-000901',
              careRecipientId: 'rec-lan-01',
              careServiceId: 'svc-elderly-01',
              startAt: '2026-12-20T01:00:00Z',
              endAt: '2026-12-20T05:00:00Z',
              status: 'SCHEDULED',
              priceVnd: total,
              wardCode: '21550',
            },
          ],
          nightRestAvailable: false,
        },
        { status: 201 },
      );
    }),

    http.get('/api/v1/bookings', ({ request }) => {
      const tab = new URL(request.url).searchParams.get('tab') ?? 'ALL';
      const filtered = c5SeedData.bookings.filter((b) => {
        if (tab === 'UPCOMING') return ['PENDING_PAYMENT', 'SEARCHING', 'CONFIRMED', 'IN_PROGRESS'].includes(b.status);
        if (tab === 'PAST') return ['COMPLETED', 'NO_MATCH'].includes(b.status);
        if (tab === 'CANCELLED') return b.status === 'CANCELLED';
        return true;
      });
      return HttpResponse.json(page(filtered));
    }),

    http.get('/api/v1/bookings/:id', ({ params }) => {
      const id = String(params.id);
      const found = c5SeedData.bookingDetails.get(id) ?? c5SeedData.bookingDetails.get('bk-1001')!;
      return HttpResponse.json({ ...found, id });
    }),

    http.post('/api/v1/bookings/:id/cancellation', async ({ params, request }) => {
      const body = (await request.json()) as { previewOnly?: boolean; reason: string };
      return HttpResponse.json({
        bookingId: String(params.id),
        shiftId: null,
        status: body.previewOnly ? 'CONFIRMED' : 'CANCELLED',
        refundAmountVnd: 343_000,
        cancellationFeeVnd: 147_000,
        caregiverCompensationVnd: 98_000,
        platformFeeVnd: 49_000,
        refundPercent: 70,
        reason: 'Hủy trước 4–24h (policyVersion 2): hoàn 70%, phí 30%',
        previewOnly: Boolean(body.previewOnly),
        cancelledAt: body.previewOnly ? null : new Date().toISOString(),
      });
    }),

    http.post('/api/v1/bookings/:id/reschedule', async ({ params }) =>
      HttpResponse.json({
        id: String(params.id),
        bookingCode: 'BK-000101',
        customerId: 'cust-1',
        careRecipientId: 'rec-lan-01',
        careServiceId: 'svc-elderly-01',
        bookingType: 'ONE_TIME',
        status: 'CONFIRMED',
        policyVersion: 2,
        totalVnd: 490_000,
        wardCode: '21550',
        channel: 'WEB',
        requiresMedicalOrder: false,
        createdAt: new Date().toISOString(),
        shifts: [],
        nightRestAvailable: false,
      }),
    ),

    http.post('/api/v1/bookings/:id/rebook', async () =>
      HttpResponse.json(
        latestQuote ?? {
          quoteId: 'qt-rebook-01',
          careRecipientId: 'rec-lan-01',
          careServiceId: 'svc-elderly-01',
          bookingType: 'ONE_TIME',
          startAt: '2026-12-23T01:00:00Z',
          endAt: '2026-12-23T05:00:00Z',
          wardCode: '21550',
          unitPriceVnd: 120_000,
          baseAmountVnd: 480_000,
          surchargeAmountVnd: 0,
          lines: [{ code: 'BASE', label: 'Giá cơ bản', amountVnd: 480_000 }],
          discountAmountVnd: 0,
          platformFeeVnd: 10_000,
          totalVnd: 490_000,
          policyVersion: 2,
          cancelRules: { gt24hRefundPct: 100 },
          requiresMedicalOrder: false,
          expiresAt: new Date(Date.now() + 15 * 60_000).toISOString(),
          plannedShifts: [{ startAt: '2026-12-23T01:00:00Z', endAt: '2026-12-23T05:00:00Z' }],
          shiftCount: 1,
        },
        { status: 201 },
      ),
    ),

    http.get('/api/v1/bookings/:id/prescriptions', () => HttpResponse.json([])),
    http.post('/api/v1/bookings/:id/prescriptions', async ({ params }) =>
      HttpResponse.json(
        { id: 'rx-01', bookingId: String(params.id), fileKey: 'rx/demo.pdf', createdAt: new Date().toISOString() },
        { status: 201 },
      ),
    ),

    http.post('/api/v1/waitlist-entries', () =>
      HttpResponse.json(
        {
          id: 'wl-01',
          status: 'WAITING',
          suggestedWindows: [
            { startAt: '2026-12-20T03:00:00Z', endAt: '2026-12-20T07:00:00Z' },
            { startAt: '2026-12-20T05:00:00Z', endAt: '2026-12-20T09:00:00Z' },
            { startAt: '2026-12-21T01:00:00Z', endAt: '2026-12-21T05:00:00Z' },
          ],
          relaxCriteriaSuggestions: [
            'Nới yêu cầu giới tính nhân viên chăm sóc',
            'Chấp nhận nhân viên mới đã qua xác minh hồ sơ',
          ],
        },
        { status: 201 },
      ),
    ),

    // payment-service (API-SV11)
    http.post('/api/v1/payments', async ({ request }) => {
      const body = (await request.json()) as { gateway: 'VNPAY' | 'MOMO' };
      return HttpResponse.json(
        {
          paymentId: 'pay-new-01',
          gateway: body.gateway,
          gatewayTxnRef: 'HC_DEMO_REF_01',
          amountVnd: 490_000,
          purpose: 'BOOKING',
          paymentUrl: `https://sandbox.vnpayment.vn/mock?gateway=${body.gateway}`,
        },
        { status: 201 },
      );
    }),

    http.get('/api/v1/payments/vnpay/ipn', () => HttpResponse.json({ RspCode: '00', Message: 'Confirm Success' })),
    http.post('/api/v1/payments/momo/ipn', () => HttpResponse.json({ resultCode: 0, message: 'Confirm Success' })),
    http.get('/api/v1/payments/me', () => HttpResponse.json(page(c5SeedData.payments))),
    http.get('/api/v1/invoices/:id', ({ params }) =>
      HttpResponse.json(c5SeedData.invoices.get(String(params.id)) ?? c5SeedData.invoices.get('inv-01')),
    ),
    http.post('/api/v1/tips', async ({ request }) => {
      const body = (await request.json()) as { amountVnd: number; gateway: 'VNPAY' | 'MOMO' };
      return HttpResponse.json(
        {
          paymentId: 'pay-tip-01',
          gateway: body.gateway,
          gatewayTxnRef: 'HCTIP01',
          amountVnd: body.amountVnd,
          purpose: 'TIP',
          paymentUrl: 'https://sandbox.vnpayment.vn/tip',
        },
        { status: 201 },
      );
    }),

    http.get('/api/v1/wallets/me', () => HttpResponse.json(c5SeedData.wallet)),
    http.get('/api/v1/wallets/me/earnings', () => HttpResponse.json(page(c5SeedData.earnings))),
    http.get('/api/v1/bank-accounts/me', () => HttpResponse.json(bankAccount)),
    http.put('/api/v1/bank-accounts/me', async ({ request }) => {
      const body = (await request.json()) as { bankCode: string; accountNumber: string; holderName: string };
      bankAccount = {
        ...bankAccount,
        bankCode: body.bankCode,
        maskedAccountNumber: `****${body.accountNumber.slice(-4)}`,
        holderName: body.holderName.toUpperCase(),
        updatedAt: new Date().toISOString(),
      };
      return HttpResponse.json(bankAccount);
    }),
    http.post('/api/v1/payouts', async ({ request }) => {
      const body = (await request.json()) as { amountVnd: number };
      return HttpResponse.json(
        {
          id: 'po-new-01',
          walletId: c5SeedData.wallet.id,
          amountVnd: body.amountVnd,
          status: 'REQUESTED',
          requestedAt: new Date().toISOString(),
        },
        { status: 201 },
      );
    }),

    http.post('/api/v1/calendar-feeds/tokens', () => {
      calendarToken = {
        id: 'cf-01',
        feedPath: '/api/v1/calendar-feeds/mock-secret-ics-token.ics',
        createdAt: new Date().toISOString(),
        revokedAt: null,
      };
      return HttpResponse.json(calendarToken, { status: 201 });
    }),
    http.delete('/api/v1/calendar-feeds/tokens', () => {
      calendarToken = null;
      return new HttpResponse(null, { status: 204 });
    }),

    // Accountant endpoints
    http.get('/api/v1/admin/payouts', () => HttpResponse.json(page(c5SeedData.payouts))),
    http.post('/api/v1/admin/payout-batches', async ({ request }) => {
      const body = (await request.json()) as { payoutIds: string[] };
      const batch: PayoutBatchItem = {
        id: 'pb-01',
        batchCode: 'PB-000001',
        totalAmountVnd: 4_000_000,
        payoutCount: body.payoutIds.length,
        createdBy: 'acc-1',
        status: 'CREATED',
        transferFileKey: 'payouts/PB-000001.csv',
        createdAt: new Date().toISOString(),
      };
      c5SeedData.payoutBatches = [batch];
      return HttpResponse.json(batch, { status: 201 });
    }),
    http.post('/api/v1/admin/payout-batches/:id/approval', ({ params }) =>
      HttpResponse.json({
        id: String(params.id),
        batchCode: 'PB-000001',
        totalAmountVnd: 4_000_000,
        payoutCount: 2,
        createdBy: 'acc-1',
        approvedBy: 'acc-2',
        status: 'PENDING_SECOND_APPROVAL',
        createdAt: new Date().toISOString(),
      }),
    ),
    http.post('/api/v1/admin/payout-batches/:id/paid', ({ params }) =>
      HttpResponse.json({
        id: String(params.id),
        batchCode: 'PB-000001',
        totalAmountVnd: 4_000_000,
        payoutCount: 2,
        createdBy: 'acc-1',
        approvedBy: 'acc-2',
        secondApprovedBy: 'acc-3',
        status: 'PAID',
        paidAt: new Date().toISOString(),
        createdAt: new Date().toISOString(),
      }),
    ),

    http.post('/api/v1/admin/refunds', async ({ request }) => {
      const body = (await request.json()) as { paymentId: string; amountVnd: number; reason: string };
      return HttpResponse.json(
        {
          id: 'rf-new-01',
          paymentId: body.paymentId,
          bookingId: 'bk-1001',
          amountVnd: body.amountVnd,
          reason: body.reason,
          refundType: 'MANUAL',
          status: 'PENDING',
          createdBy: 'acc-1',
          createdAt: new Date().toISOString(),
        },
        { status: 201 },
      );
    }),
    http.post('/api/v1/admin/refunds/:id/approval', ({ params }) =>
      HttpResponse.json({
        id: String(params.id),
        paymentId: 'pay-01',
        bookingId: 'bk-1001',
        amountVnd: 2_400_000,
        reason: 'Hoàn tiền ca nhập viện đột xuất',
        refundType: 'MANUAL',
        status: 'PENDING_SECOND_APPROVAL',
        createdBy: 'acc-creator-1',
        approvedBy: 'acc-2',
        createdAt: new Date().toISOString(),
      }),
    ),

    http.post('/api/v1/admin/reconciliation-runs', async ({ request }) => {
      const body = (await request.json()) as { runDate: string; source: string };
      return HttpResponse.json(
        { runDate: body.runDate, source: body.source, matchedCount: 12, exceptionCount: 1 },
        { status: 201 },
      );
    }),
    http.get('/api/v1/admin/reconciliation-exceptions', () => HttpResponse.json(page(c5SeedData.exceptions))),
    http.post('/api/v1/admin/reconciliation-exceptions/:id/resolution', async ({ params, request }) => {
      const body = (await request.json()) as { resolutionNote: string };
      return HttpResponse.json({
        ...c5SeedData.exceptions[0],
        id: String(params.id),
        status: 'RESOLVED',
        resolutionNote: body.resolutionNote,
        resolvedAt: new Date().toISOString(),
      });
    }),

    http.get('/api/v1/admin/reports/revenue', () => HttpResponse.json(c5SeedData.revenueReport)),
    http.get(
      '/api/v1/admin/reports/revenue/export',
      () =>
        new HttpResponse(new Uint8Array([80, 75, 3, 4]), {
          headers: { 'Content-Type': 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' },
        }),
    ),

    // Partner hospital endpoints
    http.get('/api/v1/partner/settlements', () => HttpResponse.json(page(c5SeedData.settlements))),
    http.get('/api/v1/partner/settlements/:period/lines', () => HttpResponse.json(page(c5SeedData.settlementLines))),
    http.post('/api/v1/partner/settlements/:period/confirmation', ({ params }) =>
      HttpResponse.json({
        ...c5SeedData.settlements[0],
        period: String(params.period),
        status: 'CONFIRMED',
        confirmedAt: new Date().toISOString(),
      }),
    ),
    http.post('/api/v1/partner/settlements/:period/discrepancies', ({ params }) =>
      HttpResponse.json(
        {
          ...c5SeedData.exceptions[1],
          externalRef: `${params.period}:sh-1001`,
        },
        { status: 201 },
      ),
    ),
  ];
}
