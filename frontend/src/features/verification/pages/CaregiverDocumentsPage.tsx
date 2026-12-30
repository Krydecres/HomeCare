// WF-N-02 Giấy tờ xác minh
import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useTranslation } from 'react-i18next';
import {
  caregiverApi,
  type CaregiverProfile,
  type VerificationStatus,
} from '@/features/caregiver-profile/api/caregiverApi';
import { useCareServices } from '@/features/catalog/api/useCatalog';
import { CaregiverPageFrame, CaregiverPanel } from '@/features/caregiver-profile/components/CaregiverPageFrame';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcDropdown } from '@/shared/ui/inputs/HcDropdown';
import { HcFileUpload, type HcUploadedFile } from '@/shared/ui/inputs/HcFileUpload';
import { HcTextField } from '@/shared/ui/inputs/HcTextField';
import { HcCheckbox } from '@/shared/ui/inputs/HcCheckbox';

const docTypes = [
  'IDENTITY_FRONT',
  'IDENTITY_BACK',
  'SELFIE',
  'PRACTICE_LICENSE',
  'DIPLOMA',
  'CRIMINAL_RECORD',
  'HEALTH_CERTIFICATE',
  'CERTIFICATE',
  'EXPERIENCE_PROOF',
] as const;

export function CaregiverDocumentsPage() {
  const { t } = useTranslation();
  const queryClient = useQueryClient();
  const [docType, setDocType] = useState<(typeof docTypes)[number]>('IDENTITY_FRONT');
  const [number, setNumber] = useState('');
  const [issuedAt, setIssuedAt] = useState('');
  const [expiresAt, setExpiresAt] = useState('');
  const [file, setFile] = useState<File | null>(null);
  const [backFile, setBackFile] = useState<File | null>(null);
  const [issuingAuthority, setIssuingAuthority] = useState('');
  const [scopeServiceCodes, setScopeServiceCodes] = useState<string[]>([]);
  const [degreeSchool, setDegreeSchool] = useState('');
  const [degreeMajor, setDegreeMajor] = useState('');
  const [graduationYear, setGraduationYear] = useState('');
  const [identityNumber, setIdentityNumber] = useState('');
  const profile = useQuery({
    queryKey: ['caregiver', 'profile'],
    queryFn: () => caregiverApi.get<CaregiverProfile>('/api/v1/caregivers/me/profile'),
  });
  const verification = useQuery({
    queryKey: ['caregiver', 'verification'],
    queryFn: () => caregiverApi.get<VerificationStatus>('/api/v1/caregivers/me/verification'),
  });
  const services = useCareServices();
  const ekycMutation = useMutation({
    mutationFn: () => {
      const documents = verification.data?.documents ?? [];
      const latest = (type: string) =>
        documents
          .filter((document) => document.docType === type && !['REJECTED', 'EXPIRED'].includes(document.status))
          .at(-1)?.id;
      return caregiverApi.post<{ result: string; nextStep: string }>('/api/v1/caregivers/me/ekyc', {
        frontDocumentId: latest('IDENTITY_FRONT'),
        backDocumentId: latest('IDENTITY_BACK'),
        selfieDocumentId: latest('SELFIE'),
        identityNumber,
        fullName: profile.data?.fullName,
        dateOfBirth: profile.data?.dateOfBirth,
      });
    },
    onSuccess: async () => queryClient.invalidateQueries({ queryKey: ['caregiver', 'verification'] }),
  });
  const mutation = useMutation({
    mutationFn: async () => {
      const body = new FormData();
      body.set('docType', docType);
      if (number) body.set('documentNumber', number);
      if (issuedAt) body.set('issuedAt', issuedAt);
      if (expiresAt) body.set('expiresAt', expiresAt);
      if (file) body.set('file', file);
      if (docType === 'PRACTICE_LICENSE') {
        body.set('issuingAuthority', issuingAuthority);
        scopeServiceCodes.forEach((code) => body.append('scopeServiceCodes', code));
        if (backFile) body.set('backFile', backFile);
      }
      if (docType === 'DIPLOMA') {
        body.set('degreeSchool', degreeSchool);
        body.set('degreeMajor', degreeMajor);
        body.set('graduationYear', graduationYear);
      }
      return caregiverApi.upload('/api/v1/caregivers/me/documents', body);
    },
    onSuccess: async () => {
      setFile(null);
      setNumber('');
      setIssuedAt('');
      setExpiresAt('');
      setBackFile(null);
      await queryClient.invalidateQueries({ queryKey: ['caregiver', 'verification'] });
    },
  });
  const uploaded: HcUploadedFile[] = file ? [{ name: file.name, sizeBytes: file.size }] : [];

  return (
    <CaregiverPageFrame title={t('caregiver.documentsTitle')} subtitle={t('caregiver.documentsUploadHint')}>
      <CaregiverPanel title={t('caregiver.documentsTitle')}>
        <div className="grid gap-hc-md md:grid-cols-2">
          <HcDropdown
            label={t('caregiver.documentType')}
            value={docType}
            onValueChange={(value) => setDocType(value as (typeof docTypes)[number])}
            options={docTypes.map((value) => ({ value, label: t(`caregiver.documentTypes.${value}`) }))}
          />
          <HcTextField
            label={t('caregiver.documentNumber')}
            value={number}
            onChange={(event) => setNumber(event.target.value)}
          />
          <HcTextField
            label={t('caregiver.issuedAt')}
            type="date"
            value={issuedAt}
            onChange={(event) => setIssuedAt(event.target.value)}
          />
          <HcTextField
            label={t('caregiver.expiresAt')}
            type="date"
            value={expiresAt}
            onChange={(event) => setExpiresAt(event.target.value)}
          />
          {docType === 'PRACTICE_LICENSE' && (
            <>
              <HcTextField
                label={t('caregiver.licenseIssuingAuthority')}
                value={issuingAuthority}
                onChange={(event) => setIssuingAuthority(event.target.value)}
              />
              <div className="flex flex-col gap-hc-xs md:col-span-2">
                <p className="m-0 text-hc-body">{t('caregiver.licenseScopeServices')}</p>
                {services.data
                  ?.filter((service) => service.requiresMedical)
                  .map((service) => (
                    <HcCheckbox
                      key={service.id}
                      label={`${service.name} (${service.code})`}
                      checked={scopeServiceCodes.includes(service.code)}
                      onCheckedChange={(checked) =>
                        setScopeServiceCodes((current) =>
                          checked ? [...current, service.code] : current.filter((code) => code !== service.code),
                        )
                      }
                    />
                  ))}
                {services.isError && <p role="alert">{t('caregiver.licenseScopeLoadError')}</p>}
              </div>
              <div className="md:col-span-2">
                <HcFileUpload
                  label={t('caregiver.licenseBackFile')}
                  accept=".jpg,.jpeg,.png"
                  files={backFile ? [{ name: backFile.name, sizeBytes: backFile.size }] : []}
                  maxSizeMb={10}
                  onFilesAdd={(files) => setBackFile(files[0] ?? null)}
                  onFileRemove={() => setBackFile(null)}
                  required
                />
              </div>
            </>
          )}
          {docType === 'DIPLOMA' && (
            <>
              <HcTextField
                label={t('caregiver.degreeSchool')}
                value={degreeSchool}
                onChange={(event) => setDegreeSchool(event.target.value)}
              />
              <HcTextField
                label={t('caregiver.degreeMajor')}
                value={degreeMajor}
                onChange={(event) => setDegreeMajor(event.target.value)}
              />
              <HcTextField
                label={t('caregiver.graduationYear')}
                type="number"
                value={graduationYear}
                onChange={(event) => setGraduationYear(event.target.value)}
              />
            </>
          )}
          <div className="md:col-span-2">
            <HcFileUpload
              label={t('caregiver.documentFile')}
              accept={
                ['PRACTICE_LICENSE', 'IDENTITY_FRONT', 'IDENTITY_BACK', 'SELFIE'].includes(docType)
                  ? '.jpg,.jpeg,.png'
                  : '.pdf,.jpg,.jpeg,.png'
              }
              files={uploaded}
              maxSizeMb={10}
              onFilesAdd={(files) => setFile(files[0] ?? null)}
              onFileRemove={() => setFile(null)}
              required
            />
          </div>
          {mutation.isError && (
            <p role="alert" className="m-0 text-hc-body text-hc-danger md:col-span-2">
              {t('caregiver.documentUploadError')}
            </p>
          )}
          {mutation.isSuccess && (
            <p role="status" className="m-0 text-hc-body text-hc-success md:col-span-2">
              {t('caregiver.documentUploaded')}
            </p>
          )}
          <div className="md:col-span-2">
            <HcPrimaryButton
              disabled={
                !file ||
                mutation.isPending ||
                (['IDENTITY_FRONT', 'IDENTITY_BACK'].includes(docType) && !/^\d{12}$/.test(number)) ||
                (docType === 'PRACTICE_LICENSE' &&
                  (!backFile ||
                    !number ||
                    !issuedAt ||
                    !expiresAt ||
                    !issuingAuthority ||
                    scopeServiceCodes.length === 0 ||
                    services.isError)) ||
                (docType === 'DIPLOMA' && (!degreeSchool || !degreeMajor || !graduationYear))
              }
              loading={mutation.isPending}
              onClick={() => mutation.mutate()}
            >
              {t('caregiver.documentUpload')}
            </HcPrimaryButton>
          </div>
        </div>
      </CaregiverPanel>
      <CaregiverPanel title={t('caregiver.ekycTitle')}>
        <div className="flex flex-col gap-hc-md">
          <p className="m-0 text-hc-body">{t('caregiver.ekycHint')}</p>
          <HcTextField
            label={t('caregiver.ekycIdentityNumber')}
            value={identityNumber}
            onChange={(event) => setIdentityNumber(event.target.value.replace(/\D/g, '').slice(0, 12))}
          />
          <HcPrimaryButton
            disabled={
              identityNumber.length !== 12 ||
              !profile.data ||
              !['IDENTITY_FRONT', 'IDENTITY_BACK', 'SELFIE'].every((type) =>
                verification.data?.documents.some(
                  (document) => document.docType === type && !['REJECTED', 'EXPIRED'].includes(document.status),
                ),
              ) ||
              ekycMutation.isPending
            }
            loading={ekycMutation.isPending}
            onClick={() => ekycMutation.mutate()}
          >
            {t('caregiver.ekycSubmit')}
          </HcPrimaryButton>
          {ekycMutation.isSuccess && (
            <p role="status" className="m-0 text-hc-body">
              {ekycMutation.data.nextStep === 'CORRECT_PROFILE'
                ? t('caregiver.ekycCorrectProfile')
                : t('caregiver.ekycManualReview')}
            </p>
          )}
          {ekycMutation.isError && <p role="alert">{t('caregiver.ekycError')}</p>}
        </div>
      </CaregiverPanel>
    </CaregiverPageFrame>
  );
}
