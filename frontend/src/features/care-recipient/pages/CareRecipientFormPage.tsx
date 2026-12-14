// WF-C-03 — CareRecipientFormPage (NM-0133): 6-tab care recipient profile editor (Basic info, Encrypted health profile, Home/Hospital address with map picker, Emergency contacts, Matching preferences, Electronic consent).
import { zodResolver } from '@hookform/resolvers/zod';
import { useState } from 'react';
import { useForm, useWatch } from 'react-hook-form';
import { useTranslation } from 'react-i18next';
import { useNavigate, useParams } from 'react-router';
import { z } from 'zod';
import {
  useCareRecipient,
  useCareRecipients,
  useCreateCareAddress,
  useCreateCareRecipient,
  useRecordRecipientConsent,
  useReplaceEmergencyContacts,
  useUpdateCareRecipient,
  useUpdateHealthProfile,
  useUpdateMatchingPreferences,
} from '@/features/care-recipient/api/useCareRecipients';
import { useHospitals, useServiceAreas } from '@/features/catalog/api/useCatalog';
import type { components } from '@/shared/api/schema';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcSecondaryButton } from '@/shared/ui/buttons/HcSecondaryButton';
import { HcSectionHeader } from '@/shared/ui/display/HcSectionHeader';
import { HcStatusBadge } from '@/shared/ui/display/HcStatusBadge';
import { AllergyAlert } from '@/shared/ui/domain/AllergyAlert';
import { HcMapPicker } from '@/shared/ui/domain/HcMapPicker';
import { HcCheckbox } from '@/shared/ui/inputs/HcCheckbox';
import { HcChip } from '@/shared/ui/inputs/HcChip';
import { HcDropdown } from '@/shared/ui/inputs/HcDropdown';
import { HcPhoneField } from '@/shared/ui/inputs/HcPhoneField';
import { HcSwitch } from '@/shared/ui/inputs/HcSwitch';
import { HcTextField } from '@/shared/ui/inputs/HcTextField';
import { HcPageHeader } from '@/shared/ui/navigation/HcPageHeader';
import { HcSnackbar } from '@/shared/ui/navigation/HcSnackbar';
import { HcTabs, type HcTabItem } from '@/shared/ui/navigation/HcTabs';
import { HcLoading } from '@/shared/ui/states/HcLoading';

type CareRecipientResponse = components['schemas']['CareRecipientResponse'];

const basicSchema = z.object({
  fullName: z.string().min(2, 'Nhập đầy đủ họ tên'),
  dateOfBirth: z.string().regex(/^\d{4}-\d{2}-\d{2}$/, 'Định dạng YYYY-MM-DD'),
  gender: z.enum(['MALE', 'FEMALE', 'OTHER']),
  relationship: z.string().min(1, 'Nhập mối quan hệ'),
  recipientType: z.enum(['ELDERLY', 'PATIENT', 'NEWBORN', 'POSTPARTUM_MOTHER']),
  mobilityLevel: z.enum(['SELF_SUFFICIENT', 'ASSISTED', 'BEDRIDDEN']),
  cognitiveStatus: z.enum(['ALERT', 'IMPAIRED', 'DEMENTIA']),
  livesAlone: z.boolean(),
  weightKg: z.string().optional(),
  heightCm: z.string().optional(),
  motherRecipientId: z.string().optional(),
});

type BasicFormValues = z.infer<typeof basicSchema>;

const MEDICAL_DEVICE_OPTIONS = [
  { code: 'OXYGEN', label: 'Thở oxy tại nhà' },
  { code: 'NG_TUBE', label: 'Ống thông dạ dày (sonde)' },
  { code: 'CATHETER', label: 'Ống thông tiểu' },
  { code: 'TRACHEOSTOMY', label: 'Mở khí quản' },
];

