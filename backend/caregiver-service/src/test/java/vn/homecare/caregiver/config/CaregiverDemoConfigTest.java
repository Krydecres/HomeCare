package vn.homecare.caregiver.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.mock;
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

class CaregiverDemoConfigTest {

    @Test
    @DisplayName(
            "US-15-009: CaregiverDemoConfig chỉ chạy ở profile demo, seed nhân viên nhiều cấp độ khớp demo.caregiver")
    void seedsVerifiedMultiLevelCaregiversUnderDemoProfileOnly() throws Exception {
        Profile profile = CaregiverDemoConfig.class.getAnnotation(Profile.class);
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

        when(converter.convertToDatabaseColumn(anyString())).thenReturn("v2:k1:encrypted");
        when(jdbc.queryForObject(anyString(), eq(UUID.class), eq(CaregiverDemoConfig.DEMO_CAREGIVER_C3_ACCOUNT_ID)))
                .thenReturn(CaregiverDemoConfig.DEMO_CAREGIVER_C3_ID);
        when(jdbc.queryForObject(anyString(), eq(UUID.class), eq(CaregiverDemoConfig.DEMO_CAREGIVER_C2_ACCOUNT_ID)))
                .thenReturn(CaregiverDemoConfig.DEMO_CAREGIVER_C2_ID);
        when(jdbc.queryForObject(anyString(), eq(UUID.class), eq(CaregiverDemoConfig.DEMO_CAREGIVER_C4_ACCOUNT_ID)))
                .thenReturn(CaregiverDemoConfig.DEMO_CAREGIVER_C4_ID);
        when(jdbc.queryForObject(anyString(), eq(UUID.class), eq(CaregiverDemoConfig.DEMO_CAREGIVER_C1_ACCOUNT_ID)))
                .thenReturn(CaregiverDemoConfig.DEMO_CAREGIVER_C1_ID);

        CaregiverDemoConfig config = new CaregiverDemoConfig();
        ApplicationRunner runner = config.seedCaregiverDemoData(jdbc, converter, txTemplate);
        runner.run(null);

        assertThat(CaregiverDemoConfig.DEMO_CAREGIVER_C3_ID.toString())
                .isEqualTo("44440000-0000-7000-8000-000000000001");
        assertThat(CaregiverDemoConfig.DEMO_CAREGIVER_C3_ACCOUNT_ID.toString())
                .isEqualTo("11110000-0000-7000-8000-000000000004");
        assertThat(CaregiverDemoConfig.DEMO_PARTNER_ORG_1_ID.toString())
                .isEqualTo("0193f0a2-0000-7000-8000-00000000a001");

        verify(converter, atLeast(4)).convertToDatabaseColumn(anyString());
        verify(jdbc, atLeast(20)).update(anyString(), any(Object[].class));
    }
}
