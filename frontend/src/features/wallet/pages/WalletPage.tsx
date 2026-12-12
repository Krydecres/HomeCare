import { useState, type FormEvent } from 'react';
import { getC5ErrorMessage, type CalendarFeedTokenItem, type EarningLineItem } from '@/shared/api/c5Client';
import { earningStatusMeta, payoutStatusMeta } from '@/shared/lib/statusMeta';
import { AppFormatters } from '@/shared/theme/AppFormatters';
import { HcDangerButton } from '@/shared/ui/buttons/HcDangerButton';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcSecondaryButton } from '@/shared/ui/buttons/HcSecondaryButton';
import { HcStatusBadge } from '@/shared/ui/display/HcStatusBadge';
import { HcDropdown } from '@/shared/ui/inputs/HcDropdown';
import { HcOtpField } from '@/shared/ui/inputs/HcOtpField';
import { HcTextField } from '@/shared/ui/inputs/HcTextField';
import { HcPageHeader } from '@/shared/ui/navigation/HcPageHeader';
import { HcErrorState } from '@/shared/ui/states/HcErrorState';
import { HcLoading } from '@/shared/ui/states/HcLoading';
import { HcDataTable, type HcDataTableColumn } from '@/shared/ui/web/HcDataTable';
import { HcKpiCard } from '@/shared/ui/web/HcKpiCard';
import {
  useBankAccount,
  useCreateCalendarFeedToken,
  useRequestPayout,
  useRevokeCalendarFeedToken,
  useUpdateBankAccount,
  useWalletEarnings,
  useWalletSummary,
} from '../api/useWalletApi';

const BANKS = [
  { value: 'VCB', label: 'Vietcombank (VCB)' },
  { value: 'TCB', label: 'Techcombank (TCB)' },
  { value: 'BIDV', label: 'BIDV' },
  { value: 'MB', label: 'MB Bank' },
  { value: 'ACB', label: 'ACB' },
];

