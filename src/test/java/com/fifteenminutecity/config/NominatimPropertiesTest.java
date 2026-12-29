package com.fifteenminutecity.config;

import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class NominatimPropertiesTest {

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", " ", "no email"})
    void contactEmailIsRequired(String email) {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new NominatimProperties("http://localhost", email))
                .withMessageContaining("NOMINATIM_CONTACT_EMAIL");
    }
}
