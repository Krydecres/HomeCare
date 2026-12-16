package vn.homecare.caregiver.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "partner_contracts")
@Getter
@Setter
public class PartnerContract extends CaregiverBaseEntity {
    @Column(name = "partner_org_id", nullable = false)
    private UUID partnerOrgId;

    @Column(name = "contract_version", nullable = false)
    private int contractVersion;

    @Column(name = "hospital_share_bps", nullable = false)
    private int hospitalShareBps;

    @Column(name = "effective_from", nullable = false)
    private LocalDate effectiveFrom;

    @Column(name = "effective_to")
    private LocalDate effectiveTo;
}
