import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { setupServer } from 'msw/node';
import { afterAll, afterEach, beforeAll, describe, expect, it, vi } from 'vitest';
import { caregiverApi } from '@/features/caregiver-profile/api/caregiverApi';
import { renderRoute } from '@/test/renderRoute';

const server = setupServer(
  http.get('*/api/v1/me/session', () =>
    HttpResponse.json({ accountId: 'cg-1', roles: ['CAREGIVER_PENDING'], csrfToken: 't' }),
  ),
  http.get('*/api/v1/services', () =>
    HttpResponse.json([
      { id: 'medical-1', code: 'MED_001', name: 'Chăm sóc y tế', requiresMedical: true },
      { id: 'care-1', code: 'CARE_001', name: 'Chăm sóc sinh hoạt', requiresMedical: false },
    ]),
  ),
);

beforeAll(() => server.listen());
afterEach(() => {
  server.resetHandlers();
  vi.restoreAllMocks();
});
afterAll(() => server.close());

describe('CaregiverDocumentsPage (WF-N-02)', () => {
  it('uploads both license images and only selected medical service codes', async () => {
    const upload = vi.spyOn(caregiverApi, 'upload').mockResolvedValue({});
    const user = userEvent.setup();
    renderRoute('/caregiver-setup/documents');
    await user.click(await screen.findByRole('combobox', { name: 'Loại giấy tờ' }));
    await user.click(screen.getByRole('option', { name: 'Giấy phép hành nghề' }));
    await user.type(screen.getByLabelText('Số giấy tờ'), 'GPHN-123');
    await user.type(screen.getByLabelText('Cơ quan cấp giấy phép'), 'Sở Y tế');
    await user.type(screen.getByLabelText('Ngày cấp'), '2025-01-01');
    await user.type(screen.getByLabelText('Ngày hết hạn'), '2028-01-01');
    await user.click(await screen.findByRole('checkbox', { name: 'Chăm sóc y tế (MED_001)' }));
    expect(screen.queryByRole('checkbox', { name: /Chăm sóc sinh hoạt/ })).not.toBeInTheDocument();
    await user.upload(screen.getByLabelText(/Tệp giấy tờ/), new File(['front'], 'front.png', { type: 'image/png' }));
    await user.upload(
      screen.getByLabelText(/Ảnh mặt sau giấy phép/),
      new File(['back'], 'back.png', { type: 'image/png' }),
    );
    await user.click(screen.getByRole('button', { name: 'Tải giấy tờ lên' }));
    await waitFor(() => expect(upload).toHaveBeenCalledOnce());
    const body = upload.mock.calls[0]?.[1];
    expect(body).toBeDefined();
    if (!body) throw new Error('Missing upload body');
    expect(body.get('scopeServiceCodes')).toBe('MED_001');
    expect((body.get('backFile') as File).name).toBe('back.png');
  });
});
