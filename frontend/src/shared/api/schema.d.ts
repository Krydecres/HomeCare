/**
 * OpenAPI TypeScript contract for api-gateway + TV2 package services (SV05 customer, SV07 catalog, SV13 review)
 * and R-37 cross-package contract stubs (SV06 caregiver public profile, SV08 bookings/rebook, SV10 live visit,
 * SV11 tips, SV14 SOS). Regenerate against live gateway via `pnpm gen:api` once all services are merged.
 */

export interface PageMeta {
  size: number;
  number: number;
  totalElements: number;
  totalPages: number;
}

export interface Paged<T> {
  content: T[];
  page: PageMeta;
}

type JsonOk<T> = {
  responses: {
    200: { content: { 'application/json': T; '*/*': T } };
  };
};

type JsonCreated<T> = {
  responses: {
    200: { content: { 'application/json': T } };
    201: { content: { 'application/json': T } };
  };
};

type NoContent = {
  responses: {
    204: { content?: never };
  };
};

type Body<T> = {
  requestBody: {
    content: { 'application/json': T };
  };
};

export interface paths {
  '/api/v1/me/session': {
    get: {
      responses: {
        200: { content: { '*/*': components['schemas']['SessionResponse'] } };
      };
    };
  };

  // === SV05: customer-service ===
  '/api/v1/customers/me': {
    get: JsonOk<components['schemas']['CustomerProfileResponse']>;
    put: Body<components['schemas']['UpdateCustomerProfileRequest']> &
      JsonOk<components['schemas']['CustomerProfileResponse']>;
  };
  '/api/v1/customers/me/caregiver-preferences': {
    get: JsonOk<components['schemas']['CaregiverPreferenceResponse'][]>;
  };
  '/api/v1/customers/me/caregiver-preferences/{caregiverId}': {
    put: {
      parameters: { path: { caregiverId: string } };
    } & Body<components['schemas']['SetCaregiverPreferenceRequest']> &
      JsonOk<components['schemas']['CaregiverPreferenceResponse']>;
    delete: {
      parameters: { path: { caregiverId: string } };
    } & NoContent;
  };
  '/api/v1/care-recipients': {
    get: JsonOk<components['schemas']['CareRecipientSummaryResponse'][]>;
    post: Body<components['schemas']['CreateCareRecipientRequest']> &
      JsonCreated<components['schemas']['CareRecipientResponse']>;
  };
  '/api/v1/care-recipients/{id}': {
    get: {
      parameters: { path: { id: string } };
    } & JsonOk<components['schemas']['CareRecipientResponse']>;
    put: {
      parameters: { path: { id: string } };
    } & Body<components['schemas']['UpdateCareRecipientRequest']> &
      JsonOk<components['schemas']['CareRecipientResponse']>;
  };
  '/api/v1/care-recipients/{id}/health-profile': {
    get: {
      parameters: { path: { id: string } };
    } & JsonOk<components['schemas']['HealthProfileResponse']>;
    put: {
      parameters: { path: { id: string } };
    } & Body<components['schemas']['UpdateHealthProfileRequest']> &
      JsonOk<components['schemas']['HealthProfileResponse']>;
  };
  '/api/v1/care-recipients/{id}/addresses': {
    get: {
      parameters: { path: { id: string } };
    } & JsonOk<components['schemas']['CareAddressResponse'][]>;
    post: {
      parameters: { path: { id: string } };
    } & Body<components['schemas']['CreateCareAddressRequest']> &
      JsonCreated<components['schemas']['CareAddressResponse']>;
  };
  '/api/v1/care-recipients/{id}/addresses/{addressId}': {
    put: {
      parameters: { path: { id: string; addressId: string } };
    } & Body<components['schemas']['UpdateCareAddressRequest']> &
      JsonOk<components['schemas']['CareAddressResponse']>;
  };
  '/api/v1/care-recipients/{id}/emergency-contacts': {
    get: {
      parameters: { path: { id: string } };
    } & JsonOk<components['schemas']['EmergencyContactResponse'][]>;
    put: {
      parameters: { path: { id: string } };
    } & Body<components['schemas']['ReplaceEmergencyContactsRequest']> &
      JsonOk<components['schemas']['EmergencyContactResponse'][]>;
  };
  '/api/v1/care-recipients/{id}/guardian-invitations': {
    get: {
      parameters: { path: { id: string } };
    } & JsonOk<components['schemas']['GuardianshipResponse'][]>;
    post: {
      parameters: { path: { id: string } };
    } & Body<components['schemas']['InviteGuardianRequest']> &
      JsonCreated<components['schemas']['GuardianshipResponse']>;
  };
  '/api/v1/care-recipients/{id}/guardian-invitations/{guardianshipId}': {
    delete: {
      parameters: { path: { id: string; guardianshipId: string } };
    } & NoContent;
  };
  '/api/v1/guardian-invitations/{token}/accept': {
    post: {
      parameters: { path: { token: string } };
    } & JsonOk<components['schemas']['GuardianshipResponse']>;
  };
  '/api/v1/care-recipients/{id}/consents': {
    get: {
      parameters: { path: { id: string } };
    } & JsonOk<components['schemas']['RecipientConsentResponse'][]>;
    post: {
      parameters: { path: { id: string } };
    } & Body<components['schemas']['RecordRecipientConsentRequest']> &
      JsonCreated<components['schemas']['RecipientConsentResponse']>;
  };
  '/api/v1/care-recipients/{id}/matching-preferences': {
    get: {
      parameters: { path: { id: string } };
    } & JsonOk<components['schemas']['MatchingPreferencesResponse']>;
    put: {
      parameters: { path: { id: string } };
    } & Body<components['schemas']['UpdateMatchingPreferencesRequest']> &
      JsonOk<components['schemas']['MatchingPreferencesResponse']>;
  };
  '/api/v1/elder/home': {
    get: JsonOk<components['schemas']['ElderHomeResponse']>;
  };

