// WF-A-06 Quản lý người dùng (US-01-007, US-01-008, US-13-003). NM-0179.
import { useState } from 'react';
import { useTranslation } from 'react-i18next';
import { useApiErrorMessage } from '@/shared/api/useApiErrorMessage';
import { AppFormatters } from '@/shared/theme/AppFormatters';
import { HcDangerButton } from '@/shared/ui/buttons/HcDangerButton';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcStatusBadge } from '@/shared/ui/display/HcStatusBadge';
import { HcCheckbox } from '@/shared/ui/inputs/HcCheckbox';
import { HcDropdown } from '@/shared/ui/inputs/HcDropdown';
import { HcTextField } from '@/shared/ui/inputs/HcTextField';
import { HcPageHeader } from '@/shared/ui/navigation/HcPageHeader';
import { HcSnackbar } from '@/shared/ui/navigation/HcSnackbar';
import { HcDataTable } from '@/shared/ui/web/HcDataTable';
import { HcDataTableBadgeCell } from '@/shared/ui/web/HcDataTableBadgeCell';
import { HcDetailDrawer } from '@/shared/ui/web/HcDetailDrawer';
import { HcFilterBar } from '@/shared/ui/web/HcFilterBar';
import {
  useCreateInternalAccount,
  useLockAccount,
  useUserSearch,
  type AccountSummaryResponse,
  type UserSearch,
} from '../api/useUserAdmin';

const ROLES = [
  'CUSTOMER',
  'ELDER',
  'CAREGIVER_PENDING',
  'CAREGIVER',
  'DISPATCHER',
  'ADMIN',
  'ACCOUNTANT',
  'PARTNER_ORG',
];
const INTERNAL_ROLES = ['DISPATCHER', 'ADMIN', 'ACCOUNTANT'] as const;
const STATUS_TONE: Record<string, 'success' | 'danger' | 'warning' | 'neutral'> = {
  ACTIVE: 'success',
  LOCKED: 'danger',
  PENDING_DELETION: 'warning',
  DELETED: 'neutral',
};

