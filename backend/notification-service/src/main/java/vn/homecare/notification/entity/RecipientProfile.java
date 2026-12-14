package vn.homecare.notification.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.Getter;

/**
 * Who an account is for broadcasting (DD-0145, US-13-007): roles, ward and services, built from events only (no call to
 * other services' databases, R-07). Lists are stored as comma-separated text.
 */
@Entity
@Table(name = "recipient_profiles")
@Getter
public class RecipientProfile {

    @Id
    @Column(name = "account_id", nullable = false, updatable = false)
    private UUID accountId;

    @Column(name = "roles", nullable = false, length = 200)
    private String roles = "";

    @Column(name = "ward_code", length = 10)
    private String wardCode;

    @Column(name = "care_service_ids", nullable = false, length = 800)
    private String careServiceIds = "";

    @Column(name = "active", nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    protected RecipientProfile() {}

    public RecipientProfile(UUID accountId, Instant at) {
        this.accountId = accountId;
        this.createdAt = at;
        this.updatedAt = at;
    }

    public Set<String> roleSet() {
        return split(roles);
    }

    public Set<String> careServiceSet() {
        return split(careServiceIds);
    }

    public void addRole(String role, Instant at) {
        Set<String> set = roleSet();
        set.add(role);
        roles = String.join(",", set);
        updatedAt = at;
    }

    public void removeRole(String role, Instant at) {
        Set<String> set = roleSet();
        set.remove(role);
        roles = String.join(",", set);
        updatedAt = at;
    }

    public void locate(String ward, Set<String> services, Instant at) {
        if (ward != null && !ward.isBlank() && ward.length() <= 10) {
            wardCode = ward;
        }
        if (services != null && !services.isEmpty()) {
            String joined = String.join(",", services);
            careServiceIds = joined.length() > 800 ? joined.substring(0, 800) : joined;
        }
        updatedAt = at;
    }

    public void deactivate(Instant at) {
        active = false;
        updatedAt = at;
    }

    private static Set<String> split(String text) {
        return text == null || text.isBlank()
                ? new LinkedHashSet<>()
                : Arrays.stream(text.split(",")).map(String::trim).collect(Collectors.toCollection(LinkedHashSet::new));
    }
}