  // === SV07: catalog-service ===
  '/api/v1/services': {
    get: {
      parameters?: { query?: { category?: string; wardCode?: string; requiresMedical?: boolean } };
    } & JsonOk<components['schemas']['CareServiceSummaryResponse'][]>;
  };
  '/api/v1/services/{id}': {
    get: {
      parameters: { path: { id: string } };
    } & JsonOk<components['schemas']['CareServiceDetailResponse']>;
  };
  '/api/v1/packages': {
    get: {
      parameters?: { query?: { careServiceId?: string } };
    } & JsonOk<components['schemas']['ServicePackageResponse'][]>;
  };
  '/api/v1/service-areas': {
    get: JsonOk<components['schemas']['ServiceAreaResponse'][]>;
  };
  '/api/v1/service-areas/{wardCode}/interest': {
    post: {
      parameters: { path: { wardCode: string } };
    } & Body<components['schemas']['RegisterAreaInterestRequest']> &
      JsonCreated<components['schemas']['AreaInterestResponse']>;
  };
  '/api/v1/hospitals': {
    get: {
      parameters?: { query?: { wardCode?: string } };
    } & JsonOk<components['schemas']['HospitalResponse'][]>;
  };
  '/api/v1/promotions/validate': {
    post: Body<components['schemas']['ValidatePromotionRequest']> &
      JsonOk<components['schemas']['PromotionValidationResponse']>;
  };
  '/api/v1/admin/services': {
    get: JsonOk<components['schemas']['CareServiceSummaryResponse'][]>;
    post: Body<components['schemas']['UpsertCareServiceRequest']> &
      JsonCreated<components['schemas']['CareServiceDetailResponse']>;
  };
  '/api/v1/admin/services/{id}': {
    get: {
      parameters: { path: { id: string } };
    } & JsonOk<components['schemas']['CareServiceDetailResponse']>;
    put: {
      parameters: { path: { id: string } };
    } & Body<components['schemas']['UpsertCareServiceRequest']> &
      JsonOk<components['schemas']['CareServiceDetailResponse']>;
  };
  '/api/v1/admin/services/{id}/prices': {
    put: {
      parameters: { path: { id: string } };
    } & Body<components['schemas']['UpdateServicePricesRequest']> &
      JsonOk<components['schemas']['ServicePriceResponse'][]>;
  };
  '/api/v1/admin/surcharges': {
    get: JsonOk<components['schemas']['SurchargeResponse'][]>;
    put: Body<components['schemas']['UpdateSurchargesRequest']> &
      JsonOk<components['schemas']['SurchargeResponse'][]>;
  };
  '/api/v1/admin/packages': {
    get: JsonOk<components['schemas']['ServicePackageResponse'][]>;
    post: Body<components['schemas']['UpsertServicePackageRequest']> &
      JsonCreated<components['schemas']['ServicePackageResponse']>;
  };
  '/api/v1/admin/service-areas/{wardCode}': {
    put: {
      parameters: { path: { wardCode: string } };
    } & Body<components['schemas']['UpsertServiceAreaRequest']> &
      JsonOk<components['schemas']['ServiceAreaResponse']>;
  };
  '/api/v1/admin/hospitals': {
    get: JsonOk<components['schemas']['HospitalResponse'][]>;
    post: Body<components['schemas']['UpsertHospitalRequest']> &
      JsonCreated<components['schemas']['HospitalResponse']>;
  };
  '/api/v1/admin/policies': {
    get: JsonOk<components['schemas']['PolicyVersionResponse'][]>;
    post: Body<components['schemas']['CreatePolicyVersionRequest']> &
      JsonCreated<components['schemas']['PolicyVersionResponse']>;
  };
  '/api/v1/admin/promotions': {
    get: JsonOk<components['schemas']['PromotionResponse'][]>;
    post: Body<components['schemas']['UpsertPromotionRequest']> &
      JsonCreated<components['schemas']['PromotionResponse']>;
  };

