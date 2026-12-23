// WF-N-01 Đăng ký hồ sơ nhân viên
import { useEffect } from 'react';
import { zodResolver } from '@hookform/resolvers/zod';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useFieldArray, useForm, useWatch } from 'react-hook-form';
import { useTranslation } from 'react-i18next';
import { z } from 'zod';
import { caregiverApi, type CaregiverProfile } from '@/features/caregiver-profile/api/caregiverApi';
import { ApiError } from '@/shared/api/apiClient';
import { CaregiverPageFrame, CaregiverPanel } from '@/features/caregiver-profile/components/CaregiverPageFrame';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcSecondaryButton } from '@/shared/ui/buttons/HcSecondaryButton';
import { HcDropdown } from '@/shared/ui/inputs/HcDropdown';
import { HcTextField } from '@/shared/ui/inputs/HcTextField';
import { HcErrorState } from '@/shared/ui/states/HcErrorState';
import { HcLoading } from '@/shared/ui/states/HcLoading';
import { HcSnackbar } from '@/shared/ui/navigation/HcSnackbar';

const schema = z.object({
  fullName: z.string().trim().min(2),
  dateOfBirth: z.string().min(1),
  caregiverType: z.enum(['CAREGIVER', 'NURSE_MEDICAL']),
  title: z.string(),
  skills: z.string(),
  languages: z.string(),
  workHistory: z.array(
    z.object({
      organization: z.string(),
      department: z.string(),
      position: z.string(),
      fromDate: z.string(),
      toDate: z.string(),
      referenceOneName: z.string(),
      referenceOnePhone: z.string(),
      referenceOneTitle: z.string(),
      referenceTwoName: z.string(),
      referenceTwoPhone: z.string(),
      referenceTwoTitle: z.string(),
    }),
  ),
});
type FormData = z.infer<typeof schema>;

