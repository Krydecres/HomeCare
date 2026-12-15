// WF-C-02 — CareRecipientListPage (NM-0132): manage family care recipients, readiness status, co-guardian invitations (US-02-007), and accept invitation token.
import { useState } from 'react';
import { useTranslation } from 'react-i18next';
import { useNavigate } from 'react-router';
import {
  useAcceptGuardianInvitation,
  useCareRecipients,
  useGuardianInvitations,
  useInviteGuardian,
  useRevokeGuardian,
} from '@/features/care-recipient/api/useCareRecipients';
import { HcDangerButton } from '@/shared/ui/buttons/HcDangerButton';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcSecondaryButton } from '@/shared/ui/buttons/HcSecondaryButton';
import { CareRecipientCard } from '@/shared/ui/cards/CareRecipientCard';
import { HcListTile } from '@/shared/ui/display/HcListTile';
import { HcSectionHeader } from '@/shared/ui/display/HcSectionHeader';
import { HcStatusBadge } from '@/shared/ui/display/HcStatusBadge';
import { HcCheckbox } from '@/shared/ui/inputs/HcCheckbox';
import { HcDropdown } from '@/shared/ui/inputs/HcDropdown';
import { HcPhoneField } from '@/shared/ui/inputs/HcPhoneField';
import { HcTextField } from '@/shared/ui/inputs/HcTextField';
import { HcBottomSheet } from '@/shared/ui/navigation/HcBottomSheet';
import { HcPageHeader } from '@/shared/ui/navigation/HcPageHeader';
import { HcSnackbar } from '@/shared/ui/navigation/HcSnackbar';
import { HcEmptyState } from '@/shared/ui/states/HcEmptyState';
import { HcErrorState } from '@/shared/ui/states/HcErrorState';
import { HcLoading } from '@/shared/ui/states/HcLoading';

function formatAge(dob: string): string {
  const diffYears = Math.max(0, new Date().getUTCFullYear() - new Date(dob).getUTCFullYear());
  return diffYears === 0 ? 'Sơ sinh' : `${diffYears} tuổi`;
}

