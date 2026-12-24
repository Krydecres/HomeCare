// WF-C-14 — CaregiverPublicProfilePage (NM-0147): verified caregiver public profile, reputation score, favorite/block preference toggles (US-02-011), and anonymized family reviews.
import { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { useTranslation } from 'react-i18next';
import { useNavigate, useParams, useSearchParams } from 'react-router';
import { useCaregiverPreferences, useSetCaregiverPreference } from '@/features/care-recipient/api/useCareRecipients';
import { useCaregiverReputation, useCaregiverReviews } from '@/features/review/api/useReviews';
import { caregiverApi } from '@/features/caregiver-profile/api/caregiverApi';
import { AppFormatters } from '@/shared/theme/AppFormatters';
import { HcDangerButton } from '@/shared/ui/buttons/HcDangerButton';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcSecondaryButton } from '@/shared/ui/buttons/HcSecondaryButton';
import { HcRatingStars } from '@/shared/ui/display/HcRatingStars';
import { HcSectionHeader } from '@/shared/ui/display/HcSectionHeader';
import { HcStatusBadge } from '@/shared/ui/display/HcStatusBadge';
import { HcChip } from '@/shared/ui/inputs/HcChip';
import { HcVerifiedAvatar } from '@/shared/ui/display/HcVerifiedAvatar';
import { HcPageHeader } from '@/shared/ui/navigation/HcPageHeader';
import { HcSnackbar } from '@/shared/ui/navigation/HcSnackbar';
import { HcEmptyState } from '@/shared/ui/states/HcEmptyState';
import { HcErrorState } from '@/shared/ui/states/HcErrorState';
import { HcLoading } from '@/shared/ui/states/HcLoading';

type PublicProfile = {
  id: string;
  displayName: string;
  portraitUrl?: string;
  caregiverType: string;
  title?: string;
  level: string;
  ratingAverage: number;
  reviewCount: number;
  completedShiftCount: number;
  reputationScore: number;
  badges: string[];
  verifiedSkills: string[];
  licenseLastFour?: string;
  verifiedYearsExperience: number;
};

