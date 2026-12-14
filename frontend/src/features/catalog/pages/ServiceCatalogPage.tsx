// WF-C-04 — ServiceCatalogPage (NM-0134): public service catalog with 115 emergency banner, category/ward filters, prescription warning, scope drawer, surcharges, long-term packages, and coming-soon waitlist.
import { useState } from 'react';
import { useTranslation } from 'react-i18next';
import {
  useCareServiceDetail,
  useCareServices,
  useRegisterAreaInterest,
  useServiceAreas,
} from '@/features/catalog/api/useCatalog';
import { AppFormatters } from '@/shared/theme/AppFormatters';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcSecondaryButton } from '@/shared/ui/buttons/HcSecondaryButton';
import { HcIcon } from '@/shared/ui/display/HcIcon';
import { HcListTile } from '@/shared/ui/display/HcListTile';
import { HcSectionHeader } from '@/shared/ui/display/HcSectionHeader';
import { HcStatusBadge } from '@/shared/ui/display/HcStatusBadge';
import { PriceBreakdownTable } from '@/shared/ui/display/PriceBreakdownTable';
import { HcEmergencyBanner } from '@/shared/ui/domain/HcEmergencyBanner';
import { HcChip } from '@/shared/ui/inputs/HcChip';
import { HcDropdown } from '@/shared/ui/inputs/HcDropdown';
import { HcPageHeader } from '@/shared/ui/navigation/HcPageHeader';
import { HcSnackbar } from '@/shared/ui/navigation/HcSnackbar';
import { HcEmptyState } from '@/shared/ui/states/HcEmptyState';
import { HcErrorState } from '@/shared/ui/states/HcErrorState';
import { HcLoading } from '@/shared/ui/states/HcLoading';
import { HcDetailDrawer } from '@/shared/ui/web/HcDetailDrawer';

const CATEGORY_CHIPS = [
  { code: '', labelKey: 'catalog.filterAllCategories', icon: 'apps' },
  { code: 'ELDERLY_CARE', labelKey: 'catalog.catElderly', icon: 'elderly' },
  { code: 'MEDICAL_CARE', labelKey: 'catalog.catMedical', icon: 'medical_services' },
  { code: 'MATERNITY_CARE', labelKey: 'catalog.catMaternity', icon: 'child_care' },
  { code: 'HOSPITAL_SITTING', labelKey: 'catalog.catHospital', icon: 'local_hospital' },
];