  // === SV13: review-service ===
  '/api/v1/reviews': {
    post: Body<components['schemas']['CreateReviewRequest']> &
      JsonCreated<components['schemas']['ReviewResponse']>;
  };
  '/api/v1/reviews/{id}': {
    put: {
      parameters: { path: { id: string } };
    } & Body<components['schemas']['UpdateReviewRequest']> &
      JsonOk<components['schemas']['ReviewResponse']>;
  };
  '/api/v1/reviews/{id}/report': {
    post: {
      parameters: { path: { id: string } };
    } & Body<components['schemas']['ReportReviewRequest']> &
      JsonOk<components['schemas']['ReviewResponse']>;
  };
  '/api/v1/caregivers/{caregiverId}/reviews': {
    get: {
      parameters: { path: { caregiverId: string }; query?: { page?: number; size?: number } };
    } & JsonOk<Paged<components['schemas']['ReviewResponse']>>;
  };
  '/api/v1/reviews/reputation/{caregiverId}': {
    get: {
      parameters: { path: { caregiverId: string } };
    } & JsonOk<components['schemas']['ReputationScoreResponse']>;
  };
  '/api/v1/complaints': {
    get: {
      parameters?: { query?: { status?: string; category?: string; page?: number; size?: number } };
    } & JsonOk<Paged<components['schemas']['ComplaintResponse']>>;
    post: Body<components['schemas']['CreateComplaintRequest']> &
      JsonCreated<components['schemas']['ComplaintResponse']>;
  };
  '/api/v1/complaints/{id}': {
    get: {
      parameters: { path: { id: string } };
    } & JsonOk<components['schemas']['ComplaintResponse']>;
  };
  '/api/v1/complaints/{id}/responses': {
    post: {
      parameters: { path: { id: string } };
    } & Body<components['schemas']['RespondComplaintRequest']> &
      JsonOk<components['schemas']['ComplaintResponse']>;
  };
  '/api/v1/disputes/{id}': {
    get: {
      parameters: { path: { id: string } };
    } & JsonOk<components['schemas']['DisputeResponse']>;
  };
  '/api/v1/disputes/{id}/resolution': {
    post: {
      parameters: { path: { id: string } };
    } & Body<components['schemas']['ResolveDisputeRequest']> &
      JsonOk<components['schemas']['DisputeResponse']>;
  };
  '/api/v1/disputes/{id}/appeal': {
    post: {
      parameters: { path: { id: string } };
    } & Body<components['schemas']['AppealDisputeRequest']> &
      JsonOk<components['schemas']['DisputeResponse']>;
  };
  '/api/v1/admin/review-moderation': {
    get: {
      parameters?: { query?: { page?: number; size?: number } };
    } & JsonOk<Paged<components['schemas']['ReviewModerationItemResponse']>>;
  };
  '/api/v1/admin/reviews/{id}/moderation': {
    post: {
      parameters: { path: { id: string } };
    } & Body<components['schemas']['ModerateReviewRequest']> &
      JsonOk<components['schemas']['ReviewResponse']>;
  };

  // === R-37 Cross-package contracts consumed by TV2 pages ===
  '/api/v1/bookings': {
    get: {
      parameters?: { query?: { page?: number; size?: number; status?: string } };
    } & JsonOk<Paged<components['schemas']['BookingSummaryResponse']>>;
  };
  '/api/v1/bookings/{id}/rebook': {
    post: {
      parameters: { path: { id: string } };
    } & Body<{ startTime: string }> &
      JsonOk<{ quoteId: string; totalAmountVnd: number }>;
  };
  '/api/v1/caregivers/{id}/public-profile': {
    get: {
      parameters: { path: { id: string } };
    } & JsonOk<components['schemas']['CaregiverPublicProfileResponse']>;
  };
  '/api/v1/tips': {
    post: Body<{ shiftId: string; amountVnd: number; note?: string }> &
      JsonCreated<{ id: string; amountVnd: number }>;
  };
  '/api/v1/sos': {
    post: Body<{ careRecipientId?: string; shiftId?: string; silent?: boolean; note?: string }> &
      JsonCreated<{ id: string; status: string }>;
  };
  '/api/v1/shifts/{shiftId}/visit/live': {
    get: {
      parameters: { path: { shiftId: string } };
    } & JsonOk<components['schemas']['LiveVisitEvidenceView']>;
  };
}

