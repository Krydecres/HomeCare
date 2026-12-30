// WF-N-07 Lịch làm việc và giờ rảnh
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useEffect, useState } from 'react';
import { Controller, useFieldArray, useForm, useWatch } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { useTranslation } from 'react-i18next';
import { z } from 'zod';
import { caregiverApi } from '@/features/caregiver-profile/api/caregiverApi';
import { CaregiverPageFrame, CaregiverPanel } from '@/features/caregiver-profile/components/CaregiverPageFrame';
import { AppFormatters } from '@/shared/theme/AppFormatters';
import { HcStatusBadge } from '@/shared/ui/display/HcStatusBadge';
import { HcErrorState } from '@/shared/ui/states/HcErrorState';
import { HcLoading } from '@/shared/ui/states/HcLoading';
import { HcEmptyState } from '@/shared/ui/states/HcEmptyState';
import { HcDropdown } from '@/shared/ui/inputs/HcDropdown';
import { HcTextField } from '@/shared/ui/inputs/HcTextField';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcSecondaryButton } from '@/shared/ui/buttons/HcSecondaryButton';
import { HcCheckbox } from '@/shared/ui/inputs/HcCheckbox';
import { HcOfflineBanner } from '@/shared/ui/states/HcOfflineBanner';
import { uploadFile } from '@/shared/api/unwrap';

type Shift = {
  id: string;
  careServiceId?: string;
  serviceCode?: string;
  careRecipientId?: string;
  startAt: string;
  endAt: string;
  status: string;
  wardCode?: string;
  wardName?: string;
};
type ShiftDetail = Shift & { locationSnapshot?: string; notes?: string };
type Recipient = {
  healthProfile?: { allergies?: string; riskFlags?: string[] };
  addresses?: Array<{ addressLine: string; entranceNotes?: string }>;
};
type CarePlan = {
  planVersion?: number;
  status?: string;
  tasks?: Array<{ id: string; name: string; scheduledTime: string; required: boolean; instructions?: string }>;
};
type Window = { day: string; start: string; end: string };
type Exception = { id: string; date: string; start: string | null; end: string | null; type: string };
const days = ['MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY'];
const weeklySchema = z.object({
  windows: z.array(z.object({ day: z.string().min(1), start: z.string().min(1), end: z.string().min(1) })).min(1),
});
const exceptionSchema = z.object({
  date: z.string().min(1),
  type: z.enum(['BUSY', 'AVAILABLE']),
  start: z.string(),
  end: z.string(),
});
type WeeklyForm = z.infer<typeof weeklySchema>;
type ExceptionForm = z.infer<typeof exceptionSchema>;

function conflictsWithShift(shift: Shift, windows: Window[]) {
  if (['CANCELLED', 'COMPLETED'].includes(shift.status)) return false;
  const start = new Date(shift.startAt);
  const end = new Date(shift.endAt);
  const day = days[(start.getDay() + 6) % 7];
  const startTime = `${String(start.getHours()).padStart(2, '0')}:${String(start.getMinutes()).padStart(2, '0')}`;
  const endTime = `${String(end.getHours()).padStart(2, '0')}:${String(end.getMinutes()).padStart(2, '0')}`;
  return !windows.some((window) => window.day === day && window.start <= startTime && window.end >= endTime);
}