export function CaregiverPublicProfilePage() {
  const { t } = useTranslation();
  const navigate = useNavigate();
  const { id } = useParams<{ id: string }>();
  const [searchParams] = useSearchParams();
  const bookingId = searchParams.get('bookingId');

  const profileQuery = useQuery({
    queryKey: ['caregivers', 'public-profile', id, bookingId],
    enabled: Boolean(id && bookingId),
    queryFn: () => caregiverApi.get<PublicProfile>(`/api/v1/caregivers/${id}/public-profile?bookingId=${bookingId}`),
  });
  const reviewsQuery = useCaregiverReviews(id);
  const reputationQuery = useCaregiverReputation(id);
  const preferencesQuery = useCaregiverPreferences();
  const setPreference = useSetCaregiverPreference();

  const [toast, setToast] = useState<string | null>(null);

  if (id && bookingId && profileQuery.isPending) {
    return (
      <div className="mx-auto max-w-hc-content p-hc-lg">
        <HcLoading lines={5} />
      </div>
    );
  }

  if (profileQuery.isError || !profileQuery.data || !id || !bookingId) {
    return (
      <div className="mx-auto max-w-hc-content p-hc-lg">
        <HcErrorState onRetry={() => void profileQuery.refetch()} />
      </div>
    );
  }

  const profile = profileQuery.data;
  const currentPref = (preferencesQuery.data ?? []).find((p) => p.caregiverId === id)?.preference;

  const handleSetPref = async (preference: 'FAVORITE' | 'BLOCKED') => {
    try {
      await setPreference.mutateAsync({
        caregiverId: id,
        body: {
          preference,
          reason: preference === 'BLOCKED' ? 'Khách hàng chặn ghép từ trang hồ sơ nhân viên' : undefined,
        },
      });
      setToast(t('caregiverProfile.prefSaved'));
    } catch (err) {
      setToast(err instanceof Error ? err.message : t('state.errorTitle'));
    }
  };

  const reviews = reviewsQuery.data?.content ?? [];

  return (
    <div className="mx-auto flex w-full max-w-hc-content flex-col gap-hc-lg px-hc-md py-hc-lg md:px-hc-lg">
      <HcPageHeader
        title={t('caregiverProfile.title')}
        subtitle={t('caregiverProfile.subtitle')}
        actions={
          <HcSecondaryButton dense icon="arrow_back" onClick={() => void navigate('/customer')}>
            {t('ui.back')}
          </HcSecondaryButton>
        }
      />

      <section className="flex flex-col gap-hc-md rounded-hc-sm border border-hc-border bg-hc-surface p-hc-lg shadow-hc-card">
        <div className="flex flex-col justify-between gap-hc-md md:flex-row md:items-center">
          <div className="flex items-center gap-hc-md">
            <HcVerifiedAvatar
              name={profile.displayName}
              src={profile.portraitUrl}
              verified={profile.badges.includes('IDENTITY_VERIFIED')}
              size="lg"
            />
            <div className="flex flex-col gap-hc-xs">
              <div className="flex flex-wrap items-center gap-hc-sm">
                <h2 className="m-0 text-hc-title text-hc-text-primary">{profile.displayName}</h2>
                <HcStatusBadge label={`Cấp ${profile.level}`} tone="primary" icon="workspace_premium" />
                {profile.badges.includes('IDENTITY_VERIFIED') && (
                  <HcStatusBadge label={t('caregiverProfile.identityVerified')} tone="success" icon="verified" />
                )}
                {profile.badges.includes('LICENSE_VERIFIED') && (
                  <HcStatusBadge label={t('caregiverProfile.licenseVerified')} tone="success" icon="verified" />
                )}
                {profile.badges.includes('CRIMINAL_RECORD_CLEAR') && (
                  <HcStatusBadge label={t('caregiverProfile.criminalRecordClear')} tone="success" icon="verified" />
                )}
              </div>
              <p className="m-0 text-hc-body text-hc-text-secondary">
                {profile.title ?? profile.caregiverType} ·{' '}
                {t('ui.yearsExp', { years: profile.verifiedYearsExperience })}
              </p>
              <p className="m-0 text-hc-body text-hc-text-secondary">
                {t('caregiverProfile.completedShifts', { count: profile.completedShiftCount })}
              </p>
              <div className="flex flex-wrap items-center gap-hc-md">
                <HcRatingStars value={profile.ratingAverage} count={profile.reviewCount} />
                {reputationQuery.data && (
                  <span className="hc-tabular text-hc-caption font-semibold text-hc-primary">
                    {t('caregiverProfile.reputationScore', { score: reputationQuery.data.score })}
                  </span>
                )}
              </div>
            </div>
          </div>

          <div className="flex flex-wrap items-center gap-hc-sm">
            <HcPrimaryButton
              dense
              icon="favorite"
              loading={setPreference.isPending}
              onClick={() => void handleSetPref('FAVORITE')}
            >
              {currentPref === 'FAVORITE' ? t('caregiverProfile.favoritedBtn') : t('caregiverProfile.favoriteBtn')}
            </HcPrimaryButton>
            <HcDangerButton dense loading={setPreference.isPending} onClick={() => void handleSetPref('BLOCKED')}>
              {currentPref === 'BLOCKED' ? t('caregiverProfile.blockedBtn') : t('caregiverProfile.blockBtn')}
            </HcDangerButton>
          </div>
        </div>

        {profile.licenseLastFour && (
          <div className="flex flex-col gap-hc-xs">
            <span className="text-hc-caption font-semibold text-hc-text-secondary">
              {t('caregiverProfile.licenseLastFour', { lastFour: profile.licenseLastFour })}
            </span>
          </div>
        )}
        {profile.verifiedSkills.length > 0 && (
          <div className="flex flex-col gap-hc-xs">
            <span className="text-hc-caption font-semibold text-hc-text-secondary">
              {t('caregiverProfile.skillsTitle')}
            </span>
            <div className="flex flex-wrap gap-hc-sm">
              {profile.verifiedSkills.map((skill) => (
                <HcChip key={skill} label={skill} selected onClick={() => {}} />
              ))}
            </div>
          </div>
        )}
      </section>

      <section className="flex flex-col gap-hc-md">
        <HcSectionHeader title={t('caregiverProfile.reviewsTitle')} />
        {reviewsQuery.isPending ? (
          <HcLoading variant="rows" lines={2} />
        ) : reviews.length === 0 ? (
          <HcEmptyState icon="reviews" title={t('caregiverProfile.reviewsEmpty')} />
        ) : (
          <div className="grid grid-cols-1 gap-hc-md lg:grid-cols-2">
            {reviews.map((rev) => (
              <article
                key={rev.id}
                className="flex flex-col gap-hc-xs rounded-hc-sm border border-hc-border bg-hc-surface p-hc-md shadow-hc-card"
              >
                <div className="flex items-center justify-between gap-hc-sm">
                  <strong className="text-hc-body text-hc-text-primary">{rev.reviewerDisplayMasked}</strong>
                  <span className="text-hc-caption text-hc-text-secondary">{AppFormatters.date(rev.createdAt)}</span>
                </div>
                <HcRatingStars value={rev.rating} />
                {rev.comment && <p className="m-0 text-hc-body text-hc-text-primary">{rev.comment}</p>}
              </article>
            ))}
          </div>
        )}
      </section>

      <HcSnackbar open={Boolean(toast)} message={toast ?? ''} tone="success" onClose={() => setToast(null)} />
    </div>
  );
}
