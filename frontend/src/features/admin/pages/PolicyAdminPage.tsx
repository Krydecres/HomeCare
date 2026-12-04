// WF-A-05 — PolicyAdminPage (NM-0178): immutable policy version publishing (commission, hospital share, cancellation, operational parameters US-13-006) and promotions/vouchers (US-04-007).
import { useState } from 'react';
import { useTranslation } from 'react-i18next';
import {
  useAdminPolicies,
  useAdminPromotions,
  useCreatePolicyVersion,
  useUpsertPromotion,
} from '@/features/catalog/api/useCatalog';
import { policyStatusMeta } from '@/shared/lib/statusMeta';
import { AppFormatters } from '@/shared/theme/AppFormatters';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcListTile } from '@/shared/ui/display/HcListTile';
import { HcSectionHeader } from '@/shared/ui/display/HcSectionHeader';
import { HcStatusBadge } from '@/shared/ui/display/HcStatusBadge';
import { HcCheckbox } from '@/shared/ui/inputs/HcCheckbox';
import { HcDropdown } from '@/shared/ui/inputs/HcDropdown';
import { HcTextField } from '@/shared/ui/inputs/HcTextField';
import { HcPageHeader } from '@/shared/ui/navigation/HcPageHeader';
import { HcSnackbar } from '@/shared/ui/navigation/HcSnackbar';
import { HcTabs, type HcTabItem } from '@/shared/ui/navigation/HcTabs';
import { HcLoading } from '@/shared/ui/states/HcLoading';