/** WF-N-12: Caregiver wallet balance, split-revenue ledger, bank account setup (step-up OTP), payout request & ICS calendar token. */
export function WalletPage() {
  const walletQuery = useWalletSummary();
  const earningsQuery = useWalletEarnings();
  const bankQuery = useBankAccount();
  const updateBank = useUpdateBankAccount();
  const requestPayout = useRequestPayout();
  const createIcs = useCreateCalendarFeedToken();
  const revokeIcs = useRevokeCalendarFeedToken();

  const [payoutAmount, setPayoutAmount] = useState('500000');
  const [bankCode, setBankCode] = useState('VCB');
  const [accountNumber, setAccountNumber] = useState('');
  const [holderName, setHolderName] = useState('');
  const [otpCode, setOtpCode] = useState('');
  const [latestPayoutStatus, setLatestPayoutStatus] = useState<string | null>(null);
  const [calendarToken, setCalendarToken] = useState<CalendarFeedTokenItem | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  if (walletQuery.isLoading || earningsQuery.isLoading) {
    return <HcLoading lines={4} />;
  }
  if (walletQuery.isError || earningsQuery.isError) {
    return (
      <HcErrorState
        onRetry={() => {
          void walletQuery.refetch();
          void earningsQuery.refetch();
        }}
      />
    );
  }

  const wallet = walletQuery.data;
  const earnings = earningsQuery.data?.content ?? [];
  const bank = bankQuery.data;

  const handlePayoutSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setErrorMsg(null);
    setNotice(null);
    const amount = Number(payoutAmount);
    if (!Number.isFinite(amount) || amount < 100_000) {
      setErrorMsg('Số tiền rút tối thiểu là 100.000 ₫.');
      return;
    }
    try {
      const res = await requestPayout.mutateAsync({ amountVnd: amount });
      setLatestPayoutStatus(res.status);
      setNotice(`Đã gửi yêu cầu rút ${AppFormatters.money(res.amountVnd)} (mã ${res.id}).`);
    } catch (err) {
      setErrorMsg(getC5ErrorMessage(err, 'Không thể gửi yêu cầu rút tiền.'));
    }
  };

  const handleBankUpdate = async (e: FormEvent) => {
    e.preventDefault();
    setErrorMsg(null);
    setNotice(null);
    if (accountNumber.trim().length < 6 || !holderName.trim() || otpCode.trim().length < 6) {
      setErrorMsg('Vui lòng nhập số tài khoản hợp lệ, tên chủ tài khoản trùng eKYC và mã OTP 6 chữ số.');
      return;
    }
    try {
      const updated = await updateBank.mutateAsync({
        bankCode,
        accountNumber: accountNumber.trim(),
        holderName: holderName.trim(),
        otpCode: otpCode.trim(),
      });
      setAccountNumber('');
      setOtpCode('');
      setNotice(
        `Đã cập nhật tài khoản ${updated.bankCode} (${updated.maskedAccountNumber}). Khóa rút tiền 24 giờ được áp dụng để bảo vệ tài khoản.`,
      );
    } catch (err) {
      setErrorMsg(getC5ErrorMessage(err, 'Không thể cập nhật tài khoản ngân hàng.'));
    }
  };

  const columns: HcDataTableColumn<EarningLineItem>[] = [
    {
      key: 'shift',
      header: 'Mã ca',
      renderCell: (row) => <span className="hc-tabular font-semibold">{row.shiftCode}</span>,
    },
    {
      key: 'partner',
      header: 'Đơn vị đối tác',
      renderCell: (row) => <span>{row.partnerOrgName ?? 'Tự do'}</span>,
    },
    {
      key: 'gross',
      header: 'Tổng ca',
      align: 'right',
      renderCell: (row) => <span className="hc-tabular">{AppFormatters.money(row.grossVnd)}</span>,
    },
    {
      key: 'deduct',
      header: 'Phí & Thuế',
      align: 'right',
      renderCell: (row) => (
        <span className="hc-tabular text-hc-text-secondary">
          -{AppFormatters.money(row.commissionVnd + row.partnerShareVnd + row.taxVnd)}
        </span>
      ),
    },
    {
      key: 'net',
      header: 'Thực nhận',
      align: 'right',
      renderCell: (row) => (
        <span className="hc-tabular font-bold text-hc-success">{AppFormatters.money(row.netVnd)}</span>
      ),
    },
    {
      key: 'status',
      header: 'Trạng thái',
      renderCell: (row) => {
        const meta = earningStatusMeta[row.status as keyof typeof earningStatusMeta] ?? earningStatusMeta.PENDING;
        return <HcStatusBadge label={meta.label} tone={meta.tone} icon={meta.icon} />;
      },
    },
  ];

  return (
    <div className="flex flex-col gap-hc-lg">
      <HcPageHeader
        title="Thu nhập & Ví nhân viên"
        subtitle="Theo dõi doanh thu từng ca sau khi chia doanh thu, thiết lập tài khoản nhận tiền và yêu cầu rút tiền."
      />

      {wallet?.payoutLockedUntil && (
        <aside
          role="alert"
          className="rounded-hc-sm border border-hc-warning bg-hc-warning-subtle px-hc-md py-hc-sm text-hc-body font-semibold text-hc-text-primary"
        >
          Tài khoản ngân hàng vừa thay đổi — tính năng rút tiền tạm khóa đến{' '}
          {AppFormatters.dateTime(wallet.payoutLockedUntil)}.
        </aside>
      )}

      {notice && (
        <aside
          role="status"
          className="rounded-hc-sm border border-hc-success bg-hc-success-subtle px-hc-md py-hc-sm text-hc-body font-semibold text-hc-text-primary"
        >
          {notice}
        </aside>
      )}

      {errorMsg && (
        <div
          role="alert"
          className="rounded-hc-sm border border-hc-danger bg-hc-danger-subtle px-hc-md py-hc-sm text-hc-body font-semibold text-hc-danger"
        >
          {errorMsg}
        </div>
      )}

      <div className="grid grid-cols-1 gap-hc-md md:grid-cols-3">
        <HcKpiCard
          label="Số dư khả dụng"
          value={AppFormatters.money(wallet?.availableVnd ?? 0)}
          tone="success"
          icon="account_balance_wallet"
          hint="Có thể tạo lệnh rút ngay (tối thiểu 100.000 ₫)"
        />
        <HcKpiCard
          label="Chờ đối soát (24 giờ)"
          value={AppFormatters.money(wallet?.pendingVnd ?? 0)}
          tone="warning"
          icon="hourglass_top"
          hint="Tự động mở khóa sau khi kết thúc ca 24h không khiếu nại"
        />
        <HcKpiCard
          label="Tài khoản nhận tiền"
          value={bank ? `${bank.bankCode} ${bank.maskedAccountNumber}` : 'Chưa liên kết'}
          tone="primary"
          icon="account_balance"
          hint={bank ? `Chủ TK: ${bank.holderName}` : 'Cần trùng tên eKYC đã xác minh'}
        />
      </div>

      <div className="grid grid-cols-1 gap-hc-lg lg:grid-cols-2">
        <form
          onSubmit={handlePayoutSubmit}
          className="flex flex-col gap-hc-md rounded-hc-sm border border-hc-border bg-hc-surface p-hc-lg shadow-hc-card"
        >
          <div className="flex items-center justify-between gap-hc-sm">
            <h2 className="m-0 text-hc-title font-bold text-hc-text-primary">Yêu cầu rút tiền</h2>
            {latestPayoutStatus && (
              <HcStatusBadge
                label={
                  payoutStatusMeta[latestPayoutStatus as keyof typeof payoutStatusMeta]?.label ?? latestPayoutStatus
                }
                tone="warning"
              />
            )}
          </div>
          <HcTextField
            label="Số tiền muốn rút (VNĐ)"
            type="number"
            required
            hint="Hạn mức tối thiểu 100.000 ₫/lần và tối đa 20.000.000 ₫/ngày."
            value={payoutAmount}
            onChange={(e) => setPayoutAmount(e.target.value)}
          />
          <HcPrimaryButton type="submit" loading={requestPayout.isPending} icon="payments">
            Gửi yêu cầu rút tiền
          </HcPrimaryButton>
        </form>

        <form
          onSubmit={handleBankUpdate}
          className="flex flex-col gap-hc-md rounded-hc-sm border border-hc-border bg-hc-surface p-hc-lg shadow-hc-card"
        >
          <h2 className="m-0 text-hc-title font-bold text-hc-text-primary">Cập nhật tài khoản ngân hàng</h2>
          <HcDropdown label="Ngân hàng" required value={bankCode} onValueChange={setBankCode} options={BANKS} />
          <HcTextField
            label="Số tài khoản"
            required
            placeholder="Nhập đầy đủ số tài khoản"
            value={accountNumber}
            onChange={(e) => setAccountNumber(e.target.value)}
          />
          <HcTextField
            label="Tên chủ tài khoản (không dấu, trùng CCCD eKYC)"
            required
            placeholder="NGUYEN VAN AN"
            value={holderName}
            onChange={(e) => setHolderName(e.target.value)}
          />
          <HcOtpField
            label="Mã OTP xác thực thay đổi tài khoản"
            required
            value={otpCode}
            onChange={setOtpCode}
            hint="Đổi tài khoản sẽ khóa rút tiền 24 giờ."
          />
          <HcSecondaryButton type="submit" loading={updateBank.isPending}>
            Lưu tài khoản ngân hàng
          </HcSecondaryButton>
        </form>
      </div>

      <section className="flex flex-col gap-hc-md">
        <h2 className="m-0 text-hc-title font-bold text-hc-text-primary">Chi tiết thu nhập từng ca</h2>
        <HcDataTable
          caption="Sổ cái thu nhập nhân viên"
          columns={columns}
          rows={earnings}
          getRowKey={(row) => row.id}
          empty={{ icon: 'payments', title: 'Chưa có dữ liệu thu nhập ca nào' }}
          mobileTitle={(row) => `${row.shiftCode} · ${AppFormatters.money(row.netVnd)}`}
          mobileStatus={(row) => {
            const meta = earningStatusMeta[row.status as keyof typeof earningStatusMeta] ?? earningStatusMeta.PENDING;
            return <HcStatusBadge label={meta.label} tone={meta.tone} icon={meta.icon} />;
          }}
        />
      </section>

      <section className="flex flex-col gap-hc-sm rounded-hc-sm border border-hc-border bg-hc-surface p-hc-md shadow-hc-card">
        <h2 className="m-0 text-hc-subtitle font-bold text-hc-text-primary">
          Đồng bộ lịch ca sang Google / Apple Calendar (.ics)
        </h2>
        <p className="m-0 text-hc-body text-hc-text-secondary">
          Đường dẫn chỉ gồm mã ca và thời gian — không chứa thông tin nhạy cảm hay địa chỉ chi tiết của khách hàng.
        </p>
        <div className="flex flex-wrap gap-hc-sm">
          <HcSecondaryButton
            loading={createIcs.isPending}
            icon="calendar_month"
            onClick={async () => {
              const token = await createIcs.mutateAsync();
              setCalendarToken(token);
            }}
          >
            Tạo / Làm mới liên kết .ics
          </HcSecondaryButton>
          {calendarToken && (
            <HcDangerButton
              loading={revokeIcs.isPending}
              onClick={async () => {
                await revokeIcs.mutateAsync();
                setCalendarToken(null);
              }}
            >
              Thu hồi liên kết .ics
            </HcDangerButton>
          )}
        </div>
        {calendarToken && (
          <code className="break-all rounded-hc-sm bg-hc-background px-hc-md py-hc-sm text-hc-caption text-hc-text-primary">
            {calendarToken.feedPath}
          </code>
        )}
      </section>
    </div>
  );
}
