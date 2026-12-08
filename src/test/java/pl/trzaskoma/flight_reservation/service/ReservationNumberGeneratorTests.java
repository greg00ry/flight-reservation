package pl.trzaskoma.flight_reservation.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Testy jednostkowe generatora numerów rezerwacji (bez Springa i bazy).
 */
@DisplayName("Generator numerów rezerwacji")
class ReservationNumberGeneratorTests {

    private final ReservationNumberGenerator generator = new ReservationNumberGenerator();

    /**
     * Każdy z 1000 wygenerowanych numerów ma 6 znaków i nie zawiera znaków
     * łatwych do pomylenia: 0, O, 1, I.
     */
    @Test
    @DisplayName("Generuje 6 znaków bez łatwych do pomylenia (0, O, 1, I)")
    void generatesSixCharactersWithoutAmbiguousOnes() {
        for (int i = 0; i < 1000; i++) {
            assertThat(generator.generate()).matches("[A-HJ-NP-Z2-9]{6}");
        }
    }

    /**
     * Numery są losowe: wśród 1000 wygenerowanych prawie wszystkie są różne.
     * Próg 990 zamiast 1000 dopuszcza rzadkie, ale możliwe powtórzenie.
     */
    @Test
    @DisplayName("Kolejne numery są różne")
    void generatesDifferentNumbers() {
        Set<String> numbers = new HashSet<>();
        for (int i = 0; i < 1000; i++) {
            numbers.add(generator.generate());
        }
        assertThat(numbers).hasSizeGreaterThan(990);
    }
}
