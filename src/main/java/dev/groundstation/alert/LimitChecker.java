package dev.groundstation.alert;

import dev.groundstation.alert.LimitsProperties.Limit;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Debounced limit checking: raise after N consecutive violations, clear on the first in-limit sample. */
public class LimitChecker {

    public static final int DEBOUNCE = 3;

    public sealed interface Event {
        String field();
        double value();
    }

    public record Raised(String field, double value, Limit limit) implements Event {
    }

    public record Cleared(String field, double value) implements Event {
    }

    private final Map<String, Limit> limits;
    private final Map<String, Integer> consecutive = new HashMap<>();
    private final Set<String> active = new HashSet<>();

    public LimitChecker(Map<String, Limit> limits) {
        this.limits = Map.copyOf(limits);
    }

    public List<Event> check(Map<String, Double> values) {
        List<Event> events = new ArrayList<>();
        limits.forEach((field, limit) -> {
            Double v = values.get(field);
            if (v == null) return;
            if (limit.violatedBy(v)) {
                int n = consecutive.merge(field, 1, Integer::sum);
                if (n >= DEBOUNCE && active.add(field)) events.add(new Raised(field, v, limit));
            } else {
                consecutive.remove(field);
                if (active.remove(field)) events.add(new Cleared(field, v));
            }
        });
        return events;
    }
}
