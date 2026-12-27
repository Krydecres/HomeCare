// WF-N-01 Đăng ký hồ sơ nhân viên
import { useEffect, useState } from 'react';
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
import { HcCheckbox } from '@/shared/ui/inputs/HcCheckbox';
import { HcFileUpload, type HcUploadedFile } from '@/shared/ui/inputs/HcFileUpload';
import { HcTextField } from '@/shared/ui/inputs/HcTextField';
import { HcErrorState } from '@/shared/ui/states/HcErrorState';
import { HcLoading } from '@/shared/ui/states/HcLoading';
import { HcSnackbar } from '@/shared/ui/navigation/HcSnackbar';

const schema = z.object({
  fullName: z.string().trim().min(2),
  dateOfBirth: z.string().min(1),
  caregiverType: z.enum(['CAREGIVER', 'NURSE_MEDICAL']),
  gender: z.string(),
  title: z.string(),
  skills: z.array(z.string()),
  languages: z.string(),
  workHistory: z.array(
    z.object({
      id: z.string().optional(),
      organization: z.string(),
      department: z.string(),
      position: z.string(),
      fromDate: z.string(),
      toDate: z.string(),
      referenceOneName: z.string(),
      referenceOnePhone: z.string(),
      referenceOneTitle: z.string(),
      referenceOneRelation: z.string(),
      referenceTwoName: z.string(),
      referenceTwoPhone: z.string(),
      referenceTwoTitle: z.string(),
      referenceTwoRelation: z.string(),
    }),
  ),
});
type FormData = z.infer<typeof schema>;
type SkillOption = { skillCode: string; name: string; requiresMedical: boolean };

function reportedExperienceYears(items: FormData['workHistory']): string {
  const currentMonth = new Date().getFullYear() * 12 + new Date().getMonth();
  const ranges = items
    .filter((item) => item.organization.trim() && /^\d{4}-\d{2}-\d{2}$/.test(item.fromDate))
    .map((item) => {
      const fromYear = Number(item.fromDate.slice(0, 4));
      const fromMonth = Number(item.fromDate.slice(5, 7));
      const toYear = item.toDate ? Number(item.toDate.slice(0, 4)) : 0;
      const toMonth = item.toDate ? Number(item.toDate.slice(5, 7)) : 0;
      return {
        start: fromYear * 12 + fromMonth - 1,
        end: item.toDate ? Math.min(toYear * 12 + toMonth - 1, currentMonth) : currentMonth,
      };
    })
    .filter((range) => range.start <= range.end)
    .sort((left, right) => left.start - right.start);
  let months = 0;
  let coveredThrough = -1;
  for (const range of ranges) {
    months += Math.max(0, range.end - Math.max(range.start, coveredThrough + 1) + 1);
    coveredThrough = Math.max(coveredThrough, range.end);
  }
  return new Intl.NumberFormat('vi-VN', { minimumFractionDigits: 1, maximumFractionDigits: 1 }).format(months / 12);
}

