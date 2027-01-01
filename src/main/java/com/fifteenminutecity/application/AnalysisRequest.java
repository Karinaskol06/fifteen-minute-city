package com.fifteenminutecity.application;

import com.fifteenminutecity.domain.model.Category;
import com.fifteenminutecity.domain.model.TravelMode;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Builder: what the user wants to know. Only the address is required, the rest has defaults.
 * A class and not a record: a public record always has a public constructor, and that would
 * be a way around the checks in {@link Builder#build()}.
 */
public final class AnalysisRequest {

    static final int MIN_MINUTES = 5;
    static final int MAX_MINUTES = 30;
    static final int MAX_ADDRESS_LENGTH = 200;

    private final String address;
    private final TravelMode mode;
    private final Duration timeLimit;
    private final String profile;
    private final Set<Category> categories;

    // Private: only the builder below can call it, after its checks
    private AnalysisRequest(Builder builder) {
        this.address = builder.address.strip();
        this.mode = builder.mode;
        this.timeLimit = Duration.ofMinutes(builder.minutes);
        this.profile = builder.profile;
        // Our own copy, in the order of the enum
        this.categories = Collections.unmodifiableSet(EnumSet.copyOf(builder.categories));
    }

    /** Starts a request. The address is asked for here, so nobody can forget it. */
    public static Builder builder(String address) {
        return new Builder(address);
    }

    public String address() {
        return address;
    }

    public TravelMode mode() {
        return mode;
    }

    public Duration timeLimit() {
        return timeLimit;
    }

    public String profile() {
        return profile;
    }

    public Set<Category> categories() {
        return categories;
    }

    /** Collects the values. Static: it must exist before there is any AnalysisRequest. */
    public static final class Builder {

        private final String address;

        // The defaults
        private TravelMode mode = TravelMode.WALK;
        private int minutes = 15;
        private String profile = "standard";
        private Set<Category> categories = EnumSet.allOf(Category.class);

        // Required value is in a constructor
        private Builder(String address) {
            this.address = address;
        }

        // Each method returns the same builder, so the calls can be chained
        public Builder mode(TravelMode mode) {
            this.mode = mode;
            return this;
        }

        public Builder minutes(int minutes) {
            this.minutes = minutes;
            return this;
        }

        public Builder profile(String profile) {
            this.profile = profile;
            return this;
        }

        public Builder categories(Set<Category> categories) {
            this.categories = categories;
            return this;
        }

        /**
         * The only place with checks.
         *
         * @throws InvalidRequestException with all problems at once, not only the first one
         */
        public AnalysisRequest build() {
            List<String> problems = findProblems();
            if (!problems.isEmpty()) {
                throw new InvalidRequestException(problems);
            }
            return new AnalysisRequest(this);
        }

        private List<String> findProblems() {
            List<String> problems = new ArrayList<>();
            if (address == null || address.isBlank()) {
                problems.add("Address must not be empty");
            } else if (address.length() > MAX_ADDRESS_LENGTH) {
                problems.add("Address must have at most " + MAX_ADDRESS_LENGTH + " characters, got " + address.length());
            }
            if (mode == null) {
                problems.add("Travel mode must not be empty");
            }
            if (minutes < MIN_MINUTES || minutes > MAX_MINUTES) {
                problems.add("Minutes must be between " + MIN_MINUTES + " and " + MAX_MINUTES + ", got " + minutes);
            }
            // Which profiles exist is checked in Stage 6, by the factory that knows them
            if (profile == null || profile.isBlank()) {
                problems.add("Profile must not be empty");
            }
            if (categories == null || categories.isEmpty()) {
                problems.add("At least one category is needed");
            }
            return problems;
        }
    }
}
