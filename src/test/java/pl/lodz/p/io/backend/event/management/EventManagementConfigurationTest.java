package pl.lodz.p.io.backend.event.management;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import pl.lodz.p.io.backend.event.management.configuration.EventManagementConfiguration;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class EventManagementConfigurationTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(EventManagementConfiguration.class);

    @Test
    void registersDefaultClockBeanWhenNonePresent() {
        contextRunner.run(context -> {
            assertThat(context).hasSingleBean(Clock.class);
            assertThat(context.getBean(Clock.class)).isNotNull();
        });
    }

    @Test
    void backsOffWhenCustomClockBeanIsProvided() {
        Clock fixedClock = Clock.fixed(Instant.parse("2026-05-01T12:00:00Z"), ZoneOffset.UTC);

        contextRunner
                .withBean("customClock", Clock.class, () -> fixedClock)
                .run(context -> {
                    assertThat(context).hasSingleBean(Clock.class);
                    assertThat(context.getBean(Clock.class)).isSameAs(fixedClock);
                });
    }
}