export function UserAdminPage() {
  const { t } = useTranslation();
  const errorMessage = useApiErrorMessage();
  const [search, setSearch] = useState<UserSearch>({});
  const [query, setQuery] = useState('');
  const [page, setPage] = useState(0);
  const [selected, setSelected] = useState<AccountSummaryResponse>();
  const [reason, setReason] = useState('');
  const [safety, setSafety] = useState(false);
  const [creating, setCreating] = useState(false);
  const [newUser, setNewUser] = useState({ email: '', fullName: '', roles: [] as string[] });
  const [notice, setNotice] = useState<string>();
  const users = useUserSearch(search, page);
  const lock = useLockAccount();
  const create = useCreateInternalAccount();
  const failure = lock.error ?? create.error;

  const roleOptions = [
    { value: '', label: t('common.all') },
    ...ROLES.map((r) => ({ value: r, label: t(`roles.${r}`) })),
  ];
  const statusOptions = [
    { value: '', label: t('common.all') },
    ...Object.keys(STATUS_TONE).map((s) => ({ value: s, label: t(`accountStatus.${s}`) })),
  ];
  const total = users.data?.page?.totalElements ?? 0;

  const submitLock = () => {
    if (!selected?.id || reason.trim().length < 3) return;
    const locking = selected.status !== 'LOCKED';
    lock.mutate(
      { id: selected.id, lock: locking, reason: reason.trim(), safetyIncident: locking ? safety : undefined },
      {
        onSuccess: () => {
          setNotice(locking ? t('users.locked') : t('users.unlocked'));
          setSelected(undefined);
          setReason('');
          setSafety(false);
        },
      },
    );
  };

  return (
    <div className="flex flex-col gap-hc-lg">
      <HcPageHeader
        title={t('users.title')}
        actions={
          <HcPrimaryButton icon="person_add" onClick={() => setCreating(true)}>
            {t('users.create')}
          </HcPrimaryButton>
        }
      />
      <HcFilterBar
        search={query}
        onSearchChange={setQuery}
        searchLabel={t('users.searchLabel')}
        searchPlaceholder={t('users.searchLabel')}
        activeFilterCount={[search.role, search.status].filter(Boolean).length}
        onReset={() => {
          setQuery('');
          setSearch({});
        }}
        actions={
          <HcPrimaryButton
            icon="search"
            onClick={() => {
              setPage(0);
              setSearch({ ...search, q: query.trim() || undefined });
            }}
          >
            {t('common.search')}
          </HcPrimaryButton>
        }
      >
        <HcDropdown
          label={t('common.role')}
          options={roleOptions}
          value={search.role ?? ''}
          onValueChange={(role) => setSearch({ ...search, role: role || undefined })}
        />
        <HcDropdown
          label={t('common.status')}
          options={statusOptions}
          value={search.status ?? ''}
          onValueChange={(status) => setSearch({ ...search, status: status || undefined })}
        />
      </HcFilterBar>
      <HcDataTable
        caption={t('users.title')}
        rows={users.data?.content ?? []}
        getRowKey={(r) => r.id ?? ''}
        loading={users.isPending}
        error={users.isError ? { onRetry: () => void users.refetch() } : undefined}
        onRowClick={setSelected}
        selectedRowKey={selected?.id}
        pagination={{ page: page + 1, pageSize: 20, total, onPageChange: (p) => setPage(p - 1) }}
        mobileTitle={(r) => r.displayName}
        columns={[
          { key: 'name', header: t('users.name'), renderCell: (r) => r.displayName },
          {
            key: 'contact',
            header: t('users.contact'),
            renderCell: (r) => [r.phoneMasked, r.emailMasked].filter(Boolean).join(' · '),
          },
          {
            key: 'roles',
            header: t('common.role'),
            renderCell: (r) => (r.roles ?? []).map((role) => t(`roles.${role}`)).join(', '),
          },
          {
            key: 'status',
            header: t('common.status'),
            isRawTd: false,
            renderCell: (r) => (
              <HcDataTableBadgeCell
                label={t(`accountStatus.${r.status ?? 'ACTIVE'}`)}
                tone={STATUS_TONE[r.status ?? 'ACTIVE']}
              />
            ),
          },
          {
            key: 'created',
            header: t('common.createdAt'),
            hideOnMobile: true,
            renderCell: (r) => (r.createdAt ? AppFormatters.date(r.createdAt) : ''),
          },
        ]}
      />

      <HcDetailDrawer
        open={Boolean(selected)}
        onOpenChange={(open) => !open && setSelected(undefined)}
        title={selected?.displayName ?? t('users.detail')}
        subtitle={[selected?.phoneMasked, selected?.emailMasked].filter(Boolean).join(' · ')}
        badge={
          selected && (
            <HcStatusBadge
              label={t(`accountStatus.${selected.status ?? 'ACTIVE'}`)}
              tone={STATUS_TONE[selected.status ?? 'ACTIVE']}
            />
          )
        }
        footer={
          selected?.status === 'LOCKED' ? (
            <HcPrimaryButton loading={lock.isPending} disabled={reason.trim().length < 3} onClick={submitLock}>
              {t('users.unlock')}
            </HcPrimaryButton>
          ) : (
            <HcDangerButton loading={lock.isPending} disabled={reason.trim().length < 3} onClick={submitLock}>
              {t('users.lock')}
            </HcDangerButton>
          )
        }
      >
        <div className="flex flex-col gap-hc-md">
          <p className="text-hc-body">{(selected?.roles ?? []).map((r) => t(`roles.${r}`)).join(', ')}</p>
          {selected?.lockedReason && (
            <p className="text-hc-body text-hc-danger">{t('users.lockedReason', { reason: selected.lockedReason })}</p>
          )}
          <HcTextField
            label={selected?.status === 'LOCKED' ? t('users.unlockReason') : t('users.lockReason')}
            required
            multiline
            rows={3}
            value={reason}
            onChange={(e) => setReason(e.target.value)}
          />
          {selected?.status !== 'LOCKED' && (
            <HcCheckbox label={t('users.safetyIncident')} checked={safety} onCheckedChange={setSafety} />
          )}
        </div>
      </HcDetailDrawer>

      <HcDetailDrawer
        open={creating}
        onOpenChange={setCreating}
        title={t('users.createTitle')}
        subtitle={t('users.createHint')}
        footer={
          <HcPrimaryButton
            loading={create.isPending}
            disabled={!newUser.email || newUser.fullName.trim().length < 2 || newUser.roles.length === 0}
            onClick={() =>
              create.mutate(
                {
                  email: newUser.email.trim(),
                  fullName: newUser.fullName.trim(),
                  roles: newUser.roles as ('DISPATCHER' | 'ADMIN' | 'ACCOUNTANT')[],
                },
                {
                  onSuccess: () => {
                    setCreating(false);
                    setNewUser({ email: '', fullName: '', roles: [] });
                    setNotice(t('users.created'));
                  },
                },
              )
            }
          >
            {t('users.create')}
          </HcPrimaryButton>
        }
      >
        <div className="flex flex-col gap-hc-md">
          <HcTextField
            label={t('users.fullName')}
            required
            value={newUser.fullName}
            onChange={(e) => setNewUser({ ...newUser, fullName: e.target.value })}
          />
          <HcTextField
            label={t('common.email')}
            type="email"
            required
            value={newUser.email}
            onChange={(e) => setNewUser({ ...newUser, email: e.target.value })}
          />
          <fieldset className="flex flex-col gap-hc-sm">
            <legend className="text-hc-subtitle">{t('users.pickRoles')}</legend>
            {INTERNAL_ROLES.map((role) => (
              <HcCheckbox
                key={role}
                label={t(`roles.${role}`)}
                checked={newUser.roles.includes(role)}
                onCheckedChange={(on) =>
                  setNewUser({
                    ...newUser,
                    roles: on ? [...newUser.roles, role] : newUser.roles.filter((r) => r !== role),
                  })
                }
              />
            ))}
          </fieldset>
        </div>
      </HcDetailDrawer>

      <HcSnackbar
        open={Boolean(notice) || Boolean(failure)}
        tone={failure ? 'danger' : 'success'}
        message={failure ? (errorMessage(failure) ?? '') : (notice ?? '')}
        onClose={() => {
          setNotice(undefined);
          lock.reset();
          create.reset();
        }}
      />
    </div>
  );
}
