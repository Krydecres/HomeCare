import { c5Request } from '@/shared/api/c5Client';

export type SuggestedCaregiver = {
  caregiverId: string;
  caregiverType: string;
  level: string;
  ratingAverage: number;
  distanceKm: number;
  matchedSkills: string[];
  verified: boolean;
};

export type SelectedOffer = {
  id: string;
  status: 'SENT' | 'ACCEPTED' | 'DECLINED' | 'EXPIRED' | 'CANCELLED';
  expiresAt: string;
};

export const customerSelectionApi = {
  suggestions: (bookingId: string) =>
    c5Request<SuggestedCaregiver[]>(`/api/v1/bookings/${bookingId}/suggested-caregivers`),
  selectedOffer: (bookingId: string) =>
    c5Request<SelectedOffer>(`/api/v1/bookings/${bookingId}/selected-caregiver/offer`),
  select: (bookingId: string, caregiverId: string) =>
    c5Request<SelectedOffer>(`/api/v1/bookings/${bookingId}/selected-caregiver`, {
      method: 'POST',
      body: JSON.stringify({ caregiverId }),
    }),
};
