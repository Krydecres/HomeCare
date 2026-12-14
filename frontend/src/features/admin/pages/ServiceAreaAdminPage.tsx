// WF-A-04 — ServiceAreaAdminPage (NM-0177): service area ward management (pilot Quy Nhơn Nam) with OpenStreetMap preview, waitlist demand counts, and emergency disaster suspension (US-13-008).
import { useState } from 'react';
import { useTranslation } from 'react-i18next';
import { useServiceAreas, useUpsertServiceArea } from '@/features/catalog/api/useCatalog';
import type { components } from '@/shared/api/schema';
import { serviceAreaStatusMeta } from '@/shared/lib/statusMeta';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcSecondaryButton } from '@/shared/ui/buttons/HcSecondaryButton';
import { HcStatusBadge } from '@/shared/ui/display/HcStatusBadge';
import { HcMapView } from '@/shared/ui/domain/HcMapView';
import { HcDropdown } from '@/shared/ui/inputs/HcDropdown';
import { HcSwitch } from '@/shared/ui/inputs/HcSwitch';
import { HcTextField } from '@/shared/ui/inputs/HcTextField';
import { HcPageHeader } from '@/shared/ui/navigation/HcPageHeader';
import { HcSnackbar } from '@/shared/ui/navigation/HcSnackbar';
import { HcLoading } from '@/shared/ui/states/HcLoading';
import { HcDataTable, type HcDataTableColumn } from '@/shared/ui/web/HcDataTable';
import { HcDataTableActionCell } from '@/shared/ui/web/HcDataTableActionCell';
import { HcDataTableBadgeCell } from '@/shared/ui/web/HcDataTableBadgeCell';
import { HcDataTableCell } from '@/shared/ui/web/HcDataTableCell';
import { HcDetailDrawer } from '@/shared/ui/web/HcDetailDrawer';

type AreaRow = components['schemas']['ServiceAreaResponse'];

