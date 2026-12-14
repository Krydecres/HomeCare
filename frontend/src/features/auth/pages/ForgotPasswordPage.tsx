// WF-S-04 Quên mật khẩu (US-01-003). NM-0125.
import { zodResolver } from '@hookform/resolvers/zod';
import { Controller, useForm } from 'react-hook-form';
import { useTranslation } from 'react-i18next';
import { Link } from 'react-router';
import { z } from 'zod';
import { useApiErrorMessage } from '@/shared/api/useApiErrorMessage';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcSecondaryButton } from '@/shared/ui/buttons/HcSecondaryButton';
import { HcOtpField } from '@/shared/ui/inputs/HcOtpField';
import { HcTextField } from '@/shared/ui/inputs/HcTextField';
import { HcSnackbar } from '@/shared/ui/navigation/HcSnackbar';
import { HcEmptyState } from '@/shared/ui/states/HcEmptyState';
import { useResetPassword, useSendOtp } from '../api/useAuthApi';
import { AuthLayout } from '../components/AuthLayout';

export function ForgotPasswordPage() {
  const { t } = useTranslation();
  const errorMessage = useApiErrorMessage();
  const sendOtp = useSendOtp();
  const reset = useResetPassword();

  const schema = z.object({
    destination: z.string().trim().min(5, t('common.required')).max(100),
    otpCode: z.string().regex(/^[0-9]{6}$/, t('errors.OTP_INVALID')),
    newPassword: z
      .string()
      .min(8, t('errors.PASSWORD_WEAK'))
      .regex(/[A-Za-z]/, t('errors.PASSWORD_WEAK'))
      .regex(/[0-9]/, t('errors.PASSWORD_WEAK')),
  });
  type FormValues = z.infer<typeof schema>;
  const {
    control,
    register,
    handleSubmit,
    getValues,
    trigger,
    formState: { errors },
  } = useForm<FormValues>({
    resolver: zodResolver(schema),
    defaultValues: { destination: '', otpCode: '', newPassword: '' },
  });

  if (reset.isSuccess) {
    return (
      <AuthLayout title={t('forgot.title')}>
        <HcEmptyState
          icon="lock_reset"
          title={t('forgot.done')}
          action={
            <Link to="/login" className="font-semibold text-hc-primary">
              {t('forgot.backToLogin')}
            </Link>
          }
        />
      </AuthLayout>
    );
  }

  const requestOtp = async () => {
    if (await trigger('destination')) {
      sendOtp.mutate({ destination: getValues('destination').trim(), purpose: 'RESET_PASSWORD' });
    }
  };

  return (
    <AuthLayout title={t('forgot.title')} subtitle={t('forgot.subtitle')}>
      <form
        className="flex flex-col gap-hc-md"
        noValidate
        onSubmit={(e) =>
          void handleSubmit((values) => reset.mutate({ ...values, destination: values.destination.trim() }))(e)
        }
      >
        <div className="flex flex-col gap-hc-sm md:flex-row md:items-end">
          <div className="flex-1">
            <HcTextField
              label={t('forgot.destination')}
              required
              autoComplete="username"
              error={errors.destination?.message}
              {...register('destination')}
            />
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
          render={({ field }) => (
            <HcOtpField
              label={t('common.otpLabel')}
              value={field.value}
              onChange={field.onChange}
              required
              error={errors.otpCode?.message}
            />
          )}
        />
        <HcTextField
          label={t('forgot.newPassword')}
          type="password"
          required
          autoComplete="new-password"
          hint={t('register.passwordHint')}
          error={errors.newPassword?.message}
          {...register('newPassword')}
        />
        <HcPrimaryButton type="submit" fullWidth loading={reset.isPending}>
          {t('forgot.submit')}
        </HcPrimaryButton>
        <Link to="/login" className="text-hc-body font-semibold text-hc-primary">
          {t('forgot.backToLogin')}
        </Link>
      </form>
      <HcSnackbar
        open={sendOtp.isError || reset.isError}
        tone="danger"
        message={errorMessage(sendOtp.error ?? reset.error) ?? ''}
        onClose={() => {
          sendOtp.reset();
          reset.reset();
        }}
      />
    </AuthLayout>
  );
}
