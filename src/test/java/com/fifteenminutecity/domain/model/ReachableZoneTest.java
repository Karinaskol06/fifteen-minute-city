package com.fifteenminutecity.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class ReachableZoneTest {

    private static final Coordinates A = new Coordinates(51.0, 22.0);
    private static final Coordinates B = new Coordinates(51.0, 23.0);
    private static final Coordinates C = new Coordinates(52.0, 22.0);

    @Test
    void acceptsAClosedTriangle() {
        // The last point is a new object: closing compares values, not references
        Coordinates sameAsA = new Coordinates(51.0, 22.0);

        assertThat(new ReachableZone(List.of(A, B, C, sameAsA)).outline()).hasSize(4);
    }

    @Test
    void rejectsAnOpenOutline() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new ReachableZone(List.of(A, B, C, B)))
                .withMessageContaining("where it starts");
    }

    @Test
    void rejectsTooFewPoints() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new ReachableZone(List.of(A, B, A)))
                .withMessageContaining("got 3");
    }

    @Test
    void cannotBeChangedFromOutside() {
        List<Coordinates> original = new ArrayList<>(List.of(A, B, C, A));
        ReachableZone zone = new ReachableZone(original);

        original.clear();

        assertThat(zone.outline()).hasSize(4);
        assertThatExceptionOfType(UnsupportedOperationException.class)
                .isThrownBy(() -> zone.outline().clear());
    }
}
