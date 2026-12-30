import { ApiError, apiClient, type ProblemDetail } from '@/shared/api/apiClient';

type RuntimeResponse = { data?: unknown; error?: ProblemDetail };
type RuntimeClient = {
  GET: (path: string, init?: unknown) => Promise<RuntimeResponse>;
  POST: (path: string, init?: unknown) => Promise<RuntimeResponse>;
  PUT: (path: string, init?: unknown) => Promise<RuntimeResponse>;
};

const client = apiClient as unknown as RuntimeClient;

async function run<T>(method: keyof RuntimeClient, path: string, body?: unknown): Promise<T> {
  const response = await client[method](path, body === undefined ? undefined : { body });
  if (response.error) throw new ApiError(response.error.status ?? 500, response.error);
  return response.data as T;
}

export const caregiverApi = {
  get: <T>(path: string) => run<T>('GET', path),
  post: <T>(path: string, body?: unknown) => run<T>('POST', path, body),
  put: <T>(path: string, body: unknown) => run<T>('PUT', path, body),
  upload: <T>(path: string, body: FormData) => run<T>('POST', path, body),
};

export type CaregiverProfile = {
  id: string;
  fullName: string;
  dateOfBirth: string;
  gender?: string;
  caregiverType: string;
  title?: string;
  portraitKey?: string;
  skills: string[];
  skillSources?: Record<string, string>;
  languages?: string[];
  workHistory?: Array<{
    id: string;
    organization: string;
    department?: string;
    position?: string;
    fromDate: string;
    toDate?: string;
    referenceOneName?: string;
    referenceOnePhone?: string;
    referenceOneTitle?: string;
    referenceOneRelation?: string;
    referenceTwoName?: string;
    referenceTwoPhone?: string;
    referenceTwoTitle?: string;
    referenceTwoRelation?: string;
    status?: string;
    hasEvidence?: boolean;
  }>;
};

export type VerificationStatus = {
  caregiverId: string;
  status: string;
  missingItems: string[];
  documents: Array<{ id: string; docType: string; status: string; expiresAt?: string; rejectReason?: string }>;
  preliminaryReview: boolean;
};

export type ShiftOffer = {
  id: string;
  shiftId: string;
  serviceCode: string;
  startAt: string;
  endAt: string;
  status: string;
  expiresAt: string;
  locationSummary?: string;
  preview?: {
    wardCode: string;
    distanceKm: number | null;
    age: number | null;
    gender: string;
    mobilityLevel: string;
    infectiousPpeRequired: boolean;
    hasIndoorCamera: boolean;
    hasPets: boolean;
    livesAlone: boolean;
    grossVnd: number;
    commissionVnd: number;
    taxVnd: number;
    netVnd: number;
    incentiveVnd?: number;
  } | null;
  careRecipientId?: string | null;
};

export type Reputation = {
  caregiverId: string;
  reputationScore: number;
  level: string;
  ratingAverage: number;
  completedShifts: number;
  verifiedExperienceMonths: number;
  probation: boolean;
};