export type webhooks = Record<string, never>;

export interface components {
  schemas: {
    SessionResponse: {
      accountId?: string;
      fullName?: string;
      roles?: string[];
      partnerOrgId?: string;
      csrfToken?: string;
    };

    // SV05
    CustomerProfileResponse: {
      id: string;
      accountId: string;
      fullName: string;
      dateOfBirth?: string;
      phoneMasked?: string;
      preferredLanguage: string;
      createdAt: string;
    };
    UpdateCustomerProfileRequest: {
      fullName: string;
      dateOfBirth?: string;
      phone?: string;
      preferredLanguage?: string;
    };
    CareRecipientSummaryResponse: {
      id: string;
      fullName: string;
      dateOfBirth: string;
      gender: 'MALE' | 'FEMALE' | 'OTHER';
      relationship: string;
      recipientType: 'ELDERLY' | 'PATIENT' | 'NEWBORN' | 'POSTPARTUM_MOTHER';
      mobilityLevel: 'SELF_SUFFICIENT' | 'ASSISTED' | 'BEDRIDDEN';
      cognitiveStatus: 'ALERT' | 'IMPAIRED' | 'DEMENTIA';
      dependencyLevel: 'INDEPENDENT' | 'PARTIAL' | 'FULL';
      livesAlone: boolean;
      requiresTwoCaregiversWarning: boolean;
      guardianRole: 'OWNER' | 'MANAGER' | 'VIEWER';
      primaryWardCode?: string;
      readyForBooking: boolean;
    };
    CreateCareRecipientRequest: {
      fullName: string;
      dateOfBirth: string;
      gender: 'MALE' | 'FEMALE' | 'OTHER';
      relationship: string;
      recipientType?: 'ELDERLY' | 'PATIENT' | 'NEWBORN' | 'POSTPARTUM_MOTHER';
      mobilityLevel: 'SELF_SUFFICIENT' | 'ASSISTED' | 'BEDRIDDEN';
      cognitiveStatus: 'ALERT' | 'IMPAIRED' | 'DEMENTIA';
      dependencyLevel?: 'INDEPENDENT' | 'PARTIAL' | 'FULL';
      livesAlone?: boolean;
      weightKg?: number;
      heightCm?: number;
      preferredLanguage?: string;
      hobbies?: string;
      avatarKey?: string;
      motherRecipientId?: string;
      newbornDetails?: Record<string, unknown>;
      wardCode?: string;
    };
    UpdateCareRecipientRequest: components['schemas']['CreateCareRecipientRequest'] & {
      elderAccountId?: string;
      bloodType?: string;
      preferredHospitalName?: string;
      preferredHospitalAddress?: string;
      bhytNumber?: string;
    };
    HealthProfileResponse: {
      id: string;
      careRecipientId: string;
      conditions?: string;
      allergies?: string;
      medications?: string;
      mobilityNotes?: string;
      medicalDevices: string[];
      riskFlags: string[];
      infectiousPpeRequired: boolean;
      infectiousDiscloseName: boolean;
      infectiousDetail?: string;
      familyWishes?: string;
      dischargeDocumentKeys: string[];
      profileVersion: number;
      updatedAt: string;
    };
    UpdateHealthProfileRequest: {
      conditions?: string;
      allergies?: string;
      medications?: string;
      mobilityNotes?: string;
      medicalDevices?: string[];
      riskFlags?: string[];
      infectiousPpeRequired?: boolean;
      infectiousDiscloseName?: boolean;
      infectiousDetail?: string;
      familyWishes?: string;
      dischargeDocumentKeys?: string[];
    };
    CareAddressResponse: {
      id: string;
      careRecipientId: string;
      locationType: 'HOME' | 'HOSPITAL';
      provinceCode?: string;
      provinceName?: string;
      wardCode: string;
      wardName?: string;
      addressLine?: string;
      latitude?: number;
      longitude?: number;
      entranceNotes?: string;
      hasPets: boolean;
      hasIndoorCamera: boolean;
      hasCohabitants: boolean;
      hospitalId?: string;
      hospitalName?: string;
      department?: string;
      floor?: string;
      room?: string;
      bed?: string;
      accessNotes?: string;
      requiresWardRegistration: boolean;
      serviceAreaActive: boolean;
      serviceAreaWarning?: string;
      defaultAddress: boolean;
    };
    CreateCareAddressRequest: {
      locationType: 'HOME' | 'HOSPITAL';
      provinceCode?: string;
      provinceName?: string;
      wardCode: string;
      wardName?: string;
      addressLine?: string;
      latitude?: number;
      longitude?: number;
      entranceNotes?: string;
      hasPets?: boolean;
      hasIndoorCamera?: boolean;
      hasCohabitants?: boolean;
      hospitalId?: string;
      department?: string;
      floor?: string;
      room?: string;
      bed?: string;
      accessNotes?: string;
      requiresWardRegistration?: boolean;
      defaultAddress?: boolean;
    };
    UpdateCareAddressRequest: components['schemas']['CreateCareAddressRequest'];
    EmergencyContactResponse: {
      id: string;
      fullName: string;
      relationship: string;
      phone: string;
      phoneMasked: string;
      provinceCode?: string;
      priority: number;
      hasHouseKey: boolean;
    };
    ReplaceEmergencyContactsRequest: {
      contacts: Array<{
        fullName: string;
        relationship: string;
        phone: string;
        provinceCode?: string;
        priority: number;
        hasHouseKey?: boolean;
      }>;
    };
    GuardianshipResponse: {
      id: string;
      careRecipientId: string;
      customerId?: string;
      guardianFullName?: string;
      invitedPhoneMasked?: string;
      guardianRole: 'OWNER' | 'MANAGER' | 'VIEWER';
      notifyShifts: boolean;
      inviteToken?: string;
      invitedAt: string;
      expiresAt?: string;
      acceptedAt?: string;
    };
    InviteGuardianRequest: {
      phone: string;
      guardianRole: 'OWNER' | 'MANAGER' | 'VIEWER';
      notifyShifts?: boolean;
    };
    RecipientConsentResponse: {
      id: string;
      careRecipientId: string;
      consentType: 'CARE' | 'PHOTO' | 'DATA_SHARING';
      granted: boolean;
      method: string;
      guardianAttestation: boolean;
      guardianRelationship?: string;
      policyVersion: string;
      givenBy: string;
      givenAt: string;
    };
    RecordRecipientConsentRequest: {
      consentType: 'CARE' | 'PHOTO' | 'DATA_SHARING';
      granted?: boolean;
      method: 'OTP' | 'GUARDIAN_ATTESTATION' | 'FIRST_SHIFT_SIGNATURE';
      guardianAttestation?: boolean;
      guardianRelationship?: string;
      policyVersion?: string;
      documentKey?: string;
    };
    CaregiverPreferenceResponse: {
      id: string;
      caregiverId: string;
      careRecipientId?: string;
      preference: 'FAVORITE' | 'BLOCKED';
      reason?: string;
      updatedAt: string;
    };
    SetCaregiverPreferenceRequest: {
      preference: 'FAVORITE' | 'BLOCKED';
      careRecipientId?: string;
      reason?: string;
    };
    MatchingPreferencesResponse: {
      careRecipientId: string;
      preferences: Record<string, unknown>;
      requiredCriteriaCount: number;
      mayReduceCandidatesWarning: boolean;
      warningMessages: string[];
    };
    UpdateMatchingPreferencesRequest: {
      caregiverGender?: 'MALE' | 'FEMALE' | 'ANY';
      genderPriority?: 'REQUIRED' | 'PREFERRED';
      preferredLanguage?: string;
      languagePriority?: 'REQUIRED' | 'PREFERRED';
      nonSmoking?: boolean;
      nonSmokingPriority?: 'REQUIRED' | 'PREFERRED';
      conditionExperiences?: string[];
      experiencePriority?: 'REQUIRED' | 'PREFERRED';
      extraCriteria?: Record<string, unknown>;
    };
    ElderHomeResponse: {
      careRecipientId: string;
      elderFullName: string;
      upcomingShiftId?: string;
      caregiverFullName: string;
      caregiverAvatarUrl?: string;
      arrivalTime?: string;
      familyContactName: string;
      familyContactPhone: string;
      emergencyHotline: string;
    };
    CareRecipientResponse: {
      id: string;
      ownerCustomerId: string;
      fullName: string;
      dateOfBirth: string;
      gender: 'MALE' | 'FEMALE' | 'OTHER';
      relationship: string;
      recipientType: 'ELDERLY' | 'PATIENT' | 'NEWBORN' | 'POSTPARTUM_MOTHER';
      mobilityLevel: 'SELF_SUFFICIENT' | 'ASSISTED' | 'BEDRIDDEN';
      cognitiveStatus: 'ALERT' | 'IMPAIRED' | 'DEMENTIA';
      dependencyLevel: 'INDEPENDENT' | 'PARTIAL' | 'FULL';
      livesAlone: boolean;
      weightKg?: number;
      heightCm?: number;
      preferredLanguage?: string;
      hobbies?: string;
      avatarKey?: string;
      elderAccountId?: string;
      motherRecipientId?: string;
      newbornDetails?: Record<string, unknown>;
      bloodType?: string;
      preferredHospitalName?: string;
      preferredHospitalAddress?: string;
      bhytNumberMasked?: string;
      requiresTwoCaregiversWarning: boolean;
      highDependencyAloneSuggestion: boolean;
      safetyProtocols: string[];
      healthProfile?: components['schemas']['HealthProfileResponse'];
      addresses: components['schemas']['CareAddressResponse'][];
      emergencyContacts: components['schemas']['EmergencyContactResponse'][];
      createdAt: string;
      updatedAt: string;
    };

    // SV07
    CareServiceSummaryResponse: {
      id: string;
      code: string;
      name: string;
      category: string;
      requiresMedical: boolean;
      requiresPrescription: boolean;
      staffType: 'CARE_WORKER' | 'NURSE';
      minLevel: string;
      minDurationHours: number;
      requiredStaffCount: number;
      startingPriceVnd: number;
      startingPriceUnit: string;
      allowedWardCodes: string[];
      description?: string;
      visible: boolean;
    };
    ServicePriceResponse: {
      id: string;
      careServiceId: string;
      priceUnit: 'HOUR' | 'SHIFT_12H' | 'SHIFT_24H' | 'DAY';
      caregiverLevel: string;
      wardCode?: string;
      priceVnd: number;
      effectiveFrom: string;
      effectiveTo?: string;
    };
    SurchargeResponse: {
      id: string;
      surchargeType: 'NIGHT' | 'WEEKEND' | 'HOLIDAY' | 'URGENT' | 'TWO_STAFF';
      rateBps: number;
      flatAmountVnd: number;
      rule: Record<string, unknown>;
      active: boolean;
    };
    ServicePackageResponse: {
      id: string;
      code: string;
      name: string;
      careServiceId: string;
      careServiceName: string;
      sessionCount: number;
      hoursPerSession: number;
      validityDays: number;
      discountBps: number;
      paymentCycle: 'PREPAID' | 'WEEKLY';
      refundPolicyNote?: string;
      visible: boolean;
    };
    CareServiceDetailResponse: components['schemas']['CareServiceSummaryResponse'] & {
      requiredSkills: string[];
      includedTasks: string[];
      excludedTasks: string[];
      suppliesPreparedBy: string;
      prices: components['schemas']['ServicePriceResponse'][];
      surcharges: components['schemas']['SurchargeResponse'][];
      packages: components['schemas']['ServicePackageResponse'][];
    };
    UpsertCareServiceRequest: {
      code: string;
      name: string;
      category: string;
      requiresMedical: boolean;
      staffType: 'CARE_WORKER' | 'NURSE';
      minLevel: string;
      requiredSkills?: string[];
      includedTasks?: string[];
      excludedTasks?: string[];
      suppliesPreparedBy: string;
      minDurationHours: number;
      requiredStaffCount: number;
      requiresPrescription: boolean;
      allowedWardCodes?: string[];
      description?: string;
      visible: boolean;
    };
    UpdateServicePricesRequest: {
      prices: Array<{
        priceUnit: 'HOUR' | 'SHIFT_12H' | 'SHIFT_24H' | 'DAY';
        caregiverLevel: string;
        wardCode?: string;
        priceVnd: number;
        effectiveFrom: string;
        effectiveTo?: string;
      }>;
    };
    UpdateSurchargesRequest: {
      surcharges: Array<{
        surchargeType: 'NIGHT' | 'WEEKEND' | 'HOLIDAY' | 'URGENT' | 'TWO_STAFF';
        rateBps: number;
        flatAmountVnd: number;
        rule?: Record<string, unknown>;
        active: boolean;
      }>;
    };
    UpsertServicePackageRequest: {
      id?: string;
      code: string;
      name: string;
      careServiceId: string;
      sessionCount: number;
      hoursPerSession: number;
      validityDays: number;
      discountBps: number;
      paymentCycle: 'PREPAID' | 'WEEKLY';
      refundPolicyNote?: string;
      visible: boolean;
    };
    ServiceAreaResponse: {
      id: string;
      wardCode: string;
      provinceCode: string;
      provinceName: string;
      name: string;
      status: 'ACTIVE' | 'COMING_SOON' | 'SUSPENDED';
      centerLat?: number;
      centerLng?: number;
      radiusMeters: number;
      boundaryGeojson?: string;
      suspensionReason?: string;
      suspendedUntil?: string;
      emergencySuspension: boolean;
      waitlistCount: number;
    };
    UpsertServiceAreaRequest: {
      provinceCode: string;
      provinceName: string;
      name: string;
      status: 'ACTIVE' | 'COMING_SOON' | 'SUSPENDED';
      centerLat?: number;
      centerLng?: number;
      radiusMeters: number;
      boundaryGeojson?: string;
      suspensionReason?: string;
      suspendedUntil?: string;
      emergencySuspension: boolean;
    };
    RegisterAreaInterestRequest: {
      careServiceCode?: string;
      note?: string;
    };
    AreaInterestResponse: {
      id: string;
      wardCode: string;
      careServiceCode?: string;
      createdAt: string;
    };
    HospitalResponse: {
      id: string;
      code: string;
      name: string;
      wardCode: string;
      address: string;
      latitude: number;
      longitude: number;
      geofenceRadiusMeters: number;
      geofenceGeojson?: string;
      visitingHours?: string;
      notes?: string;
      visible: boolean;
    };
    UpsertHospitalRequest: {
      id?: string;
      code: string;
      name: string;
      wardCode: string;
      address: string;
      latitude: number;
      longitude: number;
      geofenceRadiusMeters: number;
      geofenceGeojson?: string;
      visitingHours?: string;
      notes?: string;
      visible: boolean;
    };
    PolicyVersionResponse: {
      id: string;
      policyVersion: number;
      cancelRules: Record<string, number>;
      commissionBpsByLevel: Record<string, number>;
      defaultHospitalShareBps: number;
      platformFeeVnd: number;
      noShowFeeVnd: number;
      payoutHoldHours: number;
      operationalParams: Record<string, number>;
      effectiveFrom: string;
      status: 'DRAFT' | 'ACTIVE' | 'EXPIRED';
      createdBy?: string;
      changeNote?: string;
      createdAt: string;
    };
    CreatePolicyVersionRequest: {
      cancelRules: Record<string, number>;
      commissionBpsByLevel: Record<string, number>;
      defaultHospitalShareBps: number;
      platformFeeVnd: number;
      noShowFeeVnd: number;
      payoutHoldHours: number;
      operationalParams?: Record<string, number>;
      effectiveFrom: string;
      changeNote?: string;
    };
    PromotionResponse: {
      id: string;
      code: string;
      name: string;
      discountType: 'PERCENT' | 'AMOUNT';
      discountValue: number;
      maxDiscountVnd?: number;
      minOrderVnd: number;
      maxUses: number;
      usedCount: number;
      onePerAccount: boolean;
      compensationVoucher: boolean;
      targetAccountId?: string;
      validFrom: string;
      validTo: string;
      active: boolean;
    };
    UpsertPromotionRequest: {
      id?: string;
      code: string;
      name: string;
      discountType: 'PERCENT' | 'AMOUNT';
      discountValue: number;
      maxDiscountVnd?: number;
      minOrderVnd: number;
      maxUses: number;
      onePerAccount: boolean;
      compensationVoucher: boolean;
      targetAccountId?: string;
      validFrom: string;
      validTo: string;
      active: boolean;
    };
    ValidatePromotionRequest: {
      code: string;
      orderAmountVnd: number;
    };
    PromotionValidationResponse: {
      code: string;
      valid: boolean;
      discountAmountVnd: number;
      finalAmountVnd: number;
      platformBorne: boolean;
      message: string;
    };

    // SV13
    CreateReviewRequest: {
      shiftId: string;
      targetType: 'CAREGIVER' | 'CUSTOMER';
      targetId: string;
      rating: number;
      punctualityRating?: number;
      skillRating?: number;
      attitudeRating?: number;
      hygieneRating?: number;
      lowRatingReasons?: string[];
      conditionMismatch?: boolean;
      safetyFlags?: string[];
      comment?: string;
      deviceFingerprint?: string;
    };
    UpdateReviewRequest: {
      rating: number;
      punctualityRating?: number;
      skillRating?: number;
      attitudeRating?: number;
      hygieneRating?: number;
      lowRatingReasons?: string[];
      comment?: string;
    };
    ReportReviewRequest: {
      reason: string;
    };
    ReviewResponse: {
      id: string;
      shiftId: string;
      reviewerDisplayMasked: string;
      targetType: 'CAREGIVER' | 'CUSTOMER';
      targetId: string;
      rating: number;
      punctualityRating?: number;
      skillRating?: number;
      attitudeRating?: number;
      hygieneRating?: number;
      lowRatingReasons: string[];
      conditionMismatch: boolean;
      safetyFlags: string[];
      comment?: string;
      status: 'PUBLISHED' | 'PENDING_MODERATION' | 'HIDDEN';
      suggestComplaint: boolean;
      createdAt: string;
      updatedAt: string;
    };
    ReputationScoreResponse: {
      caregiverId: string;
      score: number;
      components: Record<string, unknown>;
      history: Array<Record<string, unknown>>;
      belowThresholdWarning: boolean;
      updatedAt: string;
    };
    CreateComplaintRequest: {
      shiftId?: string;
      targetCaregiverId?: string;
      category:
        | 'QUALITY'
        | 'LATE'
        | 'ATTITUDE'
        | 'PROPERTY_LOSS'
        | 'SAFETY'
        | 'EXTRA_CHARGE'
        | 'OFF_PLATFORM_DEAL';
      description: string;
      evidenceKeys?: string[];
    };
    RespondComplaintRequest: {
      message: string;
      attachmentKeys?: string[];
    };
    ComplaintResponse: {
      id: string;
      shiftId?: string;
      complainantAccountId: string;
      targetCaregiverId?: string;
      category: string;
      description: string;
      evidenceKeys: string[];
      status: 'OPEN' | 'AWAITING_RESPONSE' | 'IN_DISPUTE' | 'RESOLVED' | 'REJECTED';
      priority: 'NORMAL' | 'HIGH' | 'URGENT';
      slaDueAt: string;
      caregiverResponseDueAt?: string;
      responses: Array<{
        actorAccountId?: string;
        role?: string;
        message?: string;
        respondedAt?: string;
      }>;
      offPlatformStrikeNumber?: number;
      rewardVoucherEligible: boolean;
      createdAt: string;
      updatedAt: string;
    };
    ResolveDisputeRequest: {
      decision: 'REJECTED' | 'PARTIAL_REFUND' | 'FULL_REFUND' | 'WARNING' | 'SUSPEND' | 'REVOKE';
      refundAmountVnd: number;
      decisionNote: string;
    };
    AppealDisputeRequest: {
      appealNote: string;
    };
    DisputeResponse: {
      id: string;
      complaintId: string;
      shiftId?: string;
      amountVnd: number;
      decision: string;
      decisionNote: string;
      resolvedBy: string;
      resolvedAt: string;
      customerAppealed: boolean;
      caregiverAppealed: boolean;
      appealNote?: string;
    };
    ReviewModerationItemResponse: {
      id: string;
      shiftId: string;
      reviewerDisplayMasked: string;
      targetType: string;
      targetId: string;
      rating: number;
      comment?: string;
      status: 'PUBLISHED' | 'PENDING_MODERATION' | 'HIDDEN';
      reportedByCaregiver: boolean;
      reportReason?: string;
      anomalyFlagged: boolean;
      moderationNote?: string;
      createdAt: string;
    };
    ModerateReviewRequest: {
      status: 'PUBLISHED' | 'HIDDEN';
      reason: string;
    };

    // R-37 Cross-package DTOs
    BookingSummaryResponse: {
      id: string;
      bookingCode: string;
      serviceName: string;
      recipientName: string;
      caregiverName?: string;
      caregiverId?: string;
      shiftId?: string;
      startTime: string;
      endTime: string;
      totalAmountVnd: number;
      status: 'PENDING_PAYMENT' | 'MATCHING' | 'CONFIRMED' | 'IN_PROGRESS' | 'COMPLETED' | 'CANCELLED';
    };
    CaregiverPublicProfileResponse: {
      id: string;
      fullName: string;
      avatarUrl?: string;
      staffType: 'CARE_WORKER' | 'NURSE';
      level: string;
      verified: boolean;
      verifiedYearsExperience: number;
      partnerHospitalName?: string;
      averageRating: number;
      reviewCount: number;
      skills: string[];
      bio?: string;
    };
    LiveVisitEvidenceView: {
      shiftId: string;
      checkInAt?: string;
      checkOutAt?: string;
      checkInDistanceMeters?: number;
      selfieVerified?: boolean;
      completedTasksCount?: number;
      totalTasksCount?: number;
      summaryNote?: string;
    };
  };
  responses: never;
  parameters: never;
  requestBodies: never;
  headers: never;
  pathItems: never;
}

export type $defs = Record<string, never>;
export type operations = Record<string, never>;
