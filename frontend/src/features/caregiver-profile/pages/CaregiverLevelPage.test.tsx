import { screen } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { setupServer } from 'msw/node';
import { afterAll, afterEach, beforeAll, describe, expect, it } from 'vitest';
import { renderRoute } from '@/test/renderRoute';

const server = setupServer(
  http.get('*/api/v1/me/session', () =>
    HttpResponse.json({ accountId: 'cg-1', role: 'CAREGIVER', roles: ['CAREGIVER'] }),
  ),
  http.get('*/api/v1/caregivers/me/reputation', () =>
    HttpResponse.json({
      level: 'C2',
      reputationScore: 96,
      ratingAverage: 4.8,
      completedShifts: 24,
      verifiedExperienceMonths: 18,
      probation: false,
    }),
  ),
);

beforeAll(() => server.listen());
afterEach(() => server.resetHandlers());
afterAll(() => server.close());

describe('CaregiverLevelPage (WF-N-14)', () => {
  it('renders caregiver level, reputation score, rating, completed shifts and experience', async () => {
    renderRoute('/caregiver/level');
    expect(await screen.findByText('C2')).toBeInTheDocument();
    expect(screen.getByText('96')).toBeInTheDocument();
    expect(screen.getByText('4.8')).toBeInTheDocument();
    expect(screen.getByText('24')).toBeInTheDocument();
    expect(screen.getByText('18')).toBeInTheDocument();
  });
});
