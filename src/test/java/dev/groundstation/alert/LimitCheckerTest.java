package dev.groundstation.alert;

import dev.groundstation.alert.LimitChecker.Cleared;
import dev.groundstation.alert.LimitChecker.Event;
import dev.groundstation.alert.LimitChecker.Raised;
import dev.groundstation.alert.LimitsProperties.Limit;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class LimitCheckerTest {

    final LimitChecker checker = new LimitChecker(Map.of(
            "shaftSpeed", new Limit(3420.0, 3780.0, "CRITICAL"),
            "exhaustTemp", new Limit(null, 650.0, "CRITICAL")));

    List<Event> rpm(double v) {
        return checker.check(Map.of("shaftSpeed", v));
    }

    @Test
    void inLimitRaisesNothing() {
        for (int i = 0; i < 10; i++) assertThat(rpm(3600)).isEmpty();
    }

    @Test
    void singleSpikeDoesNotAlert() {
        assertThat(rpm(3900)).isEmpty();
        assertThat(rpm(3600)).isEmpty();
        assertThat(rpm(3900)).isEmpty();
        assertThat(rpm(3900)).isEmpty(); // counter restarted after the in-limit sample
    }

    @Test
    void threeInARowAlertsOnce() {
        assertThat(rpm(3800)).isEmpty();
        assertThat(rpm(3850)).isEmpty();
        assertThat(rpm(3900)).singleElement().isInstanceOfSatisfying(Raised.class, r -> {
            assertThat(r.field()).isEqualTo("shaftSpeed");
            assertThat(r.value()).isEqualTo(3900);
            assertThat(r.limit().severity()).isEqualTo("CRITICAL");
        });
        assertThat(rpm(3950)).isEmpty(); // still active, not re-raised
    }

    @Test
    void lowSideViolationAlerts() {
        rpm(3000);
        rpm(3000);
        assertThat(rpm(3000)).singleElement().isInstanceOf(Raised.class);
    }

    @Test
    void recoveryClears() {
        rpm(3900);
        rpm(3900);
        rpm(3900);
        assertThat(rpm(3600)).singleElement().isEqualTo(new Cleared("shaftSpeed", 3600));
        assertThat(rpm(3600)).isEmpty();
    }

    @Test
    void oneSidedLimitAndMissingFieldsAreIgnored() {
        for (int i = 0; i < 5; i++) assertThat(checker.check(Map.of("exhaustTemp", -50.0))).isEmpty();
        for (int i = 0; i < 5; i++) assertThat(checker.check(Map.of("fuelValve", 100.0))).isEmpty();
    }
}