export function ServiceAreaAdminPage() {
  const { t } = useTranslation();
  const areasQuery = useServiceAreas();
  const upsertArea = useUpsertServiceArea();

  const [selected, setSelected] = useState<AreaRow | null>(null);
  const [status, setStatus] = useState<'ACTIVE' | 'COMING_SOON' | 'SUSPENDED'>('ACTIVE');
  const [emergencySuspension, setEmergencySuspension] = useState(false);
  const [suspensionReason, setSuspensionReason] = useState('');
  const [toast, setToast] = useState<string | null>(null);

  const openAreaDrawer = (row: AreaRow) => {
    setSelected(row);
    setStatus(row.status);
    setEmergencySuspension(row.emergencySuspension);
    setSuspensionReason(row.suspensionReason ?? '');
  };

  const handleSave = async () => {
    if (!selected) return;
    try {
      await upsertArea.mutateAsync({
        wardCode: selected.wardCode,
        body: {
          provinceCode: selected.provinceCode,
          provinceName: selected.provinceName,
          name: selected.name,
          status: emergencySuspension ? 'SUSPENDED' : status,
          centerLat: selected.centerLat ?? 13.7695,
          centerLng: selected.centerLng ?? 109.2235,
          radiusMeters: selected.radiusMeters || 4500,
          suspensionReason: suspensionReason.trim() || undefined,
          emergencySuspension,
        },
      });
      setSelected(null);
      setToast(t('adminCatalog.savedAdminToast'));
    } catch (err) {
      setToast(err instanceof Error ? err.message : t('state.errorTitle'));
    }
  };

  const columns: HcDataTableColumn<AreaRow>[] = [
    {
      key: 'name',
      header: 'Phường / Xã',
      isRawTd: true,
      renderCell: (row) => (
        <HcDataTableCell>
          <div className="flex flex-col">
            <strong>{row.name}</strong>
            <span className="text-hc-caption text-hc-text-secondary">{`${row.wardCode} · ${row.provinceName}`}</span>
          </div>
        </HcDataTableCell>
      ),
      renderMobileValue: (row) => `${row.wardCode} · ${row.provinceName}`,
    },
    {
      key: 'status',
      header: 'Trạng thái',
      isRawTd: true,
      renderCell: (row) => {
        const meta = serviceAreaStatusMeta[row.status];
        return <HcDataTableBadgeCell label={meta.label} tone={meta.tone} icon={meta.icon} />;
      },
    },
    {
      key: 'waitlist',
      header: 'Danh sách chờ mở',
      align: 'right',
      isRawTd: true,
      renderCell: (row) => (
        <HcDataTableCell align="right" numeric nowrap>
          {`${row.waitlistCount} lượt đăng ký`}
        </HcDataTableCell>
      ),
      renderMobileValue: (row) => `${row.waitlistCount} lượt đăng ký`,
    },
    {
      key: 'actions',
      header: t('ui.tableActions'),
      align: 'right',
      isRawTd: true,
      hideOnMobile: true,
      renderCell: (row) => (
        <HcDataTableActionCell primaryLabel="Cấu hình" primaryIcon="tune" onPrimaryClick={() => openAreaDrawer(row)} />
      ),
    },
  ];

  const rows = areasQuery.data ?? [];
  const primaryArea = rows[0];

  return (
    <div className="mx-auto flex w-full max-w-hc-content flex-col gap-hc-lg px-hc-md py-hc-lg md:px-hc-lg">
      <HcPageHeader title={t('adminCatalog.areasTitle')} subtitle={t('adminCatalog.areasSubtitle')} />

      <HcMapView
        latitude={primaryArea?.centerLat ?? 13.7695}
        longitude={primaryArea?.centerLng ?? 109.2235}
        label={primaryArea?.name ?? 'Phường Quy Nhơn Nam'}
        geofenceRadiusMeters={primaryArea?.radiusMeters ?? 4500}
      />

      {areasQuery.isPending ? (
        <HcLoading variant="rows" lines={3} />
      ) : (
        <HcDataTable
          columns={columns}
          rows={rows}
          getRowKey={(r) => r.wardCode}
          caption={t('adminCatalog.areasTitle')}
          mobileTitle={(r) => r.name}
          mobileStatus={(r) => {
            const meta = serviceAreaStatusMeta[r.status];
            return <HcStatusBadge label={meta.label} tone={meta.tone} icon={meta.icon} />;
          }}
          mobileFooter={(r) => (
            <HcSecondaryButton dense icon="tune" onClick={() => openAreaDrawer(r)}>
              Cấu hình
            </HcSecondaryButton>
          )}
        />
      )}

      <HcDetailDrawer
        open={Boolean(selected)}
        onOpenChange={(open) => {
          if (!open) setSelected(null);
        }}
        title={selected ? `${selected.name} (${selected.wardCode})` : ''}
        footer={
          selected ? (
            <>
              <HcSecondaryButton dense onClick={() => setSelected(null)}>
                {t('ui.close')}
              </HcSecondaryButton>
              <HcPrimaryButton dense icon="save" loading={upsertArea.isPending} onClick={() => void handleSave()}>
                {t('adminCatalog.saveArea')}
              </HcPrimaryButton>
            </>
          ) : undefined
        }
      >
        {selected && (
          <div className="flex flex-col gap-hc-md">
            <HcDropdown
              label="Trạng thái khu vực"
              value={status}
              onValueChange={(v) => setStatus(v as 'ACTIVE' | 'COMING_SOON' | 'SUSPENDED')}
              options={[
                { value: 'ACTIVE', label: serviceAreaStatusMeta.ACTIVE.label },
                { value: 'COMING_SOON', label: serviceAreaStatusMeta.COMING_SOON.label },
                { value: 'SUSPENDED', label: serviceAreaStatusMeta.SUSPENDED.label },
              ]}
            />
            <HcSwitch
              label={t('adminCatalog.emergencySuspendLabel')}
              checked={emergencySuspension}
              onCheckedChange={setEmergencySuspension}
            />
            {(status === 'SUSPENDED' || emergencySuspension) && (
              <HcTextField
                label={t('adminCatalog.suspensionReasonLabel')}
                required
                multiline
                rows={3}
                value={suspensionReason}
                onChange={(e) => setSuspensionReason(e.target.value)}
              />
            )}
          </div>
        )}
      </HcDetailDrawer>

      <HcSnackbar open={Boolean(toast)} message={toast ?? ''} tone="success" onClose={() => setToast(null)} />
    </div>
  );
}