export function CaregiverOnboardingPage() {
  const { t } = useTranslation();
  const queryClient = useQueryClient();
  const [step, setStep] = useState(0);
  const [portraitFile, setPortraitFile] = useState<File | null>(null);
  const [workEvidenceFiles, setWorkEvidenceFiles] = useState<Record<string, File>>({});
  const [workEvidenceTypes, setWorkEvidenceTypes] = useState<Record<string, string>>({});
  const skillCatalog = useQuery({
    queryKey: ['catalog', 'skills'],
    queryFn: () => caregiverApi.get<SkillOption[]>('/api/v1/services/skills'),
  });
  const profile = useQuery({
    queryKey: ['caregiver', 'profile'],
    queryFn: async () => {
      try {
        return (await caregiverApi.get<CaregiverProfile>('/api/v1/caregivers/me/profile')) ?? null;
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
        gender: value.gender || undefined,
        title: value.title || undefined,
        skills: value.skills,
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
  const portraitMutation = useMutation({
    mutationFn: (file: File) => {
      const body = new FormData();
      body.set('docType', 'SELFIE');
      body.set('file', file);
      return caregiverApi.upload('/api/v1/caregivers/me/documents', body);
    },
    onSuccess: async () => {
      setPortraitFile(null);
      await queryClient.invalidateQueries({ queryKey: ['caregiver', 'profile'] });
    },
  });
  const workEvidenceMutation = useMutation({
    mutationFn: ({ historyId, file, evidenceType }: { historyId: string; file: File; evidenceType: string }) => {
      const body = new FormData();
      body.set('evidenceType', evidenceType);
      body.set('file', file);
      return caregiverApi.upload(`/api/v1/caregivers/me/work-histories/${historyId}/evidence`, body);
    },
    onSuccess: async (_, { historyId }) => {
      setWorkEvidenceFiles((files) => {
        const next = { ...files };
        delete next[historyId];
        return next;
      });
      await queryClient.invalidateQueries({ queryKey: ['caregiver', 'profile'] });
    },
  });
  const form = useForm<FormData>({
    resolver: zodResolver(schema),
    defaultValues: {
      fullName: '',
      dateOfBirth: '',
      caregiverType: 'CAREGIVER',
      gender: '',
      title: '',
      skills: [],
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
          referenceOneRelation: '',
          referenceTwoName: '',
          referenceTwoPhone: '',
          referenceTwoTitle: '',
          referenceTwoRelation: '',
        },
      ],
    },
  });
  const caregiverType = useWatch({ control: form.control, name: 'caregiverType' });
  const gender = useWatch({ control: form.control, name: 'gender' });
  const selectedSkills = useWatch({ control: form.control, name: 'skills' });
  const workHistory = useWatch({ control: form.control, name: 'workHistory' });
  const history = useFieldArray({ control: form.control, name: 'workHistory' });
  useEffect(() => {
    if (profile.data) {
      form.reset({
        fullName: profile.data.fullName,
        dateOfBirth: profile.data.dateOfBirth,
        caregiverType: profile.data.caregiverType === 'NURSE_MEDICAL' ? 'NURSE_MEDICAL' : 'CAREGIVER',
        gender: profile.data.gender ?? '',
        title: profile.data.title ?? '',
        skills: profile.data.skills,
        languages: (profile.data.languages ?? []).join(', '),
        workHistory: profile.data.workHistory?.some((item) => item.status !== 'VERIFIED')
          ? profile.data.workHistory
              .filter((item) => item.status !== 'VERIFIED')
              .map((item) => ({
                id: item.id,
                organization: item.organization,
                department: item.department ?? '',
                position: item.position ?? '',
                fromDate: item.fromDate,
                toDate: item.toDate ?? '',
                referenceOneName: item.referenceOneName ?? '',
                referenceOnePhone: item.referenceOnePhone ?? '',
                referenceOneTitle: item.referenceOneTitle ?? '',
                referenceOneRelation: item.referenceOneRelation ?? '',
                referenceTwoName: item.referenceTwoName ?? '',
                referenceTwoPhone: item.referenceTwoPhone ?? '',
                referenceTwoTitle: item.referenceTwoTitle ?? '',
                referenceTwoRelation: item.referenceTwoRelation ?? '',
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
                referenceOneRelation: '',
                referenceTwoName: '',
                referenceTwoPhone: '',
                referenceTwoTitle: '',
                referenceTwoRelation: '',
              },
            ],
      });
    } else if (profile.data === null) {
      form.reset({
        fullName: '',
        dateOfBirth: '',
        caregiverType: 'CAREGIVER',
        gender: '',
        title: '',
        skills: [],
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
            referenceOneRelation: '',
            referenceTwoName: '',
            referenceTwoPhone: '',
            referenceTwoTitle: '',
            referenceTwoRelation: '',
          },
        ],
      });
    }
  }, [profile.data, form]);

  if (profile.isPending) return <HcLoading lines={5} />;
  if (profile.isError) return <HcErrorState onRetry={() => void profile.refetch()} />;

  async function saveStep(value: FormData) {
    await mutation.mutateAsync(value);
    if (step === 2 && portraitFile) await portraitMutation.mutateAsync(portraitFile);
    if (step < 2) setStep((current) => current + 1);
  }

  const portraitFiles: HcUploadedFile[] = portraitFile
    ? [{ name: portraitFile.name, sizeBytes: portraitFile.size }]
    : [];

  return (
    <CaregiverPageFrame title={t('caregiver.onboardingTitle')} subtitle={t('caregiver.onboardingHint')}>
      <CaregiverPanel title={t('caregiver.onboardingTitle')}>
        <p className="m-0 text-hc-caption text-hc-text-secondary">
          {t('caregiver.profileWizardStep', { step: step + 1 })}
        </p>
        <form className="grid gap-hc-md md:grid-cols-2" onSubmit={form.handleSubmit((value) => void saveStep(value))}>
          {step === 0 && (
            <>
              <HcTextField label={t('caregiver.fullName')} required {...form.register('fullName')} />
              <HcTextField label={t('caregiver.dateOfBirth')} type="date" required {...form.register('dateOfBirth')} />
              <HcDropdown
                label={t('caregiver.gender')}
                value={gender}
                onValueChange={(value) => form.setValue('gender', value)}
                options={[
                  { value: 'MALE', label: t('caregiver.genderMale') },
                  { value: 'FEMALE', label: t('caregiver.genderFemale') },
                  { value: 'OTHER', label: t('caregiver.genderOther') },
                ]}
              />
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
            </>
          )}
          {step === 2 && (
            <>
              <HcTextField
                label={t('caregiver.languages')}
                hint={t('caregiver.languagesHint')}
                {...form.register('languages')}
              />
              <div className="flex flex-col gap-hc-sm md:col-span-2">
                <h3 className="m-0 text-hc-subtitle">{t('caregiver.skills')}</h3>
                {skillCatalog.isPending && <HcLoading lines={2} />}
                {skillCatalog.isError && <HcErrorState onRetry={() => void skillCatalog.refetch()} />}
                {skillCatalog.data
                  ?.filter((skill) => caregiverType === 'NURSE_MEDICAL' || !skill.requiresMedical)
                  .map((skill) => (
                    <HcCheckbox
                      key={skill.skillCode}
                      label={skill.name}
                      description={
                        profile.data?.skillSources?.[skill.skillCode] === 'SELF_REPORTED' ||
                        !profile.data?.skillSources?.[skill.skillCode]
                          ? t('caregiver.selfReportedSkill')
                          : t('caregiver.verifiedSkill')
                      }
                      checked={selectedSkills.includes(skill.skillCode)}
                      onCheckedChange={(checked) =>
                        form.setValue(
                          'skills',
                          checked
                            ? [...selectedSkills, skill.skillCode]
                            : selectedSkills.filter((code) => code !== skill.skillCode),
                        )
                      }
                    />
                  ))}
              </div>
              <div className="md:col-span-2">
                <HcFileUpload
                  label={t('caregiver.portraitUpload')}
                  accept=".jpg,.jpeg,.png"
                  files={portraitFiles}
                  maxSizeMb={10}
                  onFilesAdd={(files) => setPortraitFile(files[0] ?? null)}
                  onFileRemove={() => setPortraitFile(null)}
                />
                {profile.data?.portraitKey && !portraitFile && (
                  <p className="text-hc-caption text-hc-success">{t('caregiver.portraitSaved')}</p>
                )}
              </div>
            </>
          )}
          {step === 1 && (
            <div className="flex flex-col gap-hc-md md:col-span-2">
              <h3 className="m-0 text-hc-subtitle text-hc-text-primary">{t('caregiver.workHistory')}</h3>
              <p className="m-0 text-hc-body text-hc-text-secondary">
                {t('caregiver.reportedExperienceYears', { years: reportedExperienceYears(workHistory) })}
              </p>
              {profile.data?.workHistory
                ?.filter((item) => item.status === 'VERIFIED')
                .map((item) => (
                  <p key={item.organization + item.fromDate} className="m-0 text-hc-body text-hc-text-secondary">
                    {item.organization} · {item.fromDate} · {t('caregiver.verifiedSkill')}
                  </p>
                ))}
              {history.fields.map((field, index) => (
                <section
                  key={field.id}
                  className="grid gap-hc-md rounded-hc-sm border border-hc-border p-hc-md md:grid-cols-2"
                >
                  <p className="m-0 text-hc-caption text-hc-text-secondary md:col-span-2">
                    {t('caregiver.selfReportedSkill')}
                  </p>
                  <HcTextField
                    label={t('caregiver.organization')}
                    {...form.register(`workHistory.${index}.organization`)}
                  />
                  <HcTextField
                    label={t('caregiver.department')}
                    {...form.register(`workHistory.${index}.department`)}
                  />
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
                    label={t('caregiver.referenceRelation')}
                    {...form.register(`workHistory.${index}.referenceOneRelation`)}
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
                  <HcTextField
                    label={t('caregiver.referenceRelation')}
                    {...form.register(`workHistory.${index}.referenceTwoRelation`)}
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
                      referenceOneRelation: '',
                      referenceTwoName: '',
                      referenceTwoPhone: '',
                      referenceTwoTitle: '',
                      referenceTwoRelation: '',
                    })
                  }
                >
                  {t('caregiver.addWorkHistory')}
                </HcSecondaryButton>
              </div>
              {profile.data?.workHistory
                ?.filter((item) => item.status !== 'VERIFIED')
                .map((item) => (
                  <div key={item.id} className="flex flex-col gap-hc-sm border-b border-hc-border py-hc-sm">
                    <p className="m-0 text-hc-body">
                      {item.organization} · {item.fromDate}
                    </p>
                    <HcDropdown
                      label={t('caregiver.workEvidenceType')}
                      value={workEvidenceTypes[item.id] ?? 'EMPLOYMENT_CERTIFICATE'}
                      onValueChange={(value) => setWorkEvidenceTypes((types) => ({ ...types, [item.id]: value }))}
                      options={[
                        { value: 'EMPLOYMENT_CERTIFICATE', label: t('caregiver.employmentCertificate') },
                        { value: 'LABOR_CONTRACT', label: t('caregiver.laborContract') },
                        { value: 'SOCIAL_INSURANCE_BOOK', label: t('caregiver.socialInsuranceBook') },
                      ]}
                    />
                    <HcFileUpload
                      label={t('caregiver.workEvidenceUpload')}
                      accept=".pdf,.jpg,.jpeg,.png"
                      files={
                        workEvidenceFiles[item.id]
                          ? [
                              {
                                name: workEvidenceFiles[item.id]?.name ?? '',
                                sizeBytes: workEvidenceFiles[item.id]?.size ?? 0,
                              },
                            ]
                          : []
                      }
                      onFilesAdd={(files) => {
                        const file = files[0];
                        if (file) setWorkEvidenceFiles((current) => ({ ...current, [item.id]: file }));
                      }}
                      onFileRemove={() =>
                        setWorkEvidenceFiles((current) => {
                          const next = { ...current };
                          delete next[item.id];
                          return next;
                        })
                      }
                    />
                    {item.hasEvidence && (
                      <p className="m-0 text-hc-caption text-hc-success">{t('caregiver.workEvidenceSaved')}</p>
                    )}
                    <HcPrimaryButton
                      disabled={!workEvidenceFiles[item.id] || workEvidenceMutation.isPending}
                      loading={workEvidenceMutation.isPending}
                      onClick={() => {
                        const file = workEvidenceFiles[item.id];
                        if (file)
                          workEvidenceMutation.mutate({
                            historyId: item.id,
                            file,
                            evidenceType: workEvidenceTypes[item.id] ?? 'EMPLOYMENT_CERTIFICATE',
                          });
                      }}
                    >
                      {t('caregiver.workEvidenceSave')}
                    </HcPrimaryButton>
                  </div>
                ))}
            </div>
          )}
          <div className="flex gap-hc-sm md:col-span-2">
            {step > 0 && (
              <HcSecondaryButton onClick={() => setStep((current) => current - 1)}>
                {t('caregiver.profileWizardBack')}
              </HcSecondaryButton>
            )}
            <HcPrimaryButton
              type="submit"
              loading={mutation.isPending || portraitMutation.isPending}
              disabled={step === 2 && ((!profile.data?.portraitKey && !portraitFile) || skillCatalog.isError)}
            >
              {step < 2 ? t('caregiver.profileWizardSaveNext') : t('caregiver.saveProfile')}
            </HcPrimaryButton>
          </div>
          {(mutation.isError || portraitMutation.isError) && (
            <p role="alert" className="m-0 text-hc-body text-hc-danger md:col-span-2">
              {t('caregiver.profileSaveError')}
            </p>
          )}
        </form>
      </CaregiverPanel>
      <HcSnackbar
        open={step === 2 && mutation.isSuccess && !portraitMutation.isError}
        message={t('caregiver.saved')}
        tone="success"
      />
    </CaregiverPageFrame>
  );
}
