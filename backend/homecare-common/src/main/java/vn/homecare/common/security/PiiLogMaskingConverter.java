package vn.homecare.common.security;

import ch.qos.logback.classic.pattern.MessageConverter;
import ch.qos.logback.classic.spi.ILoggingEvent;

/**
 * Logback converter that replaces {@code %m / %msg / %message} in every log pattern of every service: the formatted
 * message goes through {@link PiiMasker#maskText} (US-14-006, R-17). Registered by {@code logback-spring.xml} shipped in
 * homecare-common; a service that defines its own logback-spring.xml must keep the {@code conversionRule}.
 */
public class PiiLogMaskingConverter extends MessageConverter {

    @Override
    public String convert(ILoggingEvent event) {
        return PiiMasker.maskText(super.convert(event));
    }
}