export function CaregiverSchedulePage() {
  const { t } = useTranslation();
  const queryClient = useQueryClient();
  const [view, setView] = useState<'day' | 'week' | 'list'>('week');
  const [selectedDate, setSelectedDate] = useState(() => new Date().toISOString().slice(0, 10));
  const [selectedShiftId, setSelectedShiftId] = useState<string | null>(null);
  const [cancellationReason, setCancellationReason] = useState('');
  const [forceMajeure, setForceMajeure] = useState(false);
  const [cancellationEvidence, setCancellationEvidence] = useState<File | null>(null);
  const [currentTime, setCurrentTime] = useState(() => Date.now());
  useEffect(() => {
    const timer = window.setInterval(() => setCurrentTime(Date.now()), 60_000);
    return () => window.clearInterval(timer);
  }, []);
  const [offline, setOffline] = useState(() => typeof navigator !== 'undefined' && !navigator.onLine);
  const snapshotQuery = useQuery({
    queryKey: ['caregiver', 'schedule-snapshot'],
    queryFn: async () => {
      if (typeof caches === 'undefined') return null;
      const response = await caches.match('/hc-schedule-snapshot-at');
      return response ? response.text() : null;
    },
    enabled: offline,
  });
  const shiftsQuery = useQuery({
    queryKey: ['caregiver', 'shifts'],
    queryFn: () => caregiverApi.get<Shift[]>('/api/v1/shifts/me'),
  });
  const serviceIds = [
    ...new Set(shiftsQuery.data?.map((shift) => shift.careServiceId).filter((id): id is string => !!id) ?? []),
  ];
  const serviceNamesQuery = useQuery({
    queryKey: ['caregiver', 'schedule-service-names', serviceIds],
    queryFn: async () => {
      const services = await Promise.all(
        serviceIds.map((id) => caregiverApi.get<{ id: string; name: string }>(`/api/v1/services/${id}`)),
      );
      return new Map(services.map((service) => [service.id, service.name]));
    },
    enabled: serviceIds.length > 0,
    retry: false,
  });
  const selectedShift = shiftsQuery.data?.find((shift) => shift.id === selectedShiftId);
  const detailQuery = useQuery({
    queryKey: ['caregiver', 'shift-detail', selectedShiftId],
    queryFn: () => caregiverApi.get<ShiftDetail>(`/api/v1/shifts/${selectedShiftId}`),
    enabled: !!selectedShiftId,
  });
  const recipientId = detailQuery.data?.careRecipientId ?? selectedShift?.careRecipientId;
  const recipientQuery = useQuery({
    queryKey: ['caregiver', 'schedule-recipient', recipientId],
    queryFn: () => caregiverApi.get<Recipient>(`/api/v1/care-recipients/${recipientId}`),
    enabled: !!selectedShiftId && !!recipientId,
    retry: false,
  });
  const carePlanQuery = useQuery({
    queryKey: ['caregiver', 'schedule-care-plan', recipientId],
    queryFn: () =>
      caregiverApi.get<CarePlan>(`/api/v1/care-recipients/${recipientId}/care-plan?shiftId=${selectedShiftId}`),
    enabled: !!selectedShiftId && !!recipientId,
    retry: false,
  });
  const weeklyQuery = useQuery({
    queryKey: ['caregiver', 'availability'],
    queryFn: () => caregiverApi.get<{ windows: Window[] }>('/api/v1/caregivers/me/availability'),
  });
  const exceptionsQuery = useQuery({
    queryKey: ['caregiver', 'availability-exceptions'],
    queryFn: () => caregiverApi.get<Exception[]>('/api/v1/caregivers/me/availability-exceptions'),
  });
  const weeklyForm = useForm<WeeklyForm>({
    resolver: zodResolver(weeklySchema),
    defaultValues: { windows: [{ day: 'MONDAY', start: '08:00', end: '17:00' }] },
  });
  const { fields, append, remove } = useFieldArray({ control: weeklyForm.control, name: 'windows' });
  const exceptionForm = useForm<ExceptionForm>({
    resolver: zodResolver(exceptionSchema),
    defaultValues: { date: '', type: 'BUSY', start: '', end: '' },
  });
  const windows = useWatch({ control: weeklyForm.control, name: 'windows' });
  const exceptionTimes = useWatch({ control: exceptionForm.control });
  const weeklyMutation = useMutation({
    mutationFn: (value: WeeklyForm) => caregiverApi.put('/api/v1/caregivers/me/availability', value),
    onSuccess: () => void queryClient.invalidateQueries({ queryKey: ['caregiver', 'availability'] }),
  });
  const exceptionMutation = useMutation({
    mutationFn: (value: ExceptionForm) =>
      caregiverApi.post('/api/v1/caregivers/me/availability-exceptions', {
        ...value,
        start: value.start || null,
        end: value.end || null,
      }),
    onSuccess: () => {
      exceptionForm.reset();
      void queryClient.invalidateQueries({ queryKey: ['caregiver', 'availability-exceptions'] });
    },
  });
  const cancellationMutation = useMutation({
    mutationFn: async (shiftId: string) => {
      let evidenceKey: string | undefined;
      if (forceMajeure && cancellationEvidence) {
        const uploaded = await uploadFile<{ evidenceKey: string }>(
          '/api/v1/caregivers/me/cancellation-evidence',
          cancellationEvidence,
        );
        evidenceKey = uploaded.evidenceKey;
      }
      return caregiverApi.post(`/api/v1/shifts/${shiftId}/caregiver-cancellation`, {
        reason: cancellationReason.trim(),
        emergency: forceMajeure,
        evidenceKey,
      });
    },
    onSuccess: () => {
      setSelectedShiftId(null);
      setCancellationReason('');
      setForceMajeure(false);
      setCancellationEvidence(null);
      void queryClient.invalidateQueries({ queryKey: ['caregiver', 'shifts'] });
    },
  });

  useEffect(() => {
    if (weeklyQuery.data?.windows.length) weeklyForm.reset({ windows: weeklyQuery.data.windows });
  }, [weeklyQuery.data, weeklyForm]);

  useEffect(() => {
    const onOnline = () => setOffline(false);
    const onOffline = () => setOffline(true);
    window.addEventListener('online', onOnline);
    window.addEventListener('offline', onOffline);
    return () => {
      window.removeEventListener('online', onOnline);
      window.removeEventListener('offline', onOffline);
    };
  }, []);

  if (shiftsQuery.isPending || (!offline && (weeklyQuery.isPending || exceptionsQuery.isPending)))
    return <HcLoading lines={6} />;
  if (shiftsQuery.isError || (!offline && (weeklyQuery.isError || exceptionsQuery.isError))) {
    return (
      <HcErrorState
        onRetry={() => {
          void shiftsQuery.refetch();
          void weeklyQuery.refetch();
          void exceptionsQuery.refetch();
        }}
      />
    );
  }
  if (!shiftsQuery.data) return <HcLoading lines={6} />;
  const shifts = [...shiftsQuery.data].sort((a, b) => a.startAt.localeCompare(b.startAt));
  const viewDate = new Date(`${selectedDate}T00:00:00`);
  const weekStart = new Date(viewDate);
  weekStart.setDate(viewDate.getDate() - ((viewDate.getDay() + 6) % 7));
  const weekEnd = new Date(weekStart);
  weekEnd.setDate(weekStart.getDate() + 7);
  const visibleShifts = shifts.filter((shift) => {
    if (offline) {
      const today = new Date();
      today.setHours(0, 0, 0, 0);
      const dayAfterTomorrow = new Date(today);
      dayAfterTomorrow.setDate(today.getDate() + 2);
      const start = new Date(shift.startAt);
      if (start < today || start >= dayAfterTomorrow) return false;
    }
    if (view === 'list') return true;
    const start = new Date(shift.startAt);
    return view === 'day' ? start.toDateString() === viewDate.toDateString() : start >= weekStart && start < weekEnd;
  });
  const invalidWindow = windows.some((window) => window.end <= window.start);
  const invalidExceptionTime =
    Boolean(exceptionTimes.start) !== Boolean(exceptionTimes.end) ||
    Boolean(exceptionTimes.start && exceptionTimes.end && exceptionTimes.end <= exceptionTimes.start);
  const dayOptions = days.map((day, index) => ({ value: day, label: t(`caregiver.weekday${index + 1}`) }));

  return (
    <CaregiverPageFrame title={t('caregiver.scheduleTitle')} subtitle={t('caregiver.scheduleHint')}>
      {offline && <HcOfflineBanner snapshotAt={snapshotQuery.data ?? undefined} />}
      <CaregiverPanel title={t('caregiver.weeklyAvailability')}>
        <form
          className="flex flex-col gap-hc-md"
          onSubmit={weeklyForm.handleSubmit((value) => weeklyMutation.mutate(value))}
        >
          {fields.map((field, index) => (
            <div key={field.id} className="flex flex-wrap items-end gap-hc-sm">
              <Controller
                control={weeklyForm.control}
                name={`windows.${index}.day`}
                render={({ field: input }) => (
                  <HcDropdown
                    label={t('caregiver.weekday')}
                    options={dayOptions}
                    value={input.value}
                    onValueChange={input.onChange}
                  />
                )}
              />
              <HcTextField
                label={t('caregiver.fromTime')}
                type="time"
                {...weeklyForm.register(`windows.${index}.start`)}
              />
              <HcTextField label={t('caregiver.toTime')} type="time" {...weeklyForm.register(`windows.${index}.end`)} />
              {fields.length > 1 && (
                <HcSecondaryButton type="button" onClick={() => remove(index)}>
                  {t('caregiver.removeWindow')}
                </HcSecondaryButton>
              )}
            </div>
          ))}
          {invalidWindow && (
            <p role="alert" className="text-hc-caption text-hc-danger">
              {t('caregiver.invalidTimeWindow')}
            </p>
          )}
          {shifts.some((shift) => conflictsWithShift(shift, windows)) && (
            <p role="alert" className="text-hc-caption text-hc-warning">
              {t('caregiver.availabilityConflictWarning')}
            </p>
          )}
          {weeklyMutation.isError && (
            <p role="alert" className="text-hc-caption text-hc-danger">
              {t('caregiver.availabilitySaveError')}
            </p>
          )}
          <div className="flex flex-wrap gap-hc-sm">
            <HcSecondaryButton type="button" onClick={() => append({ day: 'MONDAY', start: '08:00', end: '17:00' })}>
              {t('caregiver.addWindow')}
            </HcSecondaryButton>
            <HcPrimaryButton type="submit" disabled={weeklyMutation.isPending || invalidWindow}>
              {t('ui.save')}
            </HcPrimaryButton>
          </div>
        </form>
      </CaregiverPanel>
      <CaregiverPanel title={t('caregiver.dailyExceptions')}>
        <form
          className="flex flex-col gap-hc-md"
          onSubmit={exceptionForm.handleSubmit((value) => exceptionMutation.mutate(value))}
        >
          <HcTextField label={t('caregiver.exceptionDate')} type="date" required {...exceptionForm.register('date')} />
          <Controller
            control={exceptionForm.control}
            name="type"
            render={({ field }) => (
              <HcDropdown
                label={t('caregiver.exceptionType')}
                options={[
                  { value: 'BUSY', label: t('caregiver.exceptionBusy') },
                  { value: 'AVAILABLE', label: t('caregiver.exceptionExtra') },
                ]}
                value={field.value}
                onValueChange={field.onChange}
              />
            )}
          />
          <div className="flex flex-wrap gap-hc-sm">
            <HcTextField label={t('caregiver.fromTime')} type="time" {...exceptionForm.register('start')} />
            <HcTextField label={t('caregiver.toTime')} type="time" {...exceptionForm.register('end')} />
          </div>
          <p className="text-hc-caption text-hc-text-secondary">{t('caregiver.allDay')}</p>
          {invalidExceptionTime && (
            <p role="alert" className="text-hc-caption text-hc-danger">
              {t('caregiver.invalidTimeWindow')}
            </p>
          )}
          {exceptionMutation.isError && (
            <p role="alert" className="text-hc-caption text-hc-danger">
              {t('caregiver.availabilitySaveError')}
            </p>
          )}
          <HcPrimaryButton type="submit" disabled={exceptionMutation.isPending || invalidExceptionTime}>
            {t('caregiver.addException')}
          </HcPrimaryButton>
        </form>
        <div className="mt-hc-md flex flex-col gap-hc-sm">
          {exceptionsQuery.data?.map((exception) => (
            <p key={exception.id} className="text-hc-body text-hc-text-primary">
              {AppFormatters.date(exception.date)} ·{' '}
              {t(exception.type === 'BUSY' ? 'caregiver.exceptionBusy' : 'caregiver.exceptionExtra')} ·{' '}
              {exception.start ?? t('caregiver.allDay')}
              {exception.end ? ` – ${exception.end}` : ''}
            </p>
          ))}
        </div>
      </CaregiverPanel>
      <CaregiverPanel title={t('caregiver.scheduleTitle')}>
        <div className="mb-hc-md flex flex-wrap items-end gap-hc-sm">
          <HcDropdown
            label={t('caregiver.scheduleView')}
            options={[
              { value: 'day', label: t('caregiver.scheduleDay') },
              { value: 'week', label: t('caregiver.scheduleWeek') },
              { value: 'list', label: t('caregiver.scheduleList') },
            ]}
            value={view}
            onValueChange={(value) => setView(value as 'day' | 'week' | 'list')}
          />
          {view !== 'list' && (
            <HcTextField
              label={t('caregiver.scheduleDate')}
              type="date"
              value={selectedDate}
              onChange={(event) => setSelectedDate(event.target.value)}
            />
          )}
        </div>
        {visibleShifts.length === 0 ? (
          <HcEmptyState title={t('caregiver.empty')} />
        ) : (
          visibleShifts.map((shift) => (
            <article
              key={shift.id}
              className="flex flex-wrap items-center justify-between gap-hc-sm border-b border-hc-border py-hc-sm"
            >
              <div className="flex min-w-0 flex-col gap-hc-xs">
                <span className="text-hc-subtitle text-hc-text-primary">
                  {serviceNamesQuery.data?.get(shift.careServiceId ?? '') ??
                    shift.serviceCode ??
                    t('caregiver.unknownService')}
                </span>
                <span className="text-hc-caption text-hc-text-secondary">
                  {AppFormatters.dateTime(shift.startAt)} – {AppFormatters.time(shift.endAt)} ·{' '}
                  {shift.wardName ?? shift.wardCode ?? ''}
                </span>
              </div>
              <HcStatusBadge label={shift.status} tone={shift.status === 'ASSIGNED' ? 'success' : 'warning'} />
              <HcSecondaryButton type="button" onClick={() => setSelectedShiftId(shift.id)}>
                {t('caregiver.scheduleDetails')}
              </HcSecondaryButton>
            </article>
          ))
        )}
      </CaregiverPanel>
      {selectedShiftId && (
        <CaregiverPanel title={t('caregiver.scheduleDetails')}>
          {detailQuery.isPending && <HcLoading lines={2} />}
          {detailQuery.isError && <HcErrorState onRetry={() => void detailQuery.refetch()} />}
          {detailQuery.data && (
            <div className="flex flex-col gap-hc-sm text-hc-body">
              <p>
                {serviceNamesQuery.data?.get(detailQuery.data.careServiceId ?? '') ??
                  detailQuery.data.serviceCode ??
                  t('caregiver.unknownService')}{' '}
                · {AppFormatters.dateTime(detailQuery.data.startAt)}
              </p>
              <p>{detailQuery.data.locationSnapshot}</p>
              <p>{detailQuery.data.notes}</p>
              {recipientQuery.data && (
                <>
                  <p>
                    {t('caregiver.allergies')}: {recipientQuery.data.healthProfile?.allergies || '—'}
                  </p>
                  <p>
                    {t('caregiver.risks')}: {recipientQuery.data.healthProfile?.riskFlags?.join(', ') || '—'}
                  </p>
                  <p>
                    {t('caregiver.entranceNotes')}: {recipientQuery.data.addresses?.[0]?.entranceNotes || '—'}
                  </p>
                </>
              )}
              {carePlanQuery.data && (
                <section aria-label={t('caregiver.carePlan')}>
                  <p>
                    {t('caregiver.carePlan')}: {carePlanQuery.data.status} ·{' '}
                    {t('caregiver.carePlanVersion', { version: carePlanQuery.data.planVersion })}
                  </p>
                  <ul className="list-disc pl-hc-lg">
                    {carePlanQuery.data.tasks?.map((task) => (
                      <li key={task.id}>
                        {task.scheduledTime} · {task.name}
                        {task.instructions && <p>{task.instructions}</p>}
                      </li>
                    ))}
                  </ul>
                </section>
              )}
              {(recipientQuery.isError || carePlanQuery.isError) && (
                <p role="status">{t('caregiver.schedulePrivateUnavailable')}</p>
              )}
              {detailQuery.data.locationSnapshot && (
                <a
                  href={`https://www.google.com/maps/search/?api=1&query=${encodeURIComponent(detailQuery.data.locationSnapshot)}`}
                  target="_blank"
                  rel="noopener noreferrer"
                >
                  {t('caregiver.openDirections')}
                </a>
              )}
              {detailQuery.data.status === 'ASSIGNED' &&
                (() => {
                  const hoursBefore = (Date.parse(detailQuery.data.startAt) - currentTime) / 3_600_000;
                  if (hoursBefore < 2) return <p role="status">{t('caregiver.cancellationCallDispatch')}</p>;
                  return (
                    <form
                      className="flex flex-col gap-hc-sm"
                      onSubmit={(event) => {
                        event.preventDefault();
                        if (cancellationReason.trim() && (!forceMajeure || cancellationEvidence)) {
                          cancellationMutation.mutate(detailQuery.data.id);
                        }
                      }}
                    >
                      <p>{t(hoursBefore < 24 ? 'caregiver.cancellationPenalty' : 'caregiver.cancellationNoPenalty')}</p>
                      <HcTextField
                        label={t('caregiver.cancellationReason')}
                        required
                        multiline
                        value={cancellationReason}
                        onChange={(event) => setCancellationReason(event.target.value)}
                      />
                      <HcCheckbox
                        label={t('caregiver.cancellationForceMajeure')}
                        checked={forceMajeure}
                        onCheckedChange={setForceMajeure}
                      />
                      {forceMajeure && (
                        <HcTextField
                          label={t('caregiver.cancellationEvidence')}
                          type="file"
                          required
                          accept=".pdf,.png,.jpg,.jpeg"
                          onChange={(event) => setCancellationEvidence(event.target.files?.[0] ?? null)}
                        />
                      )}
                      {cancellationMutation.isError && <p role="alert">{t('caregiver.cancellationFailed')}</p>}
                      <HcPrimaryButton
                        type="submit"
                        disabled={
                          cancellationMutation.isPending ||
                          !cancellationReason.trim() ||
                          (forceMajeure && !cancellationEvidence)
                        }
                      >
                        {t('caregiver.cancelAssignedShift')}
                      </HcPrimaryButton>
                    </form>
                  );
                })()}
            </div>
          )}
        </CaregiverPanel>
      )}
    </CaregiverPageFrame>
  );
}
