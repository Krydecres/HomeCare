// WF-N-02 Giấy tờ xác minh
import { useState } from 'react';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { useTranslation } from 'react-i18next';
import { caregiverApi } from '@/features/caregiver-profile/api/caregiverApi';
import { CaregiverPageFrame, CaregiverPanel } from '@/features/caregiver-profile/components/CaregiverPageFrame';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcDropdown } from '@/shared/ui/inputs/HcDropdown';
import { HcFileUpload, type HcUploadedFile } from '@/shared/ui/inputs/HcFileUpload';
import { HcTextField } from '@/shared/ui/inputs/HcTextField';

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
  const mutation = useMutation({
    mutationFn: async () => {
      const body = new FormData();
      body.set('docType', docType);
      if (number) body.set('documentNumber', number);
      if (issuedAt) body.set('issuedAt', issuedAt);
      if (expiresAt) body.set('expiresAt', expiresAt);
      if (file) body.set('file', file);
      return caregiverApi.upload('/api/v1/caregivers/me/documents', body);
    },
    onSuccess: async () => {
      setFile(null);
      setNumber('');
      setIssuedAt('');
      setExpiresAt('');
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
          <div className="md:col-span-2">
            <HcFileUpload
              label={t('caregiver.documentFile')}
              accept=".pdf,.jpg,.jpeg,.png"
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
            <HcPrimaryButton disabled={!file} loading={mutation.isPending} onClick={() => mutation.mutate()}>
              {t('caregiver.documentUpload')}
            </HcPrimaryButton>
          </div>
        </div>
      </CaregiverPanel>
    </CaregiverPageFrame>
  );
}
