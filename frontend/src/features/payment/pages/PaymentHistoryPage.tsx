import { useState } from 'react';
import { Link } from 'react-router';
import type { PaymentHistoryItem } from '@/shared/api/c5Client';
import { paymentStatusMeta } from '@/shared/lib/statusMeta';
import { AppFormatters } from '@/shared/theme/AppFormatters';
import { HcSecondaryButton } from '@/shared/ui/buttons/HcSecondaryButton';
import { HcStatusBadge } from '@/shared/ui/display/HcStatusBadge';
import { HcPageHeader } from '@/shared/ui/navigation/HcPageHeader';
import { HcDataTable, type HcDataTableColumn } from '@/shared/ui/web/HcDataTable';
import { HcDetailDrawer } from '@/shared/ui/web/HcDetailDrawer';
import { useInvoiceDetail, usePaymentHistory } from '../api/usePaymentApi';

/** WF-C-15: Customer payment history table with receipt and e-invoice detail drawer. */
export function PaymentHistoryPage() {
  const historyQuery = usePaymentHistory();
  const [selectedPayment, setSelectedPayment] = useState<PaymentHistoryItem | null>(null);
  const invoiceQuery = useInvoiceDetail(selectedPayment?.invoiceId ?? undefined);

  const columns: HcDataTableColumn<PaymentHistoryItem>[] = [
    {
      key: 'txn',
      header: 'Mã giao dịch',
      renderCell: (row) => <span className="hc-tabular font-semibold">{row.gatewayTxnRef}</span>,
    },
    {
      key: 'gateway',
      header: 'Cổng thanh toán',
      renderCell: (row) => <span>{row.gateway}</span>,
    },
    {
      key: 'purpose',
      header: 'Mục đích',
      renderCell: (row) => (
        <span>
          {row.paymentPurpose === 'TIP'
            ? 'Thưởng nhân viên'
            : row.paymentPurpose === 'ADDITIONAL'
              ? 'Phụ phí ca'
              : 'Đặt lịch chăm sóc'}
        </span>
      ),
    },
    {
      key: 'amount',
      header: 'Số tiền',
      align: 'right',
      renderCell: (row) => <span className="hc-tabular font-semibold">{AppFormatters.money(row.amountVnd)}</span>,
    },
    {
      key: 'status',
      header: 'Trạng thái',
      renderCell: (row) => {
        const meta =
          paymentStatusMeta[row.status as keyof typeof paymentStatusMeta] ?? paymentStatusMeta.SUCCEEDED;
        return <HcStatusBadge label={meta.label} tone={meta.tone} icon={meta.icon} />;
      },
    },
    {
      key: 'time',
      header: 'Thời gian',
      renderCell: (row) => (
        <span className="hc-tabular">{AppFormatters.dateTime(row.paidAt ?? row.createdAt)}</span>
      ),
    },
    {
      key: 'action',
      header: 'Hóa đơn',
      align: 'right',
      renderCell: (row) => (
        <HcSecondaryButton dense onClick={() => setSelectedPayment(row)}>
          {row.invoiceId ? 'Xem hóa đơn' : 'Chi tiết'}
        </HcSecondaryButton>
      ),
    },
  ];

  const rows = historyQuery.data?.content ?? [];

  return (
    <div className="flex flex-col gap-hc-lg">
      <HcPageHeader
        title="Lịch sử thanh toán & Hóa đơn"
        subtitle="Tra cứu biên lai VNPay/MoMo, tiền hoàn và hóa đơn điện tử VAT."
        backTo="/customer/bookings"
      />

      <HcDataTable
        caption="Danh sách giao dịch thanh toán"
        columns={columns}
        rows={rows}
        getRowKey={(row) => row.id}
        loading={historyQuery.isLoading}
        error={
          historyQuery.isError
            ? { onRetry: () => void historyQuery.refetch() }
            : undefined
        }
        empty={{
          icon: 'receipt_long',
          title: 'Chưa có giao dịch thanh toán nào',
          hint: 'Các giao dịch đặt lịch hoặc tiền thưởng sẽ hiển thị tại đây.',
        }}
        mobileTitle={(row) => `${row.gateway} · ${row.gatewayTxnRef}`}
        mobileStatus={(row) => {
          const meta =
            paymentStatusMeta[row.status as keyof typeof paymentStatusMeta] ?? paymentStatusMeta.SUCCEEDED;
          return <HcStatusBadge label={meta.label} tone={meta.tone} icon={meta.icon} />;
        }}
      />

      <HcDetailDrawer
        open={Boolean(selectedPayment)}
        onOpenChange={(open) => {
          if (!open) setSelectedPayment(null);
        }}
        title={selectedPayment ? `Biên lai ${selectedPayment.gatewayTxnRef}` : 'Chi tiết giao dịch'}
        subtitle={
          selectedPayment
            ? `Cổng ${selectedPayment.gateway} · ${AppFormatters.dateTime(selectedPayment.paidAt ?? selectedPayment.createdAt)}`
            : undefined
        }
      >
        {selectedPayment && (
          <div className="flex flex-col gap-hc-md">
            <div className="rounded-hc-sm border border-hc-border bg-hc-background p-hc-md">
              <p className="hc-tabular m-0 text-hc-body">
                Số tiền thanh toán: <strong>{AppFormatters.money(selectedPayment.amountVnd)}</strong>
              </p>
              <p className="hc-tabular m-0 mt-hc-xs text-hc-body">
                Đã hoàn tiền: <strong>{AppFormatters.money(selectedPayment.refundedVnd)}</strong>
              </p>
              <p className="m-0 mt-hc-xs text-hc-body">
                Đơn liên quan:{' '}
                <Link className="font-semibold text-hc-primary underline" to={`/customer/bookings/${selectedPayment.bookingId}`}>
                  {selectedPayment.bookingId}
                </Link>
              </p>
            </div>

            {selectedPayment.invoiceId && invoiceQuery.data && (
              <section className="flex flex-col gap-hc-xs rounded-hc-sm border border-hc-border bg-hc-surface p-hc-md">
                <h3 className="m-0 text-hc-subtitle font-bold text-hc-text-primary">
                  Hóa đơn điện tử {invoiceQuery.data.invoiceNumber}
                </h3>
                <p className="m-0 text-hc-body text-hc-text-secondary">
                  Mã tra cứu CQT: {invoiceQuery.data.eInvoiceRef ?? 'Đang đồng bộ'}
                </p>
                <p className="m-0 text-hc-body text-hc-text-secondary">
                  Đơn vị: {invoiceQuery.data.companyName ?? 'Khách hàng cá nhân'}
                </p>
                <p className="hc-tabular m-0 text-hc-body font-semibold text-hc-primary">
                  Tổng hóa đơn: {AppFormatters.money(invoiceQuery.data.totalVnd)}
                </p>
                <p className="m-0 text-hc-caption text-hc-text-secondary">
                  Tệp PDF: {invoiceQuery.data.fileKey}
                </p>
              </section>
            )}
          </div>
        )}
      </HcDetailDrawer>
    </div>
  );
}
