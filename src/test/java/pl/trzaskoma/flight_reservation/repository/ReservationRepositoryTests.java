package pl.trzaskoma.flight_reservation.repository;

import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;
import pl.trzaskoma.flight_reservation.model.Flight;
import pl.trzaskoma.flight_reservation.model.Passenger;
import pl.trzaskoma.flight_reservation.model.Reservation;
import pl.trzaskoma.flight_reservation.model.TripType;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Testy integracyjne warstwy bazy danych (prawdziwa baza H2 w pamięci, pełny kontekst Springa).
 * <p>
 * Sprawdzają to, czego nie da się sprawdzić mockami: mapowanie encji na tabele,
 * ograniczenia bazy (unikalne indeksy), walidację przy zapisie i zapytania generowane przez Spring Data.
 * <p>
 * {@code @Transactional} wycofuje zmiany po każdym teście, więc testy nie wpływają na siebie nawzajem.
 */
@DisplayName("Repozytorium rezerwacji (baza H2)")
@SpringBootTest
@Transactional
class ReservationRepositoryTests {

    @Autowired
    private FlightRepository flights;

    @Autowired
    private PassengerRepository passengers;

    @Autowired
    private ReservationRepository reservations;

    private static int numberSequence;

    /**
     * Zapisana rezerwacja dostaje id z bazy i da się ją znaleźć po numerze rezerwacji.
     * Sprawdza też, że zajęte miejsce jest widoczne jako zajęte, a sąsiednie jako wolne.
     */
    @Test
    @DisplayName("Zapisuje rezerwację i znajduje ją po numerze oraz po zajętym miejscu")
    void savesReservationAndFindsItByNumberAndSeat() {
        Flight flight = flights.save(flight("LO123", LocalDateTime.now().plusDays(7)));
        Passenger passenger = passengers.save(passenger());

        Reservation saved = reservations.saveAndFlush(reservation(flight, passenger, 12));

        assertThat(saved.getId()).isNotNull();
        assertThat(reservations.findByReservationNumber(saved.getReservationNumber())).isPresent();
        assertThat(reservations.existsByReservationNumber(saved.getReservationNumber())).isTrue();
        assertThat(reservations.existsByFlightIdAndSeatNumber(flight.getId(), 12)).isTrue();
        assertThat(reservations.existsByFlightIdAndSeatNumber(flight.getId(), 13)).isFalse();
    }

    /**
     * Unikalny indeks (lot, miejsce) w bazie blokuje drugą rezerwację tego samego miejsca,
     * nawet gdy zapis omija sprawdzenie w serwisie.
     */
    @Test
    @DisplayName("Baza odrzuca drugą rezerwację tego samego miejsca w tym samym locie")
    void databaseRejectsSameSeatTwiceOnOneFlight() {
        Flight flight = flights.save(flight("LO124", LocalDateTime.now().plusDays(7)));
        Passenger passenger = passengers.save(passenger());
        reservations.saveAndFlush(reservation(flight, passenger, 5));

        assertThatThrownBy(() -> reservations.saveAndFlush(reservation(flight, passenger, 5)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    /**
     * Informacja „czy wylot się odbył” wynika z daty wylotu: lot sprzed godziny już się odbył,
     * lot za godzinę jeszcze nie.
     */
    @Test
    @DisplayName("„Czy wylot się odbył” jest wyliczane z daty wylotu")
    void flightDepartedIsCalculatedFromDepartureTime() {
        Passenger passenger = passengers.save(passenger());
        Flight past = flights.save(flight("LO1", LocalDateTime.now().minusHours(1)));
        Flight future = flights.save(flight("LO2", LocalDateTime.now().plusHours(1)));

        assertThat(reservation(past, passenger, 1).isFlightDeparted()).isTrue();
        assertThat(reservation(future, passenger, 1).isFlightDeparted()).isFalse();
    }

    /**
     * Walidacja przy zapisie do bazy odrzuca pasażera z niepoprawnym adresem email.
     */
    @Test
    @DisplayName("Nie zapisuje pasażera z niepoprawnym adresem email")
    void rejectsInvalidPassengerData() {
        Passenger invalid = passenger();
        invalid.setEmail("not-an-email");

        assertThatThrownBy(() -> passengers.saveAndFlush(invalid))
                .isInstanceOf(ConstraintViolationException.class);
    }

    /**
     * Tworzy poprawny lot o podanym numerze i dacie wylotu.
     */
    private static Flight flight(String number, LocalDateTime departureTime) {
        Flight flight = new Flight();
        flight.setFlightNumber(number);
        flight.setDeparture("Warszawa (WAW)");
        flight.setArrival("Kraków (KRK)");
        flight.setDepartureTime(departureTime);
        flight.setDurationMinutes(55);
        flight.setTripType(TripType.ONE_WAY);
        flight.setSeatCount(180);
        return flight;
    }

    /**
     * Tworzy pasażera z poprawnymi danymi.
     */
    private static Passenger passenger() {
        Passenger passenger = new Passenger();
        passenger.setFirstName("Jan");
        passenger.setLastName("Kowalski");
        passenger.setEmail("jan.kowalski@example.com");
        passenger.setPhoneNumber("+48123456789");
        return passenger;
    }

    /**
     * Tworzy rezerwację z kolejnym unikalnym numerem testowym (TEST1, TEST2...),
     * żeby kolizja numerów nie myliła się z testowaną kolizją miejsc.
     */
    private static Reservation reservation(Flight flight, Passenger passenger, int seat) {
        Reservation reservation = new Reservation();
        reservation.assignReservationNumber("TEST" + (++numberSequence));
        reservation.setFlight(flight);
        reservation.setPassenger(passenger);
        reservation.setSeatNumber(seat);
        return reservation;
    }
}
