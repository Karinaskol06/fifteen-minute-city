package com.fifteenminutecity.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ScoreTest {

    @ParameterizedTest
    @ValueSource(ints = {0, 75, 100})
    void acceptsZeroToOneHundred(int value) {
        assertThat(new Score(value).value()).isEqualTo(value);
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 101})
    void rejectsAnythingElse(int value) {
        assertThatIllegalArgumentException().isThrownBy(() -> new Score(value));
    }
}
