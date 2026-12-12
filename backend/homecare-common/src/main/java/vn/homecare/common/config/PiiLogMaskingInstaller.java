package vn.homecare.common.config;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.encoder.PatternLayoutEncoder;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.Appender;
import ch.qos.logback.core.CoreConstants;
import ch.qos.logback.core.OutputStreamAppender;
import ch.qos.logback.core.pattern.DynamicConverter;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.function.Supplier;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationEnvironmentPreparedEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.core.Ordered;
import vn.homecare.common.security.PiiLogMaskingConverter;

/**
 * Pattern (text) logs: right after Spring Boot has configured Logback, maps {@code %m / %msg / %message} to {@link
 * PiiLogMaskingConverter} and restarts the pattern encoders so every message is masked (US-14-006). Structured logs are
 * handled by {@link PiiMaskingJsonMembersCustomizer}. No-op when Logback is not the logging backend.
 */
public class PiiLogMaskingInstaller implements ApplicationListener<ApplicationEnvironmentPreparedEvent>, Ordered {

    /** After LoggingApplicationListener (HIGHEST_PRECEDENCE + 20). */
    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 21;
    }

    @Override
    public void onApplicationEvent(ApplicationEnvironmentPreparedEvent event) {
        install();
    }

    @SuppressWarnings("unchecked")
    public static void install() {
        if (!(LoggerFactory.getILoggerFactory() instanceof LoggerContext context)) {
            return;
        }
        Map<String, Supplier<DynamicConverter<?>>> rules = (Map<String, Supplier<DynamicConverter<?>>>)
                context.getObject(CoreConstants.PATTERN_RULE_REGISTRY_FOR_SUPPLIERS);
        if (rules == null) {
            rules = new HashMap<>();
            context.putObject(CoreConstants.PATTERN_RULE_REGISTRY_FOR_SUPPLIERS, rules);
        }
        for (String word : new String[] {"m", "msg", "message"}) {
            rules.put(word, PiiLogMaskingConverter::new);
        }
        for (Logger logger : context.getLoggerList()) {
            for (Iterator<Appender<ILoggingEvent>> it = logger.iteratorForAppenders(); it.hasNext(); ) {
                if (it.next() instanceof OutputStreamAppender<ILoggingEvent> appender
                        && appender.getEncoder() instanceof PatternLayoutEncoder encoder) {
                    encoder.stop();
                    encoder.start();
                }
            }
        }
    }
}
