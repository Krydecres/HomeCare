package vn.homecare.common.config;

import java.util.Map;
import org.springframework.boot.EnvironmentPostProcessor;
import org.springframework.boot.SpringApplication;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

/**
 * Turns on PII masking of structured logs for every service without touching its application.yml (US-14-006): runs
 * before the logging system starts and adds {@code logging.structured.json.customizer} as a lowest-priority default.
 * A service can still set its own customizer.
 */
public class PiiLogMaskingEnvironmentPostProcessor implements EnvironmentPostProcessor {

    static final String PROPERTY = "logging.structured.json.customizer";

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        if (!environment.containsProperty(PROPERTY)) {
            environment
                    .getPropertySources()
                    .addLast(new MapPropertySource(
                            "homecarePiiLogMasking",
                            Map.of(PROPERTY, PiiMaskingJsonMembersCustomizer.class.getName())));
        }
    }
}