export function CaregiverOnboardingPage() {
  const { t } = useTranslation();
  const queryClient = useQueryClient();
  const profile = useQuery({
    queryKey: ['caregiver', 'profile'],
    queryFn: async () => {
      try {
        return await caregiverApi.get<CaregiverProfile>('/api/v1/caregivers/me/profile');
      } catch (error) {
        if (error instanceof ApiError && error.status === 404) return null;
        throw error;
      }
    },
  });
  const mutation = useMutation({
    mutationFn: (value: FormData) =>
      caregiverApi.put<CaregiverProfile>('/api/v1/caregivers/me/profile', {
        fullName: value.fullName,
        dateOfBirth: value.dateOfBirth,
        caregiverType: value.caregiverType,
        title: value.title || undefined,
        skills: value.skills
          .split(',')
          .map((skill) => skill.trim())
          .filter(Boolean),
        languages: value.languages
          .split(',')
          .map((language) => language.trim())
          .filter(Boolean),
        workHistory: value.workHistory
          .filter((item) => item.organization.trim() && item.fromDate)
          .map((item) => ({
            ...item,
            toDate: item.toDate || undefined,
            department: item.department || undefined,
            position: item.position || undefined,
          })),
      }),
    onSuccess: async () => queryClient.invalidateQueries({ queryKey: ['caregiver', 'profile'] }),
  });
  const form = useForm<FormData>({
    resolver: zodResolver(schema),
    defaultValues: {
      fullName: '',
      dateOfBirth: '',
      caregiverType: 'CAREGIVER',
      title: '',
      skills: '',
      languages: '',
      workHistory: [
        {
          organization: '',
          department: '',
          position: '',
          fromDate: '',
          toDate: '',
          referenceOneName: '',
          referenceOnePhone: '',
          referenceOneTitle: '',
          referenceTwoName: '',
          referenceTwoPhone: '',
          referenceTwoTitle: '',
        },
      ],
    },
  });
  const caregiverType = useWatch({ control: form.control, name: 'caregiverType' });
  const history = useFieldArray({ control: form.control, name: 'workHistory' });
  useEffect(() => {
    if (profile.data) {
      form.reset({
        fullName: profile.data.fullName,
        dateOfBirth: profile.data.dateOfBirth,
        caregiverType: profile.data.caregiverType === 'NURSE_MEDICAL' ? 'NURSE_MEDICAL' : 'CAREGIVER',
        title: profile.data.title ?? '',
        skills: profile.data.skills.join(', '),
        languages: (profile.data.languages ?? []).join(', '),
        workHistory: profile.data.workHistory?.length
          ? profile.data.workHistory.map((item) => ({
              organization: item.organization,
              department: item.department ?? '',
              position: item.position ?? '',
              fromDate: item.fromDate,
              toDate: item.toDate ?? '',
              referenceOneName: item.referenceOneName ?? '',
              referenceOnePhone: item.referenceOnePhone ?? '',
              referenceOneTitle: item.referenceOneTitle ?? '',
              referenceTwoName: item.referenceTwoName ?? '',
              referenceTwoPhone: item.referenceTwoPhone ?? '',
              referenceTwoTitle: item.referenceTwoTitle ?? '',
            }))
          : [
              {
                organization: '',
                department: '',
                position: '',
                fromDate: '',
                toDate: '',
                referenceOneName: '',
                referenceOnePhone: '',
                referenceOneTitle: '',
                referenceTwoName: '',
                referenceTwoPhone: '',
                referenceTwoTitle: '',
              },
            ],
      });
    } else if (profile.data === null) {
      form.reset({
        fullName: '',
        dateOfBirth: '',
        caregiverType: 'CAREGIVER',
        title: '',
        skills: '',
        languages: '',
        workHistory: [
          {
            organization: '',
            department: '',
            position: '',
            fromDate: '',
            toDate: '',
            referenceOneName: '',
            referenceOnePhone: '',
            referenceOneTitle: '',
            referenceTwoName: '',
            referenceTwoPhone: '',
            referenceTwoTitle: '',
          },
        ],
      });
    }
  }, [profile.data, form]);

  if (profile.isPending) return <HcLoading lines={5} />;
  if (profile.isError) return <HcErrorState onRetry={() => void profile.refetch()} />;

  return (
    <CaregiverPageFrame title={t('caregiver.onboardingTitle')} subtitle={t('caregiver.onboardingHint')}>
      <CaregiverPanel title={t('caregiver.onboardingTitle')}>
        <form className="grid gap-hc-md md:grid-cols-2" onSubmit={form.handleSubmit((value) => mutation.mutate(value))}>
          <HcTextField label={t('caregiver.fullName')} required {...form.register('fullName')} />
          <HcTextField label={t('caregiver.dateOfBirth')} type="date" required {...form.register('dateOfBirth')} />
          <HcDropdown
            label={t('caregiver.caregiverType')}
            required
            value={caregiverType}
            onValueChange={(value) => form.setValue('caregiverType', value as FormData['caregiverType'])}
            options={[
              { value: 'CAREGIVER', label: t('caregiver.caregiverTypeGeneral') },
              { value: 'NURSE_MEDICAL', label: t('caregiver.caregiverTypeMedical') },
            ]}
          />
          <HcTextField label={t('caregiver.title')} {...form.register('title')} />
          <HcTextField
            label={t('caregiver.languages')}
            hint={t('caregiver.languagesHint')}
            {...form.register('languages')}
          />
          <div className="md:col-span-2">
            <HcTextField label={t('caregiver.skills')} hint={t('caregiver.skillsHint')} {...form.register('skills')} />
          </div>
          <div className="flex flex-col gap-hc-md md:col-span-2">
            <h3 className="m-0 text-hc-subtitle text-hc-text-primary">{t('caregiver.workHistory')}</h3>
            {history.fields.map((field, index) => (
              <section
                key={field.id}
                className="grid gap-hc-md rounded-hc-sm border border-hc-border p-hc-md md:grid-cols-2"
              >
                <HcTextField
                  label={t('caregiver.organization')}
                  {...form.register(`workHistory.${index}.organization`)}
                />
                <HcTextField label={t('caregiver.department')} {...form.register(`workHistory.${index}.department`)} />
                <HcTextField label={t('caregiver.position')} {...form.register(`workHistory.${index}.position`)} />
                <HcTextField
                  label={t('caregiver.fromDate')}
                  type="date"
                  {...form.register(`workHistory.${index}.fromDate`)}
                />
                <HcTextField
                  label={t('caregiver.toDate')}
                  type="date"
                  {...form.register(`workHistory.${index}.toDate`)}
                />
                <HcTextField
                  label={t('caregiver.referenceOne')}
                  {...form.register(`workHistory.${index}.referenceOneName`)}
                />
                <HcTextField
                  label={t('caregiver.referenceOnePhone')}
                  type="tel"
                  {...form.register(`workHistory.${index}.referenceOnePhone`)}
                />
                <HcTextField
                  label={t('caregiver.referenceOneTitle')}
                  {...form.register(`workHistory.${index}.referenceOneTitle`)}
                />
                <HcTextField
                  label={t('caregiver.referenceTwo')}
                  {...form.register(`workHistory.${index}.referenceTwoName`)}
                />
                <HcTextField
                  label={t('caregiver.referenceTwoPhone')}
                  type="tel"
                  {...form.register(`workHistory.${index}.referenceTwoPhone`)}
                />
                <HcTextField
                  label={t('caregiver.referenceTwoTitle')}
                  {...form.register(`workHistory.${index}.referenceTwoTitle`)}
                />
                {history.fields.length > 1 && (
                  <div className="md:col-span-2">
                    <HcSecondaryButton onClick={() => history.remove(index)}>
                      {t('caregiver.removeWorkHistory')}
                    </HcSecondaryButton>
                  </div>
                )}
              </section>
            ))}
            <div>
              <HcSecondaryButton
                onClick={() =>
                  history.append({
                    organization: '',
                    department: '',
                    position: '',
                    fromDate: '',
                    toDate: '',
                    referenceOneName: '',
                    referenceOnePhone: '',
                    referenceOneTitle: '',
                    referenceTwoName: '',
                    referenceTwoPhone: '',
                    referenceTwoTitle: '',
                  })
                }
              >
                {t('caregiver.addWorkHistory')}
              </HcSecondaryButton>
            </div>
          </div>
          <div className="md:col-span-2">
            <HcPrimaryButton type="submit" loading={mutation.isPending}>
              {t('caregiver.saveProfile')}
            </HcPrimaryButton>
          </div>
        </form>
      </CaregiverPanel>
      <HcSnackbar open={mutation.isSuccess} message={t('caregiver.saved')} tone="success" />
    </CaregiverPageFrame>
  );
}
