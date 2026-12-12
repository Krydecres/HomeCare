// WF-S-02 Đăng ký (US-01-001, US-01-004). NM-0123.
import { zodResolver } from '@hookform/resolvers/zod';
import { useState } from 'react';
import { Controller, useForm } from 'react-hook-form';
import { useTranslation } from 'react-i18next';
import { Link, useSearchParams } from 'react-router';
import { z } from 'zod';
import { redirectToLogin } from '@/shared/api/apiClient';
import { useApiErrorMessage } from '@/shared/api/useApiErrorMessage';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcSecondaryButton } from '@/shared/ui/buttons/HcSecondaryButton';
import { HcCheckbox } from '@/shared/ui/inputs/HcCheckbox';
import { HcDateTimePicker } from '@/shared/ui/inputs/HcDateTimePicker';
import { HcOtpField } from '@/shared/ui/inputs/HcOtpField';
import { HcPhoneField } from '@/shared/ui/inputs/HcPhoneField';
import { HcTextField } from '@/shared/ui/inputs/HcTextField';
import { HcSnackbar } from '@/shared/ui/navigation/HcSnackbar';
import { HcEmptyState } from '@/shared/ui/states/HcEmptyState';
import { POLICY_VERSION, useRegisterCustomer, useSendOtp } from '../api/useAuthApi';
import { AuthLayout } from '../components/AuthLayout';

const PHONE = /^0[35789][0-9]{8}$/;

export function RegisterPage() {
  const { t } = useTranslation();
  const [params] = useSearchParams();
  const asCaregiver = params.get('as') === 'caregiver';
  const errorMessage = useApiErrorMessage();
  const sendOtp = useSendOtp();
  const register = useRegisterCustomer();
  const [done, setDone] = useState(false);

  const schema = z.object({
    phone: z.string().regex(PHONE, t('register.phoneInvalid')),
    otpCode: z.string().regex(/^[0-9]{6}$/, t('errors.OTP_INVALID')),
    fullName: z.string().trim().min(2, t('common.required')).max(100),
    dateOfBirth: z.string().min(1, t('common.required')),
    email: z.union([z.literal(''), z.email(t('common.required'))]),
    password: z
      .string()
      .min(8, t('errors.PASSWORD_WEAK'))
      .regex(/[A-Za-z]/, t('errors.PASSWORD_WEAK'))
      .regex(/[0-9]/, t('errors.PASSWORD_WEAK')),
    acceptTerms: z.literal(true, { error: t('errors.CONSENT_REQUIRED') }),
    acceptPrivacy: z.literal(true, { error: t('errors.CONSENT_REQUIRED') }),
  });
  type FormValues = z.input<typeof schema>;

  const {
    control,
    register: field,
    handleSubmit,
    getValues,
    trigger,
    formState: { errors },
  } = useForm<FormValues>({
    resolver: zodResolver(schema),
    defaultValues: { phone: '', otpCode: '', fullName: '', dateOfBirth: '', email: '', password: '' },
  });

  const requestOtp = async () => {
    if (await trigger('phone')) sendOtp.mutate({ destination: getValues('phone'), purpose: 'REGISTER' });
  };

  const onSubmit = handleSubmit((values) =>
    register.mutate(
      {
        phone: values.phone,
        otpCode: values.otpCode,
        fullName: values.fullName.trim(),
        dateOfBirth: values.dateOfBirth,
        email: values.email || undefined,
        password: values.password,
        acceptedTermsVersion: POLICY_VERSION,
        acceptedPrivacyVersion: POLICY_VERSION,
      },
      { onSuccess: () => setDone(true) },
    ),
  );

  if (done) {
    return (
      <AuthLayout title={t('register.title')}>
        <HcEmptyState
          icon="check_circle"
          title={t('register.done')}
          action={<HcPrimaryButton onClick={redirectToLogin}>{t('register.loginNow')}</HcPrimaryButton>}
        />
      </AuthLayout>
    );
  }

  return (
    <AuthLayout
      title={t('register.title')}
      subtitle={asCaregiver ? t('register.subtitleCaregiver') : t('register.subtitleCustomer')}
    >
      <form className="flex flex-col gap-hc-md" onSubmit={(e) => void onSubmit(e)} noValidate>
        <div className="flex flex-col gap-hc-sm md:flex-row md:items-end">
          <div className="flex-1">
            <HcPhoneField label={t('common.phone')} required error={errors.phone?.message} {...field('phone')} />
          </div>
          <HcSecondaryButton type="button" loading={sendOtp.isPending} onClick={() => void requestOtp()}>
            {sendOtp.isSuccess ? t('common.resendOtp') : t('common.sendOtp')}
          </HcSecondaryButton>
        </div>
        {sendOtp.isSuccess && (
          <p className="text-hc-caption text-hc-success" role="status">
            {t('common.otpSent', { destination: sendOtp.data?.maskedDestination ?? '' })}
          </p>
        )}
        <Controller
          control={control}
          name="otpCode"
          render={({ field: otp }) => (
            <HcOtpField
              label={t('common.otpLabel')}
              value={otp.value}
              onChange={otp.onChange}
              required
              error={errors.otpCode?.message}
            />
          )}
        />
        <HcTextField
          label={t('register.fullName')}
          required
          autoComplete="name"
          error={errors.fullName?.message}
          {...field('fullName')}
        />
        <HcDateTimePicker
          label={t('register.dateOfBirth')}
          mode="date"
          required
          error={errors.dateOfBirth?.message}
          {...field('dateOfBirth')}
        />
        <HcTextField
          label={t('register.emailOptional')}
          type="email"
          autoComplete="email"
          error={errors.email?.message}
          {...field('email')}
        />
        <HcTextField
          label={t('common.password')}
          type="password"
          required
          autoComplete="new-password"
          hint={t('register.passwordHint')}
          error={errors.password?.message}
          {...field('password')}
        />
        <Controller
          control={control}
          name="acceptTerms"
          render={({ field: box }) => (
            <HcCheckbox
              label={t('register.acceptTerms')}
              checked={box.value === true}
              onCheckedChange={box.onChange}
              required
              error={errors.acceptTerms?.message}
            />
          )}
        />
        <Controller
          control={control}
          name="acceptPrivacy"
          render={({ field: box }) => (
            <HcCheckbox
              label={t('register.acceptPrivacy')}
              description={t('register.privacyHint')}
              checked={box.value === true}
              onCheckedChange={box.onChange}
              required
              error={errors.acceptPrivacy?.message}
            />
          )}
        />
        <HcPrimaryButton type="submit" fullWidth loading={register.isPending}>
          {t('register.submit')}
        </HcPrimaryButton>
        <p className="text-hc-body text-hc-text-secondary">
          {t('register.haveAccount')}{' '}
          <Link to="/login" className="font-semibold text-hc-primary">
            {t('login.submit')}
          </Link>
        </p>
      </form>
      <HcSnackbar
        open={sendOtp.isError || register.isError}
        tone="danger"
        message={errorMessage(sendOtp.error ?? register.error) ?? ''}
        onClose={() => {
          sendOtp.reset();
          register.reset();
        }}
      />
    </AuthLayout>
  );
}
