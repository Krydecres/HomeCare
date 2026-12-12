package vn.homecare.common.security;

import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.encoder.PatternLayoutEncoder;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.OutputStreamAppender;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.mock.env.MockEnvironment;
import vn.homecare.common.config.PiiLogMaskingEnvironmentPostProcessor;
import vn.homecare.common.config.PiiLogMaskingInstaller;
import vn.homecare.common.config.PiiMaskingJsonMembersCustomizer;

/** US-14-006: personal data never reaches the log output, in pattern logs or structured logs. */
class PiiLogMaskingTest {

    @Test
    @DisplayName("TC-US-14-006-1: che SĐT, email, CCCD/số tài khoản trong chuỗi tự do; giữ nguyên id, giờ, số nhỏ")
    void masksFreeText() {
        String masked = PiiMasker.maskText(
                "OTP to 0912345678 / +84 912 345 678, mail lan.nguyen@gmail.com, CCCD 079090001234, shift 3, at 08:30");

        assertThat(masked)
                .doesNotContain("0912345678", "345 678", "lan.nguyen", "079090001234")
                .contains("091*****78", "l***@gmail.com", "******234", "shift 3", "08:30");
        assertThat(PiiMasker.maskText("event 0193f0a2-0000-7000-8000-00000000a001"))
                .isEqualTo("event 0193f0a2-0000-7000-8000-00000000a001");
    }

    @Test
    @DisplayName("TC-US-14-006-2: log dạng pattern (%msg) của mọi logger đã được che")
    void patternLogsAreMasked() {
        LoggerContext context = (LoggerContext) LoggerFactory.getILoggerFactory();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        PatternLayoutEncoder encoder = new PatternLayoutEncoder();
        encoder.setContext(context);
        encoder.setPattern("%level %msg%n");
        encoder.start();
        OutputStreamAppender<ILoggingEvent> appender = new OutputStreamAppender<>();
        appender.setContext(context);
        appender.setEncoder(encoder);
        appender.setOutputStream(out);
        appender.start();
        Logger logger = context.getLogger("pii-test");
        logger.addAppender(appender);
        try {
            PiiLogMaskingInstaller.install();
            logger.info("Gửi OTP tới {}", "0987654321");
        } finally {
            logger.detachAppender(appender);
        }

        assertThat(out.toString(StandardCharsets.UTF_8)).contains("098*****21").doesNotContain("0987654321");
    }

    @Test
    void structuredLogsGetTheCustomizerByDefault() {
        MockEnvironment environment = new MockEnvironment();
        new PiiLogMaskingEnvironmentPostProcessor().postProcessEnvironment(environment, null);
        assertThat(environment.getProperty("logging.structured.json.customizer"))
                .isEqualTo(PiiMaskingJsonMembersCustomizer.class.getName());

        MockEnvironment own = new MockEnvironment().withProperty("logging.structured.json.customizer", "x.Custom");
        new PiiLogMaskingEnvironmentPostProcessor().postProcessEnvironment(own, null);
        assertThat(own.getProperty("logging.structured.json.customizer")).isEqualTo("x.Custom");
    }
}
