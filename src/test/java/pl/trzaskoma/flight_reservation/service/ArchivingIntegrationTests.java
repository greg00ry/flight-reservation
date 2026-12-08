package pl.trzaskoma.flight_reservation.service;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import pl.trzaskoma.flight_reservation.model.Flight;
import pl.trzaskoma.flight_reservation.model.Passenger;
import pl.trzaskoma.flight_reservation.model.Reservation;
import pl.trzaskoma.flight_reservation.model.TripType;
import pl.trzaskoma.flight_reservation.repository.ArchivedReservationRepository;
import pl.trzaskoma.flight_reservation.repository.FlightRepository;
import pl.trzaskoma.flight_reservation.repository.PassengerRepository;
import pl.trzaskoma.flight_reservation.repository.ReservationRepository;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Testy integracyjne archiwizacji na prawdziwej bazie H2.
 * <p>
 * Sprawdzają to, czego nie pokażą testy z atrapami: że baza faktycznie pozwala usunąć lot
 * lub pasażera z rezerwacjami, bo rezerwacje są wcześniej przenoszone do archiwum.
 * {@code flush()} wymusza wykonanie zapytań SQL w trakcie testu, żeby ewentualny błąd bazy
 * pojawił się tutaj, a nie dopiero przy wycofaniu transakcji testowej.
 */
@DisplayName("Archiwizacja rezerwacji przy usuwaniu (baza H2)")
@SpringBootTest
@Transactional
class ArchivingIntegrationTests {

    @Autowired
    private FlightService flightService;

    @Autowired
    private PassengerService passengerService;

    @Autowired
    private FlightRepository flights;

    @Autowired
    private PassengerRepository passengers;

    @Autowired
    private ReservationRepository reservations;

    @Autowired
    private ArchivedReservationRepository archive;

    @Autowired
    private EntityManager entityManager;

    /**
     * Usunięcie lotu z rezerwacją przenosi rezerwację do archiwum i usuwa lot.
     */
    @Test
    @DisplayName("Usunięcie lotu przenosi jego rezerwacje do archiwum")
    void deletingFlightArchivesItsReservations() {
        Reservation reservation = savedReservation("ARCH01");
        Long flightId = reservation.getFlight().getId();

        flightService.delete(flightId);
        entityManager.flush();

        assertThat(flights.existsById(flightId)).isFalse();
        assertThat(reservations.count()).isZero();
        assertThat(archive.existsByReservationNumber("ARCH01")).isTrue();
    }

    /**
     * Usunięcie pasażera z rezerwacją przenosi rezerwację do archiwum i usuwa pasażera.
     */
    @Test
    @DisplayName("Usunięcie pasażera przenosi jego rezerwacje do archiwum")
    void deletingPassengerArchivesItsReservations() {
        Reservation reservation = savedReservation("ARCH02");
        Long passengerId = reservation.getPassenger().getId();

        passengerService.delete(passengerId);
        entityManager.flush();

        assertThat(passengers.existsById(passengerId)).isFalse();
        assertThat(reservations.count()).isZero();
        assertThat(archive.existsByReservationNumber("ARCH02")).isTrue();
    }

    /**
     * Zapisuje w bazie lot, pasażera i rezerwację o podanym numerze.
     */
    private Reservation savedReservation(String number) {
        Flight flight = new Flight();
        flight.setFlightNumber("LO123");
        flight.setDeparture("Warszawa (WAW)");
        flight.setArrival("Kraków (KRK)");
        flight.setDepartureTime(LocalDateTime.now().plusDays(7));
        flight.setDurationMinutes(55);
        flight.setTripType(TripType.ONE_WAY);
        flight.setSeatCount(180);

        Passenger passenger = new Passenger();
        passenger.setFirstName("Jan");
        passenger.setLastName("Kowalski");
        passenger.setEmail("jan.kowalski@example.com");
        passenger.setPhoneNumber("+48123456789");

        Reservation reservation = new Reservation();
        reservation.assignReservationNumber(number);
        reservation.setFlight(flights.save(flight));
        reservation.setPassenger(passengers.save(passenger));
        reservation.setSeatNumber(12);
        return reservations.saveAndFlush(reservation);
    }
}
