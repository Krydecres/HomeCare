// WF-A-03 — ServiceCatalogAdminPage (NM-0176): admin management for care services, hourly/shift unit prices, surcharges, long-term packages, and inpatient hospitals.
import { useState } from 'react';
import { useTranslation } from 'react-i18next';
import {
  useAdminCareServices,
  useAdminHospitals,
  useAdminPackages,
  useAdminSurcharges,
  useUpdateAdminServicePrices,
  useUpsertAdminCareService,
} from '@/features/catalog/api/useCatalog';
import type { components } from '@/shared/api/schema';
import { AppFormatters } from '@/shared/theme/AppFormatters';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcSecondaryButton } from '@/shared/ui/buttons/HcSecondaryButton';
import { HcListTile } from '@/shared/ui/display/HcListTile';
import { HcStatusBadge } from '@/shared/ui/display/HcStatusBadge';
import { HcCheckbox } from '@/shared/ui/inputs/HcCheckbox';
import { HcDropdown } from '@/shared/ui/inputs/HcDropdown';
import { HcSwitch } from '@/shared/ui/inputs/HcSwitch';
import { HcTextField } from '@/shared/ui/inputs/HcTextField';
import { HcPageHeader } from '@/shared/ui/navigation/HcPageHeader';
import { HcSnackbar } from '@/shared/ui/navigation/HcSnackbar';
import { HcTabs, type HcTabItem } from '@/shared/ui/navigation/HcTabs';
import { HcLoading } from '@/shared/ui/states/HcLoading';
import { HcDataTable, type HcDataTableColumn } from '@/shared/ui/web/HcDataTable';
import { HcDataTableActionCell } from '@/shared/ui/web/HcDataTableActionCell';
import { HcDataTableBadgeCell } from '@/shared/ui/web/HcDataTableBadgeCell';
import { HcDataTableCell } from '@/shared/ui/web/HcDataTableCell';
import { HcDetailDrawer } from '@/shared/ui/web/HcDetailDrawer';

type ServiceSummary = components['schemas']['CareServiceSummaryResponse'];