export function ServiceCatalogPage() {
  const { t } = useTranslation();
  const [category, setCategory] = useState('');
  const [wardCode, setWardCode] = useState('GL-QNN');
  const [selectedServiceId, setSelectedServiceId] = useState<string | null>(null);
  const [toast, setToast] = useState<string | null>(null);

  const areasQuery = useServiceAreas();
  const servicesQuery = useCareServices({ category, wardCode });
  const detailQuery = useCareServiceDetail(selectedServiceId);
  const registerInterest = useRegisterAreaInterest();

  const selectedArea = (areasQuery.data ?? []).find((a) => a.wardCode === wardCode);
  const isComingSoon = selectedArea?.status === 'COMING_SOON';

  const handleJoinWaitlist = async () => {
    try {
      await registerInterest.mutateAsync({ wardCode, note: 'Customer requested expansion from catalog' });
      setToast(t('catalog.waitlistSaved'));
    } catch (err) {
      setToast(err instanceof Error ? err.message : t('state.errorTitle'));
    }
  };

  return (
    <div className="mx-auto flex w-full max-w-hc-content flex-col gap-hc-lg px-hc-md py-hc-lg md:px-hc-lg">
      <HcEmergencyBanner />

      <HcPageHeader title={t('catalog.title')} subtitle={t('catalog.subtitle')} />

      <div className="flex flex-col gap-hc-md rounded-hc-sm border border-hc-border bg-hc-surface p-hc-md shadow-hc-card">
        <div className="flex flex-wrap gap-hc-sm">
          {CATEGORY_CHIPS.map((c) => (
            <HcChip
              key={c.code || 'all'}
              label={t(c.labelKey)}
              icon={c.icon}
              selected={category === c.code}
              onClick={() => setCategory(c.code)}
            />
          ))}
        </div>

        <div className="w-full sm:w-80">
          <HcDropdown
            label={t('catalog.wardFilterLabel')}
            value={wardCode}
            onValueChange={setWardCode}
            options={(
              areasQuery.data ?? [
                { wardCode: 'GL-QNN', name: 'Phường Quy Nhơn Nam', status: 'ACTIVE' },
                { wardCode: 'GL-QNB', name: 'Phường Quy Nhơn Bắc', status: 'COMING_SOON' },
              ]
            ).map((a) => ({
              value: a.wardCode,
              label: `${a.name} (${a.status})`,
            }))}
          />
        </div>

        {isComingSoon && selectedArea && (
          <div className="flex flex-col justify-between gap-hc-sm rounded-hc-sm border border-hc-info bg-hc-info-subtle p-hc-md sm:flex-row sm:items-center">
            <span className="text-hc-body text-hc-text-primary">
              {t('catalog.comingSoonBanner', { ward: selectedArea.name })}
            </span>
            <HcPrimaryButton
              dense
              icon="notifications_active"
              loading={registerInterest.isPending}
              onClick={() => void handleJoinWaitlist()}
            >
              {t('catalog.joinWaitlist')}
            </HcPrimaryButton>
          </div>
        )}
      </div>

      {servicesQuery.isPending ? (
        <HcLoading variant="rows" lines={3} />
      ) : servicesQuery.isError ? (
        <HcErrorState onRetry={() => void servicesQuery.refetch()} />
      ) : !servicesQuery.data || servicesQuery.data.length === 0 ? (
        <HcEmptyState icon="medical_services" title={t('ui.noRows')} />
      ) : (
        <div className="grid grid-cols-1 gap-hc-md lg:grid-cols-2">
          {servicesQuery.data.map((svc) => (
            <article
              key={svc.id}
              className="flex flex-col justify-between gap-hc-md rounded-hc-sm border border-hc-border bg-hc-surface p-hc-md shadow-hc-card"
            >
              <div className="flex flex-col gap-hc-sm">
                <div className="flex flex-wrap items-start justify-between gap-hc-xs">
                  <h2 className="m-0 text-hc-subtitle text-hc-text-primary">{svc.name}</h2>
                  <span className="hc-tabular text-hc-body font-bold text-hc-primary">
                    {t('catalog.startingFrom', {
                      price: AppFormatters.money(svc.startingPriceVnd),
                      unit: svc.startingPriceUnit,
                    })}
                  </span>
                </div>

                {svc.description && <p className="m-0 text-hc-body text-hc-text-secondary">{svc.description}</p>}

                <div className="flex flex-wrap gap-hc-xs">
                  <HcStatusBadge
                    label={svc.staffType === 'NURSE' ? t('catalog.nurseRequired') : t('catalog.careWorkerAllowed')}
                    tone={svc.staffType === 'NURSE' ? 'primary' : 'info'}
                    icon="badge"
                  />
                  <HcStatusBadge
                    label={t('catalog.minHours', { hours: svc.minDurationHours })}
                    tone="neutral"
                    icon="schedule"
                  />
                  {svc.requiresPrescription && (
                    <HcStatusBadge label={t('catalog.prescriptionRequired')} tone="warning" icon="clinical_notes" />
                  )}
                </div>
              </div>

              <div className="flex justify-end border-t border-hc-border pt-hc-sm">
                <HcSecondaryButton dense icon="visibility" onClick={() => setSelectedServiceId(svc.id)}>
                  {t('catalog.viewScope')}
                </HcSecondaryButton>
              </div>
            </article>
          ))}
        </div>
      )}

      <HcDetailDrawer
        open={Boolean(selectedServiceId)}
        onOpenChange={(open) => {
          if (!open) setSelectedServiceId(null);
        }}
        title={detailQuery.data?.name ?? t('state.loading')}
        subtitle={detailQuery.data?.code}
        footer={
          <HcSecondaryButton dense onClick={() => setSelectedServiceId(null)}>
            {t('ui.close')}
          </HcSecondaryButton>
        }
      >
        {detailQuery.isPending || !detailQuery.data ? (
          <HcLoading lines={4} />
        ) : (
          <div className="flex flex-col gap-hc-md">
            <section className="flex flex-col gap-hc-xs">
              <HcSectionHeader title={t('catalog.includedTitle')} />
              {detailQuery.data.includedTasks.map((task) => (
                <HcListTile
                  key={task}
                  leading={<HcIcon name="check_circle" className="text-hc-success" />}
                  title={task}
                />
              ))}
            </section>

            <section className="flex flex-col gap-hc-xs">
              <HcSectionHeader title={t('catalog.excludedTitle')} />
              {detailQuery.data.excludedTasks.map((task) => (
                <HcListTile key={task} leading={<HcIcon name="cancel" className="text-hc-danger" />} title={task} />
              ))}
            </section>

            <PriceBreakdownTable
              items={detailQuery.data.prices.map((p) => ({
                label: `${p.priceUnit} · Cấp ${p.caregiverLevel}`,
                amountVnd: p.priceVnd,
              }))}
              totalVnd={detailQuery.data.startingPriceVnd}
            />

            {detailQuery.data.packages.length > 0 && (
              <section className="flex flex-col gap-hc-xs">
                <HcSectionHeader title={t('catalog.packagesTitle')} />
                {detailQuery.data.packages.map((pkg) => (
                  <HcListTile
                    key={pkg.id}
                    leading={<HcIcon name="inventory_2" className="text-hc-primary" />}
                    title={`${pkg.name} (${pkg.sessionCount} buổi × ${pkg.hoursPerSession}h)`}
                    subtitle={`Giảm ${pkg.discountBps / 100}% · Hiệu lực ${pkg.validityDays} ngày`}
                  />
                ))}
              </section>
            )}
          </div>
        )}
      </HcDetailDrawer>

      <HcSnackbar open={Boolean(toast)} message={toast ?? ''} tone="success" onClose={() => setToast(null)} />
    </div>
  );
}
