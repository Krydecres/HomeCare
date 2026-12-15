/* eslint-disable @typescript-eslint/no-explicit-any */
// WF-N-13 ShiftExecution (US-08-006, API-SV10-008→012). NM-0273.
import { useCallback, useEffect, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { useParams } from 'react-router';
import { HcSosButton } from '@/shared/ui/buttons/HcSosButton';
import { HcEmergencyBanner } from '@/shared/ui/domain/HcEmergencyBanner';
import { VitalSignField } from '@/shared/ui/domain/VitalSignField';
import { HcRadioOption } from '@/shared/ui/inputs/HcRadioOption';
import { HcLoading } from '@/shared/ui/states/HcLoading';
import { HcErrorState } from '@/shared/ui/states/HcErrorState';
import { HcEmptyState } from '@/shared/ui/states/HcEmptyState';
import { apiClient } from '@/shared/api/apiClient';

type TaskRow = {
  id: string;
  careTaskId: string;
  title: string;
  result: string;
  doneAt: string;
};

export function ShiftExecutionPage() {
  const { t } = useTranslation();
  const { shiftId } = useParams<{ shiftId: string }>();
  const shiftIdStr = shiftId!;
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [tasks] = useState<TaskRow[]>([]);
  const [vitalValue, setVitalValue] = useState('');

  const load = useCallback(async () => {
    try {
      setLoading(true);
      const { error: err, response } = await apiClient.GET('/api/v1/shifts/{shiftId}/visit' as any as any, {
        params: { path: { shiftId: shiftIdStr } },
      });
      if (err || !response.ok) throw new Error(t('state.errorTitle'));
    } catch (e) {
      setError(e instanceof Error ? e.message : t('state.errorHint'));
    } finally {
      setLoading(false);
    }
  }, [shiftIdStr, t]);

  useEffect(() => {
    const timer = setTimeout(() => load(), 0);
    return () => clearTimeout(timer);
  }, [shiftIdStr, load]);

  async function updateTask(taskId: string, result: string) {
    try {
      const { error: err, response } = await apiClient.PUT(
        '/api/v1/shifts/{shiftId}/visit/{visitId}/tasks/{taskId}' as any as any,
        {
          params: { path: { shiftId: shiftIdStr, visitId: shiftIdStr, taskId } },
          body: { visitId: shiftIdStr, careTaskId: taskId, result },
        },
      );
      if (err || !response.ok) throw new Error(t('state.errorTitle'));
      load();
    } catch (e) {
      setError(e instanceof Error ? e.message : t('state.errorHint'));
    }
  }

  async function recordVitals() {
    try {
      const { error: err, response } = await apiClient.POST(
        '/api/v1/shifts/{shiftId}/visit/{visitId}/vital-signs' as any as any,
        {
          params: { path: { shiftId: shiftIdStr, visitId: shiftIdStr } },
          body: {
            visitId: shiftIdStr,
            vitalType: 'BP_SYS',
            value: vitalValue,
            unit: 'mmHg',
            measuredAt: new Date().toISOString(),
          },
        },
      );
      if (err || !response.ok) throw new Error(t('state.errorTitle'));
      setVitalValue('');
      load();
    } catch (e) {
      setError(e instanceof Error ? e.message : t('state.errorHint'));
    }
  }

  if (loading) return <HcLoading variant="table" lines={3} />;
  if (error) return <HcErrorState title={t('state.errorTitle')} hint={error} onRetry={load} />;

  return (
    <main className="flex flex-col gap-hc-md">
      <section className="flex flex-wrap items-center justify-between gap-hc-sm">
        <div>
          <h1 className="m-0 text-hc-title text-hc-text-primary">{t('nav.schedule')}</h1>
          <p className="m-0 text-hc-body text-hc-text-secondary">
            {t('shiftCode')}: {shiftId}
          </p>
        </div>
        <HcSosButton onActivate={() => {}} floating />
      </section>

      <HcEmergencyBanner />

      <section className="rounded-hc-sm border border-hc-border bg-hc-surface p-hc-md">
        <h2 className="m-0 mb-hc-md text-hc-subtitle font-semibold text-hc-text-primary">Công việc</h2>
        {tasks.length === 0 ? (
          <HcEmptyState icon="checklist" title={t('ui.noRows')} hint="Chưa có công việc nào cho ca này." />
        ) : (
          <ul className="m-0 flex flex-col gap-hc-sm">
            {tasks.map((task) => (
              <li
                key={task.id}
                className="flex items-center justify-between gap-hc-ms rounded-hc-sm border p-hc-md bg-hc-surface"
              >
                <span className="text-hc-body text-hc-text-primary">{task.title}</span>
                <div className="flex gap-hc-xs">
                  <HcRadioOption
                    name={`task-${task.id}`}
                    value="DONE"
                    checked={task.result === 'DONE'}
                    onChange={() => updateTask(task.careTaskId, 'DONE')}
                    title={t('vitalNormal')}
                  />
                  <HcRadioOption
                    name={`task-${task.id}`}
                    value="SKIP"
                    checked={task.result === 'SKIP'}
                    onChange={() => updateTask(task.careTaskId, 'SKIP')}
                    title="Bỏ qua"
                  />
                </div>
              </li>
            ))}
          </ul>
        )}
      </section>

      <section className="rounded-hc-sm border border-hc-border bg-hc-surface p-hc-md">
        <h2 className="m-0 mb-hc-md text-hc-subtitle font-semibold text-hc-text-primary">Chỉ số sinh tồn</h2>
        <VitalSignField
          label="Huyết áp tâm thu"
          unit="mmHg"
          value={vitalValue}
          onChange={setVitalValue}
          warnLow={90}
          warnHigh={140}
          dangerLow={70}
          dangerHigh={180}
        />
        <button
          onClick={recordVitals}
          disabled={!vitalValue.trim()}
          className="hc-pressable mt-hc-md inline-flex items-center gap-hc-sm rounded-hc-sm border border-hc-primary bg-hc-primary px-hc-md py-hc-xs text-hc-body font-semibold text-hc-on-primary hover:opacity-95 disabled:opacity-50 disabled:cursor-not-allowed"
        >
          Ghi nhận
        </button>
      </section>
    </main>
  );
}
