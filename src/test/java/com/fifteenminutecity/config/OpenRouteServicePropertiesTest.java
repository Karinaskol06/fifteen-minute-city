package com.fifteenminutecity.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class OpenRouteServicePropertiesTest {

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", " "})
    void keyIsRequired(String key) {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new OpenRouteServiceProperties("http://localhost", key))
                .withMessageContaining("ORS_API_KEY");
    }

    @Test
    void neverPrintsTheKey() {
        assertThat(new OpenRouteServiceProperties("http://localhost", "secret-123").toString())
                .contains("http://localhost")
                .doesNotContain("secret-123");
    }
}
