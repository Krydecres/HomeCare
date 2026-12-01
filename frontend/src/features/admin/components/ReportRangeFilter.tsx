import { useTranslation } from 'react-i18next';
import { HcDateTimePicker } from '@/shared/ui/inputs/HcDateTimePicker';
import { HcTextField } from '@/shared/ui/inputs/HcTextField';
import { HcFilterBar } from '@/shared/ui/web/HcFilterBar';
import type { DateRange } from '../api/useAdminReports';

/** Date range + ward filter shared by WF-A-01 and WF-A-08 (US-13-001, US-13-002). */
export function ReportRangeFilter({ value, onChange }: { value: DateRange; onChange: (next: DateRange) => void }) {
  const { t } = useTranslation();
  const active = [value.from, value.to, value.wardCode].filter(Boolean).length;
  return (
    <HcFilterBar activeFilterCount={active} onReset={() => onChange({})}>
      <HcDateTimePicker
        label={t('common.from')}
        mode="date"
        value={value.from ?? ''}
        onChange={(e) => onChange({ ...value, from: e.target.value || undefined })}
      />
      <HcDateTimePicker
        label={t('common.to')}
        mode="date"
        value={value.to ?? ''}
        onChange={(e) => onChange({ ...value, to: e.target.value || undefined })}
      />
      <HcTextField
        label={t('adminDashboard.wardFilter')}
        value={value.wardCode ?? ''}
        maxLength={10}
        onChange={(e) => onChange({ ...value, wardCode: e.target.value.trim() || undefined })}
      />
    </HcFilterBar>
  );
}
