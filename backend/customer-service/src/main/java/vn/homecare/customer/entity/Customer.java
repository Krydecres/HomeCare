package vn.homecare.customer.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import vn.homecare.common.security.EncryptedStringConverter;

/** Customer profile linked to identity-service account (DD-0025, DD-0026, US-02-001). */
@Entity
@Table(name = "customers")
@Getter
@Setter
@NoArgsConstructor
public class Customer extends CustomerBaseEntity {

    @Column(name = "account_id", nullable = false, unique = true)
    private UUID accountId;

    @Column(name = "full_name", length = 100, nullable = false)
    private String fullName;

    @Column(name = "date_of_birth")
    private LocalDate dateOfBirth;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "phone_enc")
    private String phone;

    @Column(name = "preferred_language", length = 50, nullable = false)
    private String preferredLanguage = "Tiếng Việt";

    @Column(name = "deleted_at")
    private Instant deletedAt;
}