const RISK_FLAG_OPTIONS = [
  { code: 'FALL_RISK', label: 'Nguy cơ té ngã cao' },
  { code: 'CHOKING_RISK', label: 'Dễ sặc khi ăn uống' },
  { code: 'WANDERING', label: 'Hay đi lạc / quên đường' },
  { code: 'PRESSURE_ULCER', label: 'Nguy cơ loét tỳ đè' },
];

export function CareRecipientFormPage() {
  const { id } = useParams<{ id: string }>();
  const detailQuery = useCareRecipient(id);

  if (id && detailQuery.isPending) {
    return (
      <div className="mx-auto max-w-hc-content p-hc-lg">
        <HcLoading lines={6} />
      </div>
    );
  }

  return (
    <CareRecipientFormContent
      key={detailQuery.data?.id ?? id ?? 'new'}
      isEditing={Boolean(id)}
      initial={detailQuery.data}
    />
  );
}

function CareRecipientFormContent({
  isEditing,
  initial,
}: {
  isEditing: boolean;
  initial: CareRecipientResponse | undefined;
}) {
  const { t } = useTranslation();
  const navigate = useNavigate();

  const allRecipientsQuery = useCareRecipients();
  const serviceAreasQuery = useServiceAreas();
  const hospitalsQuery = useHospitals();

  const [activeRecipientId, setActiveRecipientId] = useState<string>(initial?.id ?? '');
  const [toast, setToast] = useState<string | null>(null);

  const createRecipient = useCreateCareRecipient();
  const updateRecipient = useUpdateCareRecipient(activeRecipientId);
  const updateHealth = useUpdateHealthProfile(activeRecipientId);
  const createAddress = useCreateCareAddress(activeRecipientId);
  const replaceContacts = useReplaceEmergencyContacts(activeRecipientId);
  const updatePrefs = useUpdateMatchingPreferences(activeRecipientId);
  const recordConsent = useRecordRecipientConsent(activeRecipientId);

  const form = useForm<BasicFormValues>({
    resolver: zodResolver(basicSchema),
    defaultValues: {
      fullName: initial?.fullName ?? '',
      dateOfBirth: initial?.dateOfBirth ?? '1948-05-15',
      gender: initial?.gender ?? 'FEMALE',
      relationship: initial?.relationship ?? 'Mẹ ruột',
      recipientType: initial?.recipientType ?? 'ELDERLY',
      mobilityLevel: initial?.mobilityLevel ?? 'ASSISTED',
      cognitiveStatus: initial?.cognitiveStatus ?? 'ALERT',
      livesAlone: initial?.livesAlone ?? false,
      weightKg: initial?.weightKg !== undefined ? String(initial.weightKg) : '55',
      heightCm: initial?.heightCm !== undefined ? String(initial.heightCm) : '156',
      motherRecipientId: initial?.motherRecipientId ?? '',
    },
  });

  const watchedValues = useWatch({ control: form.control });
  const watchedMobility = watchedValues.mobilityLevel ?? 'ASSISTED';
  const watchedWeight = Number(watchedValues.weightKg || '0');
  const watchedType = watchedValues.recipientType ?? 'ELDERLY';
  const showTwoStaffBanner = watchedMobility === 'BEDRIDDEN' && watchedWeight > 80;

  // Health tab state initialized directly from initial prop
  const [conditions, setConditions] = useState(initial?.healthProfile?.conditions ?? '');
  const [allergies, setAllergies] = useState(initial?.healthProfile?.allergies ?? '');
  const [medications, setMedications] = useState(initial?.healthProfile?.medications ?? '');
  const [devices, setDevices] = useState<string[]>(initial?.healthProfile?.medicalDevices ?? []);
  const [risks, setRisks] = useState<string[]>(initial?.healthProfile?.riskFlags ?? []);
  const [infectiousPpe, setInfectiousPpe] = useState(initial?.healthProfile?.infectiousPpeRequired ?? false);
  const [infectiousDetail, setInfectiousDetail] = useState(initial?.healthProfile?.infectiousDetail ?? '');
  const [familyWishes, setFamilyWishes] = useState(initial?.healthProfile?.familyWishes ?? '');

  // Address tab state
  const [locationType, setLocationType] = useState<'HOME' | 'HOSPITAL'>('HOME');
  const [wardCode, setWardCode] = useState('GL-QNN');
  const [addressLine, setAddressLine] = useState('');
  const [entranceNotes, setEntranceNotes] = useState('');
  const [coords, setCoords] = useState({ lat: 13.7695, lng: 109.2235 });
  const [hospitalId, setHospitalId] = useState('');
  const [department, setDepartment] = useState('');
  const [room, setRoom] = useState('');
  const [bed, setBed] = useState('');
  const [hasPets, setHasPets] = useState(false);
  const [hasIndoorCamera, setHasIndoorCamera] = useState(false);

  // Emergency contacts state
  const [contacts, setContacts] = useState(() =>
    initial && initial.emergencyContacts.length > 0
      ? initial.emergencyContacts.map((c, idx) => ({
          fullName: c.fullName,
          relationship: c.relationship,
          phone: c.phone,
          priority: idx + 1,
          hasHouseKey: c.hasHouseKey,
        }))
      : [
          { fullName: '', relationship: 'Con ruột', phone: '', priority: 1, hasHouseKey: true },
          { fullName: '', relationship: 'Hàng xóm / Người thân', phone: '', priority: 2, hasHouseKey: false },
        ],
  );

  // Matching preferences state
  const [preferredGender, setPreferredGender] = useState<'ANY' | 'FEMALE' | 'MALE'>('ANY');
  const [genderPriority, setGenderPriority] = useState<'PREFERRED' | 'REQUIRED'>('PREFERRED');
  const [nonSmoking, setNonSmoking] = useState(true);

  // Consent state
  const [careConsentChecked, setCareConsentChecked] = useState(true);
  const [guardianChecked, setGuardianChecked] = useState(true);

  const onSubmitBasic = form.handleSubmit(async (values) => {
    const payload = {
      fullName: values.fullName,
      dateOfBirth: values.dateOfBirth,
      gender: values.gender,
      relationship: values.relationship,
      recipientType: values.recipientType,
      mobilityLevel: values.mobilityLevel,
      cognitiveStatus: values.cognitiveStatus,
      livesAlone: values.livesAlone,
      weightKg: values.weightKg ? Number(values.weightKg) : undefined,
      heightCm: values.heightCm ? Number(values.heightCm) : undefined,
      motherRecipientId: values.motherRecipientId || undefined,
      wardCode,
    };
    try {
      if (activeRecipientId) {
        await updateRecipient.mutateAsync(payload);
      } else {
        const created = await createRecipient.mutateAsync(payload);
        setActiveRecipientId(created.id);
      }
      setToast(t('careRecipient.savedToast'));
    } catch (err) {
      setToast(err instanceof Error ? err.message : t('state.errorTitle'));
    }
  });

  const handleSaveHealth = async () => {
    if (!activeRecipientId) return;
    try {
      await updateHealth.mutateAsync({
        conditions,
        allergies,
        medications,
        medicalDevices: devices,
        riskFlags: risks,
        infectiousPpeRequired: infectiousPpe,
        infectiousDiscloseName: false,
        infectiousDetail,
        familyWishes,
      });
      setToast(t('careRecipient.savedToast'));
    } catch (err) {
      setToast(err instanceof Error ? err.message : t('state.errorTitle'));
    }
  };

  const handleSaveAddress = async () => {
    if (!activeRecipientId) return;
    try {
      await createAddress.mutateAsync({
        locationType,
        provinceCode: 'GL',
        provinceName: 'Gia Lai',
        wardCode,
        addressLine: locationType === 'HOME' ? addressLine : undefined,
        latitude: locationType === 'HOME' ? coords.lat : undefined,
        longitude: locationType === 'HOME' ? coords.lng : undefined,
        entranceNotes,
        hasPets,
        hasIndoorCamera,
        hospitalId: locationType === 'HOSPITAL' && hospitalId ? hospitalId : undefined,
        department: locationType === 'HOSPITAL' ? department : undefined,
        room: locationType === 'HOSPITAL' ? room : undefined,
        bed: locationType === 'HOSPITAL' ? bed : undefined,
        defaultAddress: true,
      });
      setToast(t('careRecipient.savedToast'));
    } catch (err) {
      setToast(err instanceof Error ? err.message : t('state.errorTitle'));
    }
  };

  const handleSaveContacts = async () => {
    if (!activeRecipientId) return;
    const valid = contacts.filter((c) => c.fullName.trim() && c.phone.trim());
    try {
      await replaceContacts.mutateAsync({ contacts: valid });
      setToast(t('careRecipient.savedToast'));
    } catch (err) {
      setToast(err instanceof Error ? err.message : t('state.errorTitle'));
    }
  };

  const handleSavePreferences = async () => {
    if (!activeRecipientId) return;
    try {
      await updatePrefs.mutateAsync({
        caregiverGender: preferredGender,
        genderPriority,
        nonSmoking,
        nonSmokingPriority: 'PREFERRED',
      });
      setToast(t('careRecipient.savedToast'));
    } catch (err) {
      setToast(err instanceof Error ? err.message : t('state.errorTitle'));
    }
  };

  const handleRecordConsent = async () => {
    if (!activeRecipientId || !careConsentChecked) return;
    try {
      await recordConsent.mutateAsync({
        consentType: 'CARE',
        granted: true,
        method: guardianChecked ? 'GUARDIAN_ATTESTATION' : 'OTP',
        guardianAttestation: guardianChecked,
        guardianRelationship: form.getValues('relationship'),
        policyVersion: 'v1',
      });
      setToast(t('careRecipient.savedToast'));
    } catch (err) {
      setToast(err instanceof Error ? err.message : t('state.errorTitle'));
    }
  };

  const toggleItem = (list: string[], code: string) =>
    list.includes(code) ? list.filter((i) => i !== code) : [...list, code];

  const tabs: HcTabItem[] = [
    {
      value: 'basic',
      label: t('careRecipient.tabBasic'),
      icon: 'person',
      content: (
        <form
          onSubmit={(e) => void onSubmitBasic(e)}
          className="flex flex-col gap-hc-md rounded-hc-sm border border-hc-border bg-hc-surface p-hc-md shadow-hc-card"
        >
          {showTwoStaffBanner && (
            <div className="rounded-hc-sm border border-hc-warning bg-hc-warning-subtle p-hc-ms text-hc-body text-hc-text-primary">
              {t('careRecipient.twoStaffAlert')}
            </div>
          )}
          <div className="grid grid-cols-1 gap-hc-md md:grid-cols-2">
            <HcTextField
              label={t('careRecipient.fullName')}
              required
              value={watchedValues.fullName ?? ''}
              onChange={(e) => form.setValue('fullName', e.target.value, { shouldValidate: true })}
              error={form.formState.errors.fullName?.message}
            />
            <HcTextField
              label={t('careRecipient.dateOfBirth')}
              required
              value={watchedValues.dateOfBirth ?? ''}
              onChange={(e) => form.setValue('dateOfBirth', e.target.value, { shouldValidate: true })}
              error={form.formState.errors.dateOfBirth?.message}
            />
            <HcDropdown
              label={t('careRecipient.gender')}
              value={watchedValues.gender ?? 'FEMALE'}
              onValueChange={(v) => form.setValue('gender', v as BasicFormValues['gender'])}
              options={[
                { value: 'FEMALE', label: t('careRecipient.genderFemale') },
                { value: 'MALE', label: t('careRecipient.genderMale') },
                { value: 'OTHER', label: t('careRecipient.genderOther') },
              ]}
            />
            <HcTextField
              label={t('careRecipient.relationship')}
              required
              value={watchedValues.relationship ?? ''}
              onChange={(e) => form.setValue('relationship', e.target.value)}
            />
            <HcDropdown
              label={t('careRecipient.recipientType')}
              value={watchedType}
              onValueChange={(v) => form.setValue('recipientType', v as BasicFormValues['recipientType'])}
              options={[
                { value: 'ELDERLY', label: t('careRecipient.typeElderly') },
                { value: 'PATIENT', label: t('careRecipient.typePatient') },
                { value: 'NEWBORN', label: t('careRecipient.typeNewborn') },
                { value: 'POSTPARTUM_MOTHER', label: t('careRecipient.typePostpartum') },
              ]}
            />
            <HcDropdown
              label={t('careRecipient.mobilityLevel')}
              value={watchedMobility}
              onValueChange={(v) => form.setValue('mobilityLevel', v as BasicFormValues['mobilityLevel'])}
              options={[
                { value: 'SELF_SUFFICIENT', label: t('careRecipient.mobilitySelf') },
                { value: 'ASSISTED', label: t('careRecipient.mobilityAssisted') },
                { value: 'BEDRIDDEN', label: t('careRecipient.mobilityBedridden') },
              ]}
            />
            <HcDropdown
              label={t('careRecipient.cognitiveStatus')}
              value={watchedValues.cognitiveStatus ?? 'ALERT'}
              onValueChange={(v) => form.setValue('cognitiveStatus', v as BasicFormValues['cognitiveStatus'])}
              options={[
                { value: 'ALERT', label: t('careRecipient.cognitiveAlert') },
                { value: 'IMPAIRED', label: t('careRecipient.cognitiveImpaired') },
                { value: 'DEMENTIA', label: t('careRecipient.cognitiveDementia') },
              ]}
            />
            <div className="grid grid-cols-2 gap-hc-sm">
              <HcTextField
                label={t('careRecipient.weightKg')}
                value={watchedValues.weightKg ?? ''}
                onChange={(e) => form.setValue('weightKg', e.target.value)}
              />
              <HcTextField
                label={t('careRecipient.heightCm')}
                value={watchedValues.heightCm ?? ''}
                onChange={(e) => form.setValue('heightCm', e.target.value)}
              />
            </div>
          </div>

          {watchedType === 'NEWBORN' && (
            <HcDropdown
              label={t('careRecipient.motherLink')}
              value={watchedValues.motherRecipientId ?? ''}
              onValueChange={(v) => form.setValue('motherRecipientId', v)}
              options={[
                { value: '', label: t('ui.selectPlaceholder') },
                ...(allRecipientsQuery.data ?? [])
                  .filter((item) => item.recipientType === 'POSTPARTUM_MOTHER')
                  .map((m) => ({ value: m.id, label: m.fullName })),
              ]}
            />
          )}

          <HcSwitch
            label={t('careRecipient.livesAlone')}
            checked={Boolean(watchedValues.livesAlone)}
            onCheckedChange={(checked) => form.setValue('livesAlone', checked)}
          />

          <div className="flex justify-end">
            <HcPrimaryButton type="submit" icon="save" loading={createRecipient.isPending || updateRecipient.isPending}>
              {t('careRecipient.saveBasic')}
            </HcPrimaryButton>
          </div>
        </form>
      ),
    },
    {
      value: 'health',
      label: t('careRecipient.tabHealth'),
      icon: 'medical_information',
      content: (
        <div className="flex flex-col gap-hc-md rounded-hc-sm border border-hc-border bg-hc-surface p-hc-md shadow-hc-card">
          {(allergies.trim() || infectiousPpe) && (
            <AllergyAlert
              allergies={
                allergies
                  ? allergies
                      .split(',')
                      .map((s) => s.trim())
                      .filter(Boolean)
                  : []
              }
              ppeWarning={infectiousPpe ? infectiousDetail || t('careRecipient.infectiousPpe') : undefined}
            />
          )}
          <HcTextField
            label={t('careRecipient.conditions')}
            multiline
            rows={2}
            value={conditions}
            onChange={(e) => setConditions(e.target.value)}
          />
          <HcTextField
            label={t('careRecipient.allergies')}
            value={allergies}
            onChange={(e) => setAllergies(e.target.value)}
          />
          <HcTextField
            label={t('careRecipient.medications')}
            multiline
            rows={2}
            value={medications}
            onChange={(e) => setMedications(e.target.value)}
          />

          <div className="flex flex-col gap-hc-xs">
            <span className="text-hc-caption font-semibold text-hc-text-primary">
              {t('careRecipient.medicalDevices')}
            </span>
            <div className="flex flex-wrap gap-hc-sm">
              {MEDICAL_DEVICE_OPTIONS.map((opt) => (
                <HcChip
                  key={opt.code}
                  label={opt.label}
                  selected={devices.includes(opt.code)}
                  onClick={() => setDevices((prev) => toggleItem(prev, opt.code))}
                />
              ))}
            </div>
          </div>

          <div className="flex flex-col gap-hc-xs">
            <span className="text-hc-caption font-semibold text-hc-text-primary">{t('careRecipient.riskFlags')}</span>
            <div className="flex flex-wrap gap-hc-sm">
              {RISK_FLAG_OPTIONS.map((opt) => (
                <HcChip
                  key={opt.code}
                  label={opt.label}
                  selected={risks.includes(opt.code)}
                  onClick={() => setRisks((prev) => toggleItem(prev, opt.code))}
                />
              ))}
            </div>
          </div>

          <HcSwitch
            label={t('careRecipient.infectiousPpe')}
            checked={infectiousPpe}
            onCheckedChange={setInfectiousPpe}
          />
          {infectiousPpe && (
            <HcTextField
              label={t('careRecipient.infectiousDetail')}
              value={infectiousDetail}
              onChange={(e) => setInfectiousDetail(e.target.value)}
            />
          )}
          <HcTextField
            label={t('careRecipient.familyWishes')}
            multiline
            rows={2}
            value={familyWishes}
            onChange={(e) => setFamilyWishes(e.target.value)}
          />
          <div className="flex justify-end">
            <HcPrimaryButton
              icon="lock"
              disabled={!activeRecipientId}
              loading={updateHealth.isPending}
              onClick={() => void handleSaveHealth()}
            >
              {t('careRecipient.saveHealth')}
            </HcPrimaryButton>
          </div>
        </div>
      ),
    },
    {
      value: 'address',
      label: t('careRecipient.tabAddress'),
      icon: 'home_pin',
      content: (
        <div className="flex flex-col gap-hc-md rounded-hc-sm border border-hc-border bg-hc-surface p-hc-md shadow-hc-card">
          <div className="grid grid-cols-1 gap-hc-md md:grid-cols-2">
            <HcDropdown
              label={t('careRecipient.locationType')}
              value={locationType}
              onValueChange={(v) => setLocationType(v as 'HOME' | 'HOSPITAL')}
              options={[
                { value: 'HOME', label: t('careRecipient.locationHome') },
                { value: 'HOSPITAL', label: t('careRecipient.locationHospital') },
              ]}
            />
            <HcDropdown
              label={t('careRecipient.wardCode')}
              value={wardCode}
              onValueChange={setWardCode}
              options={(
                serviceAreasQuery.data ?? [{ wardCode: 'GL-QNN', name: 'Phường Quy Nhơn Nam', status: 'ACTIVE' }]
              ).map((area) => ({
                value: area.wardCode,
                label: `${area.name} (${area.status})`,
              }))}
            />
          </div>

          {locationType === 'HOME' ? (
            <>
              <HcTextField
                label={t('careRecipient.addressLine')}
                required
                value={addressLine}
                onChange={(e) => setAddressLine(e.target.value)}
              />
              <HcMapPicker
                latitude={coords.lat}
                longitude={coords.lng}
                defaultLatitude={13.7695}
                defaultLongitude={109.2235}
                addressLabel={addressLine || 'Quy Nhơn Nam, Gia Lai'}
                onChange={(lat, lng) => setCoords({ lat, lng })}
              />
              <div className="grid grid-cols-1 gap-hc-sm sm:grid-cols-2">
                <HcCheckbox label={t('careRecipient.hasPets')} checked={hasPets} onCheckedChange={setHasPets} />
                <HcCheckbox
                  label={t('careRecipient.hasIndoorCamera')}
                  checked={hasIndoorCamera}
                  onCheckedChange={setHasIndoorCamera}
                />
              </div>
            </>
          ) : (
            <div className="grid grid-cols-1 gap-hc-md md:grid-cols-2">
              <HcDropdown
                label={t('careRecipient.hospitalSelect')}
                value={hospitalId}
                onValueChange={setHospitalId}
                options={(hospitalsQuery.data ?? []).map((h) => ({ value: h.id, label: h.name }))}
              />
              <HcTextField
                label={t('careRecipient.department')}
                required
                value={department}
                onChange={(e) => setDepartment(e.target.value)}
              />
              <HcTextField
                label={t('careRecipient.room')}
                required
                value={room}
                onChange={(e) => setRoom(e.target.value)}
              />
              <HcTextField
                label={t('careRecipient.bed')}
                required
                value={bed}
                onChange={(e) => setBed(e.target.value)}
              />
            </div>
          )}

          <HcTextField
            label={t('careRecipient.entranceNotes')}
            value={entranceNotes}
            onChange={(e) => setEntranceNotes(e.target.value)}
          />
          <div className="flex justify-end">
            <HcPrimaryButton
              icon="save"
              disabled={!activeRecipientId}
              loading={createAddress.isPending}
              onClick={() => void handleSaveAddress()}
            >
              {t('careRecipient.saveAddress')}
            </HcPrimaryButton>
          </div>
        </div>
      ),
    },
    {
      value: 'emergency',
      label: t('careRecipient.tabEmergency'),
      icon: 'contact_emergency',
      content: (
        <div className="flex flex-col gap-hc-md rounded-hc-sm border border-hc-border bg-hc-surface p-hc-md shadow-hc-card">
          <HcSectionHeader title={t('careRecipient.tabEmergency')} subtitle={t('careRecipient.emergencyHint')} />
          {contacts.map((c, idx) => (
            <div
              key={idx}
              className="grid grid-cols-1 gap-hc-sm rounded-hc-sm border border-hc-border p-hc-ms md:grid-cols-3"
            >
              <HcTextField
                label={`${t('careRecipient.contactName')} #${idx + 1}`}
                value={c.fullName}
                onChange={(e) => {
                  const next = [...contacts];
                  next[idx] = { ...c, fullName: e.target.value };
                  setContacts(next);
                }}
              />
              <HcTextField
                label={t('careRecipient.contactRelation')}
                value={c.relationship}
                onChange={(e) => {
                  const next = [...contacts];
                  next[idx] = { ...c, relationship: e.target.value };
                  setContacts(next);
                }}
              />
              <HcPhoneField
                label={t('careRecipient.contactPhone')}
                value={c.phone}
                onChange={(e) => {
                  const next = [...contacts];
                  next[idx] = { ...c, phone: e.target.value };
                  setContacts(next);
                }}
              />
            </div>
          ))}
          <div className="flex flex-wrap justify-between gap-hc-sm">
            <HcSecondaryButton
              dense
              icon="add"
              onClick={() =>
                setContacts((prev) => [
                  ...prev,
                  {
                    fullName: '',
                    relationship: 'Người thân',
                    phone: '',
                    priority: prev.length + 1,
                    hasHouseKey: false,
                  },
                ])
              }
            >
              {t('careRecipient.addContact')}
            </HcSecondaryButton>
            <HcPrimaryButton
              icon="save"
              disabled={!activeRecipientId}
              loading={replaceContacts.isPending}
              onClick={() => void handleSaveContacts()}
            >
              {t('careRecipient.saveContacts')}
            </HcPrimaryButton>
          </div>
        </div>
      ),
    },
    {
      value: 'preferences',
      label: t('careRecipient.tabPreferences'),
      icon: 'tune',
      content: (
        <div className="flex flex-col gap-hc-md rounded-hc-sm border border-hc-border bg-hc-surface p-hc-md shadow-hc-card">
          <div className="grid grid-cols-1 gap-hc-md md:grid-cols-2">
            <HcDropdown
              label={t('careRecipient.preferredGender')}
              value={preferredGender}
              onValueChange={(v) => setPreferredGender(v as 'ANY' | 'FEMALE' | 'MALE')}
              options={[
                { value: 'ANY', label: t('careRecipient.genderAny') },
                { value: 'FEMALE', label: t('careRecipient.genderFemale') },
                { value: 'MALE', label: t('careRecipient.genderMale') },
              ]}
            />
            <HcDropdown
              label={t('careRecipient.priorityMode')}
              value={genderPriority}
              onValueChange={(v) => setGenderPriority(v as 'PREFERRED' | 'REQUIRED')}
              options={[
                { value: 'PREFERRED', label: t('careRecipient.priorityPreferred') },
                { value: 'REQUIRED', label: t('careRecipient.priorityRequired') },
              ]}
            />
          </div>
          <HcCheckbox label={t('careRecipient.nonSmoking')} checked={nonSmoking} onCheckedChange={setNonSmoking} />
          <div className="flex justify-end">
            <HcPrimaryButton
              icon="save"
              disabled={!activeRecipientId}
              loading={updatePrefs.isPending}
              onClick={() => void handleSavePreferences()}
            >
              {t('careRecipient.savePreferences')}
            </HcPrimaryButton>
          </div>
        </div>
      ),
    },
    {
      value: 'consent',
      label: t('careRecipient.tabConsent'),
      icon: 'verified_user',
      content: (
        <div className="flex flex-col gap-hc-md rounded-hc-sm border border-hc-border bg-hc-surface p-hc-md shadow-hc-card">
          <HcCheckbox
            label={t('careRecipient.consentCare')}
            checked={careConsentChecked}
            onCheckedChange={setCareConsentChecked}
          />
          <HcCheckbox
            label={t('careRecipient.guardianAttestation')}
            checked={guardianChecked}
            onCheckedChange={setGuardianChecked}
          />
          <div className="flex justify-end">
            <HcPrimaryButton
              icon="verified_user"
              disabled={!activeRecipientId || !careConsentChecked}
              loading={recordConsent.isPending}
              onClick={() => void handleRecordConsent()}
            >
              {t('careRecipient.recordConsent')}
            </HcPrimaryButton>
          </div>
        </div>
      ),
    },
  ];

  return (
    <div className="mx-auto flex w-full max-w-hc-content flex-col gap-hc-lg px-hc-md py-hc-lg md:px-hc-lg">
      <HcPageHeader
        title={isEditing ? t('careRecipient.formEditTitle') : t('careRecipient.formCreateTitle')}
        subtitle={t('careRecipient.formSubtitle')}
        badge={
          activeRecipientId ? <HcStatusBadge label="Đã khởi tạo hồ sơ" tone="success" icon="check_circle" /> : undefined
        }
        actions={
          <HcSecondaryButton dense icon="arrow_back" onClick={() => void navigate('/customer/care-recipients')}>
            {t('ui.back')}
          </HcSecondaryButton>
        }
      />

      <HcTabs items={tabs} defaultValue="basic" />

      <HcSnackbar open={Boolean(toast)} message={toast ?? ''} tone="success" onClose={() => setToast(null)} />
    </div>
  );
}