export function PolicyAdminPage() {
  const { t } = useTranslation();
  const policiesQuery = useAdminPolicies();
  const promotionsQuery = useAdminPromotions();
  const createPolicy = useCreatePolicyVersion();
  const upsertPromotion = useUpsertPromotion();

  const [platformFeeVnd, setPlatformFeeVnd] = useState('15000');
  const [hospitalShareBps, setHospitalShareBps] = useState('500');
  const [noShowFeeVnd, setNoShowFeeVnd] = useState('100000');
  const [payoutHoldHours, setPayoutHoldHours] = useState('24');
  const [maxShiftHours, setMaxShiftHours] = useState('12');
  const [offerTimeoutSeconds, setOfferTimeoutSeconds] = useState('180');
  const [changeNote, setChangeNote] = useState('');

  const [promoCode, setPromoCode] = useState('');
  const [promoName, setPromoName] = useState('');
  const [discountType, setDiscountType] = useState<'PERCENT' | 'AMOUNT'>('AMOUNT');
  const [discountValue, setDiscountValue] = useState('50000');
  const [compensationVoucher, setCompensationVoucher] = useState(false);
  const [toast, setToast] = useState<string | null>(null);

  const handlePublishPolicy = async () => {
    try {
      await createPolicy.mutateAsync({
        cancelRules: { freeBeforeHours: 24, lateFeePercent: 30, lastMinutePercent: 50 },
        commissionBpsByLevel: { C1: 1800, C2: 1600, C3: 1500, C4: 1300 },
        defaultHospitalShareBps: Number(hospitalShareBps) || 500,
        platformFeeVnd: Number(platformFeeVnd) || 15000,
        noShowFeeVnd: Number(noShowFeeVnd) || 100000,
        payoutHoldHours: Number(payoutHoldHours) || 24,
        operationalParams: {
          maxShiftHours: Number(maxShiftHours) || 12,
          maxWeeklyHours: 60,
          minRestHours: 8,
          offerTimeoutSeconds: Number(offerTimeoutSeconds) || 180,
          geofenceHomeMeters: 150,
          geofenceHospitalMeters: 300,
        },
        effectiveFrom: new Date().toISOString(),
        changeNote: changeNote.trim() || 'Cập nhật tham số vận hành từ trang quản trị',
      });
      setChangeNote('');
      setToast(t('adminCatalog.savedAdminToast'));
    } catch (err) {
      setToast(err instanceof Error ? err.message : t('state.errorTitle'));
    }
  };

  const handleCreatePromo = async () => {
    if (!promoCode.trim() || !promoName.trim()) return;
    const now = new Date();
    const validTo = new Date(now.getTime() + 30 * 24 * 3600 * 1000);
    try {
      await upsertPromotion.mutateAsync({
        code: promoCode.trim().toUpperCase(),
        name: promoName.trim(),
        discountType,
        discountValue: Number(discountValue) || 50000,
        minOrderVnd: 200000,
        maxUses: 100,
        onePerAccount: true,
        compensationVoucher,
        validFrom: now.toISOString(),
        validTo: validTo.toISOString(),
        active: true,
      });
      setPromoCode('');
      setPromoName('');
      setToast(t('adminCatalog.savedAdminToast'));
    } catch (err) {
      setToast(err instanceof Error ? err.message : t('state.errorTitle'));
    }
  };

  const tabs: HcTabItem[] = [
    {
      value: 'policies',
      label: t('adminCatalog.tabPolicyVersions'),
      icon: 'policy',
      content: (
        <div className="grid grid-cols-1 gap-hc-lg lg:grid-cols-2">
          <section className="flex flex-col gap-hc-md rounded-hc-sm border border-hc-border bg-hc-surface p-hc-md shadow-hc-card">
            <HcSectionHeader title={t('adminCatalog.publishPolicy')} />
            <div className="grid grid-cols-1 gap-hc-sm sm:grid-cols-2">
              <HcTextField
                label={t('adminCatalog.platformFeeLabel')}
                value={platformFeeVnd}
                onChange={(e) => setPlatformFeeVnd(e.target.value)}
              />
              <HcTextField
                label={t('adminCatalog.hospitalShareLabel')}
                value={hospitalShareBps}
                onChange={(e) => setHospitalShareBps(e.target.value)}
              />
              <HcTextField
                label={t('adminCatalog.noShowFeeLabel')}
                value={noShowFeeVnd}
                onChange={(e) => setNoShowFeeVnd(e.target.value)}
              />
              <HcTextField
                label={t('adminCatalog.payoutHoldLabel')}
                value={payoutHoldHours}
                onChange={(e) => setPayoutHoldHours(e.target.value)}
              />
              <HcTextField
                label="Giờ tối đa / ca (4–24h)"
                value={maxShiftHours}
                onChange={(e) => setMaxShiftHours(e.target.value)}
              />
              <HcTextField
                label="Thời gian chờ nhận đề nghị ca (giây)"
                value={offerTimeoutSeconds}
                onChange={(e) => setOfferTimeoutSeconds(e.target.value)}
              />
            </div>
            <HcTextField
              label={t('adminCatalog.changeNoteLabel')}
              value={changeNote}
              onChange={(e) => setChangeNote(e.target.value)}
            />
            <div className="flex justify-end">
              <HcPrimaryButton
                icon="publish"
                loading={createPolicy.isPending}
                onClick={() => void handlePublishPolicy()}
              >
                {t('adminCatalog.publishPolicy')}
              </HcPrimaryButton>
            </div>
          </section>

          <section className="flex flex-col gap-hc-sm">
            <HcSectionHeader title="Lịch sử phiên bản bất biến" />
            {policiesQuery.isPending ? (
              <HcLoading variant="rows" lines={3} />
            ) : (
              (policiesQuery.data ?? []).map((pv) => {
                const meta = policyStatusMeta[pv.status];
                return (
                  <HcListTile
                    key={pv.id}
                    title={`Phiên bản v${pv.policyVersion} · Phí nền tảng ${AppFormatters.money(pv.platformFeeVnd)}`}
                    subtitle={` Chia bệnh viện ${pv.defaultHospitalShareBps / 100}% · Áp dụng từ ${AppFormatters.dateTime(
                      pv.effectiveFrom,
                    )}`}
                    trailing={<HcStatusBadge label={meta.label} tone={meta.tone} icon={meta.icon} />}
                  />
                );
              })
            )}
          </section>
        </div>
      ),
    },
    {
      value: 'promotions',
      label: t('adminCatalog.tabPromotions'),
      icon: 'redeem',
      content: (
        <div className="grid grid-cols-1 gap-hc-lg lg:grid-cols-2">
          <section className="flex flex-col gap-hc-md rounded-hc-sm border border-hc-border bg-hc-surface p-hc-md shadow-hc-card">
            <HcTextField
              label={t('adminCatalog.promoCodeLabel')}
              required
              value={promoCode}
              onChange={(e) => setPromoCode(e.target.value)}
            />
            <HcTextField
              label={t('adminCatalog.promoNameLabel')}
              required
              value={promoName}
              onChange={(e) => setPromoName(e.target.value)}
            />
            <div className="grid grid-cols-1 gap-hc-sm sm:grid-cols-2">
              <HcDropdown
                label="Hình thức giảm"
                value={discountType}
                onValueChange={(v) => setDiscountType(v as 'PERCENT' | 'AMOUNT')}
                options={[
                  { value: 'AMOUNT', label: 'Số tiền cố định (VND)' },
                  { value: 'PERCENT', label: 'Phần trăm (%)' },
                ]}
              />
              <HcTextField
                label={t('adminCatalog.promoValueLabel')}
                value={discountValue}
                onChange={(e) => setDiscountValue(e.target.value)}
              />
            </div>
            <HcCheckbox
              label="Voucher đền bù sự cố (gán đích danh khách hàng)"
              checked={compensationVoucher}
              onCheckedChange={setCompensationVoucher}
            />
            <div className="flex justify-end">
              <HcPrimaryButton icon="add" loading={upsertPromotion.isPending} onClick={() => void handleCreatePromo()}>
                {t('adminCatalog.createPromo')}
              </HcPrimaryButton>
            </div>
          </section>

          <section className="flex flex-col gap-hc-sm">
            <HcSectionHeader title="Danh sách mã khuyến mãi" />
            {(promotionsQuery.data ?? []).map((p) => (
              <HcListTile
                key={p.id}
                title={`${p.code} — ${p.name}`}
                subtitle={`Đã dùng ${p.usedCount}/${p.maxUses} · Hết hạn ${AppFormatters.date(p.validTo)}`}
                trailing={
                  <HcStatusBadge
                    label={p.active ? 'Đang chạy' : 'Ngừng'}
                    tone={p.active ? 'success' : 'neutral'}
                    icon="sell"
                  />
                }
              />
            ))}
          </section>
        </div>
      ),
    },
  ];

  return (
    <div className="mx-auto flex w-full max-w-hc-content flex-col gap-hc-lg px-hc-md py-hc-lg md:px-hc-lg">
      <HcPageHeader title={t('adminCatalog.policiesTitle')} subtitle={t('adminCatalog.policiesSubtitle')} />
      <HcTabs items={tabs} defaultValue="policies" />
      <HcSnackbar open={Boolean(toast)} message={toast ?? ''} tone="success" onClose={() => setToast(null)} />
    </div>
  );
}
