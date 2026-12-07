package pl.trzaskoma.flight_reservation.service;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class ReservationNumberGeneratorTests {

    private final ReservationNumberGenerator generator = new ReservationNumberGenerator();

    @Test
    void generatesSixCharactersWithoutAmbiguousOnes() {
        for (int i = 0; i < 1000; i++) {
            assertThat(generator.generate()).matches("[A-HJ-NP-Z2-9]{6}");
        }
    }

    @Test
    void generatesDifferentNumbers() {
        Set<String> numbers = new HashSet<>();
        for (int i = 0; i < 1000; i++) {
            numbers.add(generator.generate());
        }
        assertThat(numbers).hasSizeGreaterThan(990);
    }
}
