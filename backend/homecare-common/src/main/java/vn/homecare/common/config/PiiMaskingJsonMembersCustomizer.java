package vn.homecare.common.config;

import org.springframework.boot.json.JsonWriter.Members;
import org.springframework.boot.json.JsonWriter.ValueProcessor;
import org.springframework.boot.logging.structured.StructuredLoggingJsonMembersCustomizer;
import vn.homecare.common.security.PiiMasker;

/**
 * Structured (ECS/JSON) logs: the {@code message} member goes through {@link PiiMasker#maskText} (US-14-006). Set as
 * {@code logging.structured.json.customizer} by {@link PiiLogMaskingEnvironmentPostProcessor}.
 */
public class PiiMaskingJsonMembersCustomizer implements StructuredLoggingJsonMembersCustomizer<Object> {

    @Override
    public void customize(Members<Object> members) {
        members.applyingValueProcessor(
                ValueProcessor.of(String.class, PiiMasker::maskText).whenHasPath("message"));
    }
}
