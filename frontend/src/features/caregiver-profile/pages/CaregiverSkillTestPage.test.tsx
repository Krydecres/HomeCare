import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { setupServer } from 'msw/node';
import { afterAll, afterEach, beforeAll, describe, expect, it, vi } from 'vitest';
import { renderRoute } from '@/test/renderRoute';

vi.mock('@/app/auth/useSession', () => ({
  useSession: () => ({
    data: { accountId: 'caregiver-1', fullName: 'Nhân viên', roles: ['CAREGIVER_PENDING'] },
    isPending: false,
    isError: false,
    refetch: vi.fn(),
  }),
}));

const submitted: unknown[] = [];
const questions = Array.from({ length: 5 }, (_, index) => ({
  id: `q${index}`,
  topicCode: 'FIRST_AID',
  prompt: `Tình huống ${index + 1}`,
  options: [
    { id: 'a', label: `Đúng ${index + 1}` },
    { id: 'b', label: `Sai ${index + 1}` },
  ],
}));
const server = setupServer(
  http.get('*/api/v1/me/session', () =>
    HttpResponse.json({ accountId: 'caregiver-1', fullName: 'Nhân viên', roles: ['CAREGIVER_PENDING'] }),
  ),
  http.get('*/api/v1/caregivers/tests', () =>
    HttpResponse.json([
      { testCode: 'TEST_FIRST_AID', version: 1, questionCount: 6, passingScore: 80, timeLimitMinutes: 20 },
    ]),
  ),
  http.get('*/api/v1/caregivers/training-courses', () => HttpResponse.json([])),
  http.get('*/api/v1/caregivers/me/interview-slots', () => HttpResponse.json([])),
  http.post('*/api/v1/caregivers/me/tests/TEST_FIRST_AID/sessions', () =>
    HttpResponse.json(
      { sessionId: 'session-1', testCode: 'TEST_FIRST_AID', expiresAt: '2026-12-24T10:20:00Z', questions },
      { status: 201 },
    ),
  ),
  http.post('*/api/v1/caregivers/me/tests/TEST_FIRST_AID/attempts', async ({ request }) => {
    submitted.push({ url: request.url, body: await request.json() });
    return HttpResponse.json({ score: 80, passed: true, badges: ['TEST_FIRST_AID'] });
  }),
);

beforeAll(() => server.listen());
afterEach(() => {
  server.resetHandlers();
  submitted.length = 0;
});
afterAll(() => server.close());

describe('CaregiverSkillTestPage (WF-N-04)', () => {
  it('starts a timed test and submits answers through API-SV06-007', async () => {
    const user = userEvent.setup();
    renderRoute('/caregiver-setup/tests');
    expect(await screen.findByText('Sơ cứu')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Bắt đầu' }));
    expect(await screen.findByText(/Tình huống 1/)).toBeInTheDocument();
    for (let index = 0; index < 5; index++) {
      await user.click(screen.getByRole('radio', { name: `Đúng ${index + 1}` }));
    }
    await user.click(screen.getByRole('button', { name: 'Nộp bài' }));
    await waitFor(() => expect(submitted).toHaveLength(1));
    expect(submitted[0]).toEqual({
      url: expect.stringContaining('sessionId=session-1'),
      body: { answers: { q0: 'a', q1: 'a', q2: 'a', q3: 'a', q4: 'a' } },
    });
    expect(await screen.findByText('Điểm: 80%')).toBeInTheDocument();
    expect(screen.getByText('Đã kiểm tra: Sơ cứu')).toBeInTheDocument();
  });
});
