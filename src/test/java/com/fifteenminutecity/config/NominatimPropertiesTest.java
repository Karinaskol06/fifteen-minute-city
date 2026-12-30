package com.fifteenminutecity.config;

import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.time.Duration;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class NominatimPropertiesTest {

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", " ", "no email"})
    void contactEmailIsRequired(String email) {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new NominatimProperties("http://localhost", email, Duration.ofSeconds(1)))
                .withMessageContaining("NOMINATIM_CONTACT_EMAIL");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"PT0S", "PT0.999S", "PT-1S"})
    void fasterThanOneRequestPerSecondIsRefused(Duration interval) {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new NominatimProperties("http://localhost", "test@example.com", interval))
                .withMessageContaining("nominatim.min-interval");
    }
}