export function ServiceCatalogAdminPage() {
  const { t } = useTranslation();
  const servicesQuery = useAdminCareServices();
  const surchargesQuery = useAdminSurcharges();
  const packagesQuery = useAdminPackages();
  const hospitalsQuery = useAdminHospitals();
  const upsertService = useUpsertAdminCareService();
  const updatePrices = useUpdateAdminServicePrices();

  const [drawerOpen, setDrawerOpen] = useState(false);
  const [editingId, setEditingId] = useState<string | undefined>(undefined);
  const [code, setCode] = useState('POST_OP_DRESSING');
  const [name, setName] = useState('');
  const [category, setCategory] = useState('ELDERLY_CARE');
  const [staffType, setStaffType] = useState<'CARE_WORKER' | 'NURSE'>('CARE_WORKER');
  const [requiresPrescription, setRequiresPrescription] = useState(false);
  const [visible, setVisible] = useState(true);
  const [hourlyPrice, setHourlyPrice] = useState('120000');
  const [toast, setToast] = useState<string | null>(null);

  const openCreate = () => {
    setEditingId(undefined);
    setCode('');
    setName('');
    setCategory('ELDERLY_CARE');
    setStaffType('CARE_WORKER');
    setRequiresPrescription(false);
    setVisible(true);
    setHourlyPrice('120000');
    setDrawerOpen(true);
  };

  const openEdit = (row: ServiceSummary) => {
    setEditingId(row.id);
    setCode(row.code);
    setName(row.name);
    setCategory(row.category);
    setStaffType(row.staffType);
    setRequiresPrescription(row.requiresPrescription);
    setVisible(row.visible);
    setHourlyPrice(String(row.startingPriceVnd));
    setDrawerOpen(true);
  };

  const handleSaveService = async () => {
    if (!code.trim() || !name.trim()) return;
    try {
      const saved = await upsertService.mutateAsync({
        id: editingId,
        body: {
          code: code.trim(),
          name: name.trim(),
          category,
          requiresMedical: staffType === 'NURSE',
          staffType,
          minLevel: 'C1',
          suppliesPreparedBy: 'FAMILY',
          minDurationHours: 4,
          requiredStaffCount: 1,
          requiresPrescription,
          allowedWardCodes: ['GL-QNN'],
          visible,
        },
      });
      const vnd = Number(hourlyPrice.replace(/\D/g, '') || '0');
      if (vnd > 0) {
        await updatePrices.mutateAsync({
          id: saved.id,
          body: {
            prices: [
              {
                priceUnit: 'HOUR',
                caregiverLevel: 'C1',
                priceVnd: vnd,
                effectiveFrom: new Date().toISOString(),
              },
            ],
          },
        });
      }
      setDrawerOpen(false);
      setToast(t('adminCatalog.savedAdminToast'));
    } catch (err) {
      setToast(err instanceof Error ? err.message : t('state.errorTitle'));
    }
  };

  const columns: HcDataTableColumn<ServiceSummary>[] = [
    {
      key: 'name',
      header: t('adminCatalog.serviceName'),
      isRawTd: true,
      renderCell: (row) => (
        <HcDataTableCell>
          <div className="flex flex-col">
            <strong>{row.name}</strong>
            <span className="text-hc-caption text-hc-text-secondary">{`${row.code} · ${row.category}`}</span>
          </div>
        </HcDataTableCell>
      ),
      renderMobileValue: (row) => `${row.code} · ${row.category}`,
    },
    {
      key: 'staffType',
      header: 'Nhân sự',
      isRawTd: true,
      renderCell: (row) => (
        <HcDataTableBadgeCell
          label={`${row.staffType} ≥ ${row.minLevel}`}
          tone={row.staffType === 'NURSE' ? 'primary' : 'info'}
          icon="badge"
        />
      ),
      renderMobileValue: (row) => `${row.staffType} ≥ ${row.minLevel}`,
    },
    {
      key: 'price',
      header: 'Giá khởi điểm',
      align: 'right',
      isRawTd: true,
      renderCell: (row) => (
        <HcDataTableCell align="right" numeric nowrap>
          {AppFormatters.money(row.startingPriceVnd)}
        </HcDataTableCell>
      ),
      renderMobileValue: (row) => AppFormatters.money(row.startingPriceVnd),
    },
    {
      key: 'visible',
      header: 'Hiển thị',
      isRawTd: true,
      renderCell: (row) => (
        <HcDataTableBadgeCell
          label={row.visible ? 'Đang mở' : 'Đã ẩn'}
          tone={row.visible ? 'success' : 'neutral'}
          icon={row.visible ? 'visibility' : 'visibility_off'}
        />
      ),
    },
    {
      key: 'actions',
      header: t('ui.tableActions'),
      align: 'right',
      isRawTd: true,
      hideOnMobile: true,
      renderCell: (row) => (
        <HcDataTableActionCell primaryLabel="Chỉnh sửa" primaryIcon="edit" onPrimaryClick={() => openEdit(row)} />
      ),
    },
  ];

  const tabs: HcTabItem[] = [
    {
      value: 'services',
      label: t('adminCatalog.tabServices'),
      icon: 'medical_services',
      content: servicesQuery.isPending ? (
        <HcLoading variant="rows" lines={4} />
      ) : (
        <HcDataTable
          columns={columns}
          rows={servicesQuery.data ?? []}
          getRowKey={(r) => r.id}
          caption={t('adminCatalog.servicesTitle')}
          mobileTitle={(r) => r.name}
          mobileStatus={(r) => (
            <HcStatusBadge
              label={r.visible ? 'Đang mở' : 'Đã ẩn'}
              tone={r.visible ? 'success' : 'neutral'}
              icon="visibility"
            />
          )}
          mobileFooter={(r) => (
            <HcSecondaryButton dense icon="edit" onClick={() => openEdit(r)}>
              Chỉnh sửa
            </HcSecondaryButton>
          )}
        />
      ),
    },
    {
      value: 'surcharges',
      label: t('adminCatalog.tabSurcharges'),
      icon: 'percent',
      content: (
        <div className="flex flex-col gap-hc-sm rounded-hc-sm border border-hc-border bg-hc-surface p-hc-md shadow-hc-card">
          {(surchargesQuery.data ?? []).map((s) => (
            <HcListTile
              key={s.id}
              title={s.surchargeType}
              subtitle={`Tỷ lệ: ${s.rateBps / 100}% · Phụ thu cố định: ${AppFormatters.money(s.flatAmountVnd)}`}
              trailing={
                <HcStatusBadge
                  label={s.active ? 'Đang bật' : 'Tắt'}
                  tone={s.active ? 'success' : 'neutral'}
                  icon="check_circle"
                />
              }
            />
          ))}
        </div>
      ),
    },
    {
      value: 'packages',
      label: t('adminCatalog.tabPackages'),
      icon: 'inventory_2',
      content: (
        <div className="flex flex-col gap-hc-sm rounded-hc-sm border border-hc-border bg-hc-surface p-hc-md shadow-hc-card">
          {(packagesQuery.data ?? []).map((p) => (
            <HcListTile
              key={p.id}
              title={`${p.name} (${p.code})`}
              subtitle={`${p.careServiceName} · ${p.sessionCount} buổi × ${p.hoursPerSession}h · Giảm ${
                p.discountBps / 100
              }%`}
            />
          ))}
        </div>
      ),
    },
    {
      value: 'hospitals',
      label: t('adminCatalog.tabHospitals'),
      icon: 'local_hospital',
      content: (
        <div className="flex flex-col gap-hc-sm rounded-hc-sm border border-hc-border bg-hc-surface p-hc-md shadow-hc-card">
          {(hospitalsQuery.data ?? []).map((h) => (
            <HcListTile
              key={h.id}
              title={`${h.name} (${h.code})`}
              subtitle={`${h.address} · Bán kính geofence: ${h.geofenceRadiusMeters}m`}
            />
          ))}
        </div>
      ),
    },
  ];

  return (
    <div className="mx-auto flex w-full max-w-hc-content flex-col gap-hc-lg px-hc-md py-hc-lg md:px-hc-lg">
      <HcPageHeader
        title={t('adminCatalog.servicesTitle')}
        subtitle={t('adminCatalog.servicesSubtitle')}
        actions={
          <HcPrimaryButton icon="add" onClick={openCreate}>
            {t('adminCatalog.addService')}
          </HcPrimaryButton>
        }
      />

      <HcTabs items={tabs} defaultValue="services" />

      <HcDetailDrawer
        open={drawerOpen}
        onOpenChange={setDrawerOpen}
        title={editingId ? t('adminCatalog.serviceName') : t('adminCatalog.addService')}
        footer={
          <>
            <HcSecondaryButton dense onClick={() => setDrawerOpen(false)}>
              {t('ui.close')}
            </HcSecondaryButton>
            <HcPrimaryButton
              dense
              icon="save"
              loading={upsertService.isPending || updatePrices.isPending}
              onClick={() => void handleSaveService()}
            >
              {t('adminCatalog.saveService')}
            </HcPrimaryButton>
          </>
        }
      >
        <div className="flex flex-col gap-hc-md">
          <HcTextField
            label={t('adminCatalog.serviceCode')}
            required
            value={code}
            onChange={(e) => setCode(e.target.value)}
          />
          <HcTextField
            label={t('adminCatalog.serviceName')}
            required
            value={name}
            onChange={(e) => setName(e.target.value)}
          />
          <HcDropdown
            label="Nhóm dịch vụ"
            value={category}
            onValueChange={setCategory}
            options={[
              { value: 'ELDERLY_CARE', label: t('catalog.catElderly') },
              { value: 'MEDICAL_CARE', label: t('catalog.catMedical') },
              { value: 'MATERNITY_CARE', label: t('catalog.catMaternity') },
              { value: 'HOSPITAL_SITTING', label: t('catalog.catHospital') },
            ]}
          />
          <HcDropdown
            label="Loại nhân sự bắt buộc"
            value={staffType}
            onValueChange={(v) => setStaffType(v as 'CARE_WORKER' | 'NURSE')}
            options={[
              { value: 'CARE_WORKER', label: t('catalog.careWorkerAllowed') },
              { value: 'NURSE', label: t('catalog.nurseRequired') },
            ]}
          />
          <HcTextField
            label={t('adminCatalog.basePriceLabel')}
            value={hourlyPrice}
            onChange={(e) => setHourlyPrice(e.target.value)}
          />
          <HcCheckbox
            label={t('catalog.prescriptionRequired')}
            checked={requiresPrescription}
            onCheckedChange={setRequiresPrescription}
          />
          <HcSwitch label="Hiển thị trên danh mục khách hàng" checked={visible} onCheckedChange={setVisible} />
        </div>
      </HcDetailDrawer>

      <HcSnackbar open={Boolean(toast)} message={toast ?? ''} tone="success" onClose={() => setToast(null)} />
    </div>
  );
}
