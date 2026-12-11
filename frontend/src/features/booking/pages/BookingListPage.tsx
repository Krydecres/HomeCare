import { useState } from 'react';
import { useNavigate } from 'react-router';
import type { BookingSummary } from '@/shared/api/c5Client';
import type { bookingStatusMeta } from '@/shared/lib/statusMeta';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcSecondaryButton } from '@/shared/ui/buttons/HcSecondaryButton';
import { BookingCard } from '@/shared/ui/cards/BookingCard';
import { HcPageHeader } from '@/shared/ui/navigation/HcPageHeader';
import { HcTabs } from '@/shared/ui/navigation/HcTabs';
import { HcEmptyState } from '@/shared/ui/states/HcEmptyState';
import { HcErrorState } from '@/shared/ui/states/HcErrorState';
import { HcLoading } from '@/shared/ui/states/HcLoading';
import {
  useBookings,
  useCareRecipients,
  useCareServices,
  useRebookBooking,
} from '../api/useBookingApi';

type TabKey = 'UPCOMING' | 'PAST' | 'CANCELLED' | 'ALL';

const TAB_DEFS: Array<{ value: TabKey; label: string }> = [
  { value: 'UPCOMING', label: 'Sắp tới' },
  { value: 'PAST', label: 'Đã hoàn thành' },
  { value: 'CANCELLED', label: 'Đã hủy' },
  { value: 'ALL', label: 'Tất cả' },
];

/** WF-C-08 list: customer bookings grouped by tab with pay / detail / rebook quick actions. */
export function BookingListPage() {
  const navigate = useNavigate();
  const [tab, setTab] = useState<TabKey>('UPCOMING');
  const bookingsQuery = useBookings(tab);
  const recipientsQuery = useCareRecipients();
  const servicesQuery = useCareServices();
  const rebook = useRebookBooking();

  const recipientNameById = new Map((recipientsQuery.data ?? []).map((r) => [r.id, r.fullName]));
  const wardByRecipientId = new Map((recipientsQuery.data ?? []).map((r) => [r.id, r.wardName]));
  const serviceNameById = new Map((servicesQuery.data ?? []).map((s) => [s.id, s.name]));

  const handleRebook = async (b: BookingSummary) => {
    const quote = await rebook.mutateAsync(b.id);
    navigate('/customer/bookings/quote', {
      state: {
        quote,
        recipientName: recipientNameById.get(b.careRecipientId) ?? b.careRecipientId,
        serviceName: serviceNameById.get(b.careServiceId) ?? b.careServiceId,
      },
    });
  };

  const renderList = () => {
    if (bookingsQuery.isLoading) return <HcLoading variant="cards" lines={3} />;
    if (bookingsQuery.isError) return <HcErrorState onRetry={() => void bookingsQuery.refetch()} />;

    const items = bookingsQuery.data?.content ?? [];
    if (items.length === 0) {
      return (
        <HcEmptyState
          icon="event_note"
          title="Chưa có lịch đặt nào trong mục này"
          hint="Bạn có thể đặt lịch chăm sóc mới chỉ trong vài bước."
          action={
            <HcPrimaryButton onClick={() => navigate('/customer/bookings/new')}>
              Đặt lịch chăm sóc mới
            </HcPrimaryButton>
          }
        />
      );
    }

    return (
      <div className="grid grid-cols-1 gap-hc-md md:grid-cols-2">
        {items.map((b) => {
          const durationMinutes = Math.max(
            60,
            Math.round((new Date(b.lastEndAt).getTime() - new Date(b.firstStartAt).getTime()) / 60_000),
          );
          const status = (b.status in
          {
            PENDING_PAYMENT: 1,
            SEARCHING: 1,
            CONFIRMED: 1,
            IN_PROGRESS: 1,
            COMPLETED: 1,
            CANCELLED: 1,
            NO_MATCH: 1,
          }
            ? b.status
            : 'CONFIRMED') as keyof typeof bookingStatusMeta;

          return (
            <BookingCard
              key={b.id}
              bookingCode={b.bookingCode}
              serviceName={serviceNameById.get(b.careServiceId) ?? 'Dịch vụ chăm sóc'}
              recipientName={recipientNameById.get(b.careRecipientId) ?? b.careRecipientId}
              wardName={wardByRecipientId.get(b.careRecipientId) ?? `Phường ${b.wardCode}`}
              startAt={b.firstStartAt}
              durationMinutes={durationMinutes}
              totalVnd={b.totalVnd}
              status={status}
              urgency={b.bookingType === 'URGENT' ? 'URGENT' : 'NORMAL'}
              actions={
                <>
                  <HcSecondaryButton dense onClick={() => navigate(`/customer/bookings/${b.id}`)}>
                    Xem chi tiết
                  </HcSecondaryButton>
                  {b.status === 'PENDING_PAYMENT' && (
                    <HcPrimaryButton dense onClick={() => navigate(`/customer/bookings/${b.id}/pay`)}>
                      Thanh toán ngay
                    </HcPrimaryButton>
                  )}
                  {b.status === 'COMPLETED' && (
                    <HcSecondaryButton dense loading={rebook.isPending} onClick={() => void handleRebook(b)}>
                      Đặt lại
                    </HcSecondaryButton>
                  )}
                </>
              }
            />
          );
        })}
      </div>
    );
  };

  return (
    <div className="flex flex-col gap-hc-lg">
      <HcPageHeader
        title="Lịch đặt chăm sóc"
        subtitle="Theo dõi trạng thái đơn, chi tiết từng ca và thực hiện đổi lịch hoặc đặt lại."
        actions={
          <div className="flex flex-wrap gap-hc-sm">
            <HcSecondaryButton onClick={() => navigate('/customer/payments')}>
              Lịch sử thanh toán
            </HcSecondaryButton>
            <HcPrimaryButton icon="add" onClick={() => navigate('/customer/bookings/new')}>
              Đặt lịch mới
            </HcPrimaryButton>
          </div>
        }
      />

      <HcTabs
        value={tab}
        onValueChange={(next) => setTab(next as TabKey)}
        items={TAB_DEFS.map((t) => ({
          value: t.value,
          label: t.label,
          content: renderList(),
        }))}
      />
    </div>
  );
}
