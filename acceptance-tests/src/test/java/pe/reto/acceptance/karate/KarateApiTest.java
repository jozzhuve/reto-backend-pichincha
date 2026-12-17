package pe.reto.acceptance.karate;

import com.intuit.karate.Results;
import com.intuit.karate.Runner;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import pe.reto.acceptance.LocalTestEnvironment;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

/** Executes functional Karate contracts against both actual APIs with real JWT and R2DBC. */
class KarateApiTest {
    /** Runs all feature scenarios and fails on any error or empty discovery. */
    @Test
    void passesAllScenarios() {
        try (LocalTestEnvironment environment = new LocalTestEnvironment()) {
            Results results = assertTimeoutPreemptively(Duration.ofMinutes(10), () -> Runner.path("classpath:karate/exchange.feature")
                    .configDir("classpath:karate")
                    .systemProperty("experienceUrl", environment.experienceUrl())
                    .systemProperty("supportUrl", environment.supportUrl())
                    .systemProperty("username", environment.username())
                    .systemProperty("password", environment.password())
                    .systemProperty("otherActorToken", environment.otherActorToken())
                    .systemProperty("wrongAudienceToken", environment.wrongAudienceToken())
                    .outputJunitXml(true).parallel(1));
            assertThat(results.getScenariosTotal()).isPositive();
            assertThat(results.getFailCount()).as(results.getErrorMessages()).isZero();
        }
    }
}
