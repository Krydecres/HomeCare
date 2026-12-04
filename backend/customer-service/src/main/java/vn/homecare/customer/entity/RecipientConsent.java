package vn.homecare.customer.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import vn.homecare.common.security.EncryptedStringConverter;

/** Care recipient or legal guardian consent evidence (DD-0041, US-02-007). */
@Entity
@Table(name = "recipient_consents")
@Getter
@Setter
@NoArgsConstructor
public class RecipientConsent extends CustomerBaseEntity {

    @Column(name = "care_recipient_id", nullable = false)
    private UUID careRecipientId;

    @Enumerated(EnumType.STRING)
    @Column(name = "consent_type", length = 30, nullable = false)
    private RecipientConsentType consentType;

    @Column(name = "granted", nullable = false)
    private boolean granted = true;

    @Column(name = "method", length = 30, nullable = false)
    private String method;

    @Column(name = "guardian_attestation", nullable = false)
    private boolean guardianAttestation;

    @Column(name = "guardian_relationship", length = 30)
    private String guardianRelationship;

    @Column(name = "policy_version", length = 20, nullable = false)
    private String policyVersion = "2026.11";

    @Column(name = "given_by", nullable = false)
    private UUID givenBy;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "document_key_enc")
    private String documentKey;

    @Column(name = "given_at", nullable = false)
    private Instant givenAt;
}
