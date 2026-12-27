import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { setupServer } from 'msw/node';
import { afterAll, afterEach, beforeAll, describe, expect, it, vi } from 'vitest';
import { renderRoute } from '@/test/renderRoute';
import { caregiverApi } from '@/features/caregiver-profile/api/caregiverApi';

const saved: Record<string, unknown>[] = [];
const server = setupServer(
  http.get('*/api/v1/me/session', () =>
    HttpResponse.json({ accountId: 'cg-1', roles: ['CAREGIVER_PENDING'], csrfToken: 't' }),
  ),
  http.get('*/api/v1/caregivers/me/profile', () =>
    HttpResponse.json({
      id: 'cg-1',
      fullName: 'Nguyễn Thị Lan',
      dateOfBirth: '1990-01-01',
      caregiverType: 'CAREGIVER',
      skills: [],
      languages: [],
      workHistory: [],
      portraitKey: null,
      ...saved.at(-1),
    }),
  ),
  http.put('*/api/v1/caregivers/me/profile', async ({ request }) => {
    const body = (await request.json()) as Record<string, unknown>;
    saved.push(body);
    return HttpResponse.json({ ...body, id: 'cg-1' });
  }),
  http.get('*/api/v1/services/skills', () =>
    HttpResponse.json([
      { skillCode: 'BASIC_ADL', name: 'Chăm sóc cơ bản', requiresMedical: false },
      { skillCode: 'POST_OP_WOUND', name: 'Thay băng', requiresMedical: true },
    ]),
  ),
);

beforeAll(() => server.listen());
afterEach(() => {
  server.resetHandlers();
  saved.length = 0;
  vi.restoreAllMocks();
});
afterAll(() => server.close());

describe('CaregiverOnboardingPage (WF-N-01)', () => {
  it('saves each wizard step and offers skills from the catalog for the chosen role', async () => {
    const user = userEvent.setup();
    renderRoute('/caregiver-setup');
    expect(await screen.findByLabelText(/Họ và tên/)).toHaveValue('Nguyễn Thị Lan');
    await user.click(screen.getByRole('button', { name: 'Lưu nháp và tiếp tục' }));
    await waitFor(() => expect(saved).toHaveLength(1));
    expect(await screen.findByText(/Bước 2\/3/)).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Lưu nháp và tiếp tục' }));
    expect(await screen.findByText(/Bước 3\/3/)).toBeInTheDocument();
    expect(await screen.findByText('Chăm sóc cơ bản')).toBeInTheDocument();
    expect(screen.queryByText('Thay băng')).not.toBeInTheDocument();
    expect(saved).toHaveLength(2);
  });

  it('saves the selected skill and uploads the portrait on the final step', async () => {
    const upload = vi.spyOn(caregiverApi, 'upload').mockResolvedValue({});
    const user = userEvent.setup();
    renderRoute('/caregiver-setup');
    await screen.findByLabelText(/Họ và tên/);
    await user.click(screen.getByRole('button', { name: 'Lưu nháp và tiếp tục' }));
    await screen.findByText(/Bước 2\/3/);
    await user.click(screen.getByRole('button', { name: 'Lưu nháp và tiếp tục' }));
    await screen.findByText(/Bước 3\/3/);
    await user.click(screen.getByRole('checkbox', { name: /Chăm sóc cơ bản/ }));
    await user.upload(
      screen.getByLabelText(/Ảnh chân dung/),
      new File(['image'], 'portrait.png', { type: 'image/png' }),
    );
    await user.click(screen.getByRole('button', { name: 'Lưu hồ sơ' }));
    await waitFor(() => expect(upload).toHaveBeenCalledOnce());
    expect(upload.mock.calls[0]?.[1].get('docType')).toBe('SELFIE');
    expect(saved.at(-1)?.skills).toEqual(['BASIC_ADL']);
  });
});