export function CareRecipientListPage() {
  const { t } = useTranslation();
  const navigate = useNavigate();
  const { data: recipients, isPending, isError, refetch } = useCareRecipients();
  const acceptInvite = useAcceptGuardianInvitation();

  const [selectedRecipientId, setSelectedRecipientId] = useState<string | null>(null);
  const [invitePhone, setInvitePhone] = useState('');
  const [inviteRole, setInviteRole] = useState<'MANAGER' | 'VIEWER'>('MANAGER');
  const [notifyShifts, setNotifyShifts] = useState(true);
  const [acceptToken, setAcceptToken] = useState('');
  const [toast, setToast] = useState<string | null>(null);

  const guardiansQuery = useGuardianInvitations(selectedRecipientId ?? undefined);
  const inviteMutation = useInviteGuardian(selectedRecipientId ?? '');
  const revokeMutation = useRevokeGuardian(selectedRecipientId ?? '');

  const handleSendInvite = async () => {
    if (!selectedRecipientId || !invitePhone.trim()) return;
    try {
      await inviteMutation.mutateAsync({
        phone: invitePhone.trim(),
        guardianRole: inviteRole,
        notifyShifts,
      });
      setInvitePhone('');
      setToast(t('careRecipient.inviteSuccess'));
    } catch (err) {
      setToast(err instanceof Error ? err.message : t('state.errorTitle'));
    }
  };

  const handleAcceptToken = async () => {
    if (!acceptToken.trim()) return;
    try {
      await acceptInvite.mutateAsync(acceptToken.trim());
      setAcceptToken('');
      setToast(t('careRecipient.acceptSuccess'));
    } catch (err) {
      setToast(err instanceof Error ? err.message : t('state.errorTitle'));
    }
  };

  return (
    <div className="mx-auto flex w-full max-w-hc-content flex-col gap-hc-lg px-hc-md py-hc-lg md:px-hc-lg">
      <HcPageHeader
        title={t('careRecipient.listTitle')}
        subtitle={t('careRecipient.listSubtitle')}
        actions={
          <HcPrimaryButton icon="person_add" onClick={() => void navigate('/customer/care-recipients/new')}>
            {t('careRecipient.createNew')}
          </HcPrimaryButton>
        }
      />

      {isPending ? (
        <HcLoading variant="rows" lines={3} />
      ) : isError ? (
        <HcErrorState onRetry={() => void refetch()} />
      ) : !recipients || recipients.length === 0 ? (
        <HcEmptyState
          icon="family_restroom"
          title={t('customerHome.recipientsEmpty')}
          hint={t('customerHome.recipientsEmptyHint')}
          action={
            <HcPrimaryButton icon="person_add" onClick={() => void navigate('/customer/care-recipients/new')}>
              {t('careRecipient.createNew')}
            </HcPrimaryButton>
          }
        />
      ) : (
        <div className="grid grid-cols-1 gap-hc-md lg:grid-cols-2">
          {recipients.map((item) => (
            <div key={item.id} className="flex flex-col gap-hc-xs">
              <CareRecipientCard
                fullName={item.fullName}
                ageLabel={formatAge(item.dateOfBirth)}
                relationship={item.relationship}
                addressSummary={item.primaryWardCode ?? 'Chưa thiết lập phường/xã'}
                mobilityLabel={item.mobilityLevel}
                livesAlone={item.livesAlone}
                actions={
                  <div className="flex flex-wrap items-center gap-hc-sm">
                    <HcStatusBadge
                      label={item.readyForBooking ? t('careRecipient.readyBadge') : t('careRecipient.incompleteBadge')}
                      tone={item.readyForBooking ? 'success' : 'warning'}
                      icon={item.readyForBooking ? 'verified' : 'info'}
                    />
                    {item.requiresTwoCaregiversWarning && (
                      <HcStatusBadge label={t('careRecipient.twoStaffBadge')} tone="warning" icon="group" />
                    )}
                    {item.guardianRole === 'OWNER' && (
                      <HcSecondaryButton dense icon="group_add" onClick={() => setSelectedRecipientId(item.id)}>
                        {t('careRecipient.inviteGuardian')}
                      </HcSecondaryButton>
                    )}
                    <HcPrimaryButton
                      dense
                      icon="edit"
                      onClick={() => void navigate(`/customer/care-recipients/${item.id}`)}
                    >
                      {t('careRecipient.editProfile')}
                    </HcPrimaryButton>
                  </div>
                }
              />
            </div>
          ))}
        </div>
      )}

      <section className="flex flex-col gap-hc-ms rounded-hc-sm border border-hc-border bg-hc-surface p-hc-md shadow-hc-card">
        <HcSectionHeader title={t('careRecipient.acceptInviteTitle')} />
        <div className="flex flex-col gap-hc-sm sm:flex-row sm:items-end">
          <div className="flex-1">
            <HcTextField
              label={t('careRecipient.acceptInviteTitle')}
              placeholder={t('careRecipient.acceptInvitePlaceholder')}
              value={acceptToken}
              onChange={(e) => setAcceptToken(e.target.value)}
            />
          </div>
          <HcSecondaryButton
            icon="check_circle"
            loading={acceptInvite.isPending}
            onClick={() => void handleAcceptToken()}
          >
            {t('careRecipient.acceptInviteButton')}
          </HcSecondaryButton>
        </div>
      </section>

      <HcBottomSheet
        open={Boolean(selectedRecipientId)}
        onOpenChange={(open) => {
          if (!open) setSelectedRecipientId(null);
        }}
        title={t('careRecipient.coGuardiansTitle')}
        description={t('careRecipient.sendInvite')}
      >
        <div className="flex flex-col gap-hc-md">
          <HcPhoneField
            label={t('careRecipient.invitePhoneLabel')}
            required
            value={invitePhone}
            onChange={(e) => setInvitePhone(e.target.value)}
          />
          <HcDropdown
            label={t('careRecipient.inviteRoleLabel')}
            value={inviteRole}
            onValueChange={(v) => setInviteRole(v as 'MANAGER' | 'VIEWER')}
            options={[
              { value: 'MANAGER', label: t('careRecipient.roleManager') },
              { value: 'VIEWER', label: t('careRecipient.roleViewer') },
            ]}
          />
          <HcCheckbox
            label={t('careRecipient.notifyShiftsLabel')}
            checked={notifyShifts}
            onCheckedChange={setNotifyShifts}
          />
          <HcPrimaryButton icon="send" loading={inviteMutation.isPending} onClick={() => void handleSendInvite()}>
            {t('careRecipient.sendInvite')}
          </HcPrimaryButton>

          <div className="flex flex-col gap-hc-xs border-t border-hc-border pt-hc-sm">
            {(guardiansQuery.data ?? []).map((g) => (
              <HcListTile
                key={g.id}
                title={g.guardianFullName ?? g.invitedPhoneMasked ?? g.guardianRole}
                subtitle={`${g.guardianRole} · ${g.acceptedAt ? 'Đã chấp nhận' : 'Đang chờ xác nhận'}`}
                trailing={
                  g.guardianRole !== 'OWNER' ? (
                    <HcDangerButton
                      dense
                      onClick={() => {
                        void revokeMutation.mutateAsync(g.id);
                      }}
                    >
                      {t('careRecipient.revokeAccess')}
                    </HcDangerButton>
                  ) : undefined
                }
              />
            ))}
          </div>
        </div>
      </HcBottomSheet>

      <HcSnackbar open={Boolean(toast)} message={toast ?? ''} tone="success" onClose={() => setToast(null)} />
    </div>
  );
}
