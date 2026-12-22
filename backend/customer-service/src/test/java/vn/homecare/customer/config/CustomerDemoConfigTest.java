package vn.homecare.customer.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;
import vn.homecare.common.security.EncryptedStringConverter;

class CustomerDemoConfigTest {

    @Test
    @DisplayName("US-15-009: CustomerDemoConfig only activates on demo profile and uses deterministic UUIDs")
    void seedsDeterministicCustomerAndThreeRecipientGroups() throws Exception {
        Profile profile = CustomerDemoConfig.class.getAnnotation(Profile.class);
        assertThat(profile).isNotNull();
        assertThat(profile.value()).containsExactly("demo");

        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        EncryptedStringConverter converter = mock(EncryptedStringConverter.class);
        TransactionTemplate txTemplate = new TransactionTemplate() {
            @Override
            public void executeWithoutResult(java.util.function.Consumer<TransactionStatus> action) {
                action.accept(mock(TransactionStatus.class));
            }
        };

        when(converter.convertToDatabaseColumn("0900000001")).thenReturn("v2:k1:encrypted");
        when(jdbc.queryForObject(anyString(), eq(UUID.class), eq(CustomerDemoConfig.DEMO_CUSTOMER_ACCOUNT_ID)))
                .thenReturn(CustomerDemoConfig.DEMO_CUSTOMER_ACCOUNT_ID);

        CustomerDemoConfig config = new CustomerDemoConfig();
        ApplicationRunner runner = config.seedCustomerDemoData(jdbc, converter, txTemplate);
        runner.run(null);

        verify(converter).convertToDatabaseColumn("0900000001");
        verify(jdbc, times(4)).update(anyString(), any(Object[].class));
        assertThat(CustomerDemoConfig.DEMO_RECIPIENT_ELDERLY.toString())
                .isEqualTo("22220000-0000-7000-8000-000000000001");
        assertThat(CustomerDemoConfig.DEMO_RECIPIENT_HOSPITAL.toString())
                .isEqualTo("22220000-0000-7000-8000-000000000002");
        assertThat(CustomerDemoConfig.DEMO_RECIPIENT_MOTHER_BABY.toString())
                .isEqualTo("22220000-0000-7000-8000-000000000003");
    }
}
