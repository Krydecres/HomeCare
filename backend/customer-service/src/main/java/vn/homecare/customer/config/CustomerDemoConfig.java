package vn.homecare.customer.config;

import java.time.LocalDate;
import java.util.UUID;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.transaction.support.TransactionTemplate;
import vn.homecare.customer.entity.CareRecipient;
import vn.homecare.customer.entity.CognitiveStatus;
import vn.homecare.customer.entity.Customer;
import vn.homecare.customer.entity.DependencyLevel;
import vn.homecare.customer.entity.Gender;
import vn.homecare.customer.entity.MobilityLevel;
import vn.homecare.customer.entity.RecipientType;
import vn.homecare.customer.repository.CareRecipientRepository;
import vn.homecare.customer.repository.CustomerRepository;

/**
 * Idempotent demo customer & care-recipient seeder across elderly, hospital patient, and newborn groups (US-15-009,
 * profile {@code demo} only; fake data).
 */
@Configuration
@Profile("demo")
public class CustomerDemoConfig {

    public static final UUID DEMO_CUSTOMER_ACCOUNT_ID = UUID.fromString("11110000-0000-7000-8000-000000000001");

    @Bean
    ApplicationRunner seedCustomerDemoData(
            CustomerRepository customerRepository,
            CareRecipientRepository recipientRepository,
            TransactionTemplate txTemplate) {
        return args -> txTemplate.executeWithoutResult(status -> {
            Customer customer = customerRepository
                    .findByAccountId(DEMO_CUSTOMER_ACCOUNT_ID)
                    .orElseGet(() -> {
                        Customer created = new Customer();
                        created.setAccountId(DEMO_CUSTOMER_ACCOUNT_ID);
                        created.setFullName("Nguyễn Thị Khách (Demo)");
                        created.setPhone("0900000001");
                        created.setPreferredLanguage("Tiếng Việt");
                        return customerRepository.save(created);
                    });

            if (recipientRepository.countByOwnerCustomerIdAndDeletedAtIsNull(customer.getId()) == 0) {
                recipientRepository.save(recipient(
                        customer.getId(),
                        "Bà Trần Thị Nội (Demo)",
                        LocalDate.of(1946, 4, 12),
                        Gender.FEMALE,
                        "ME",
                        RecipientType.ELDERLY,
                        MobilityLevel.ASSISTED,
                        CognitiveStatus.ALERT,
                        DependencyLevel.PARTIAL));
                recipientRepository.save(recipient(
                        customer.getId(),
                        "Ông Lê Văn Bệnh (Demo)",
                        LocalDate.of(1955, 8, 20),
                        Gender.MALE,
                        "BO",
                        RecipientType.PATIENT,
                        MobilityLevel.BEDRIDDEN,
                        CognitiveStatus.ALERT,
                        DependencyLevel.FULL));
                recipientRepository.save(recipient(
                        customer.getId(),
                        "Chị Phạm Thị Mẹ & Bé (Demo)",
                        LocalDate.of(1996, 2, 15),
                        Gender.FEMALE,
                        "VO",
                        RecipientType.POSTPARTUM_MOTHER,
                        MobilityLevel.SELF_SUFFICIENT,
                        CognitiveStatus.ALERT,
                        DependencyLevel.PARTIAL));
            }
        });
    }

    private static CareRecipient recipient(
            UUID ownerCustomerId,
            String fullName,
            LocalDate dob,
            Gender gender,
            String relationship,
            RecipientType type,
            MobilityLevel mobility,
            CognitiveStatus cognitive,
            DependencyLevel dependency) {
        CareRecipient r = new CareRecipient();
        r.setOwnerCustomerId(ownerCustomerId);
        r.setFullName(fullName);
        r.setDateOfBirth(dob);
        r.setGender(gender);
        r.setRelationship(relationship);
        r.setRecipientType(type);
        r.setMobilityLevel(mobility);
        r.setCognitiveStatus(cognitive);
        r.setDependencyLevel(dependency);
        r.setLivesAlone(false);
        return r;
    }
}
