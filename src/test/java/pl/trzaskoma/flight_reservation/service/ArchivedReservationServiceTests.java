package pl.trzaskoma.flight_reservation.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pl.trzaskoma.flight_reservation.exception.ArchivedReservationNotFoundException;
import pl.trzaskoma.flight_reservation.model.ArchivedReservation;
import pl.trzaskoma.flight_reservation.model.Flight;
import pl.trzaskoma.flight_reservation.model.Passenger;
import pl.trzaskoma.flight_reservation.model.Reservation;
import pl.trzaskoma.flight_reservation.model.TripType;
import pl.trzaskoma.flight_reservation.repository.ArchivedReservationRepository;
import pl.trzaskoma.flight_reservation.repository.ReservationRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Testy jednostkowe archiwizacji rezerwacji i odczytu archiwum.
 * Repozytoria są zastąpione atrapami (Mockito), więc testy działają bez bazy i bez Springa.
 */
@DisplayName("Serwis archiwum rezerwacji")
@ExtendWith(MockitoExtension.class)
class ArchivedReservationServiceTests {

    private static final LocalDateTime DEPARTURE_TIME = LocalDateTime.of(2027, 3, 15, 10, 30);

    @Mock
    private ArchivedReservationRepository archivedRepository;

    @Mock
    private ReservationRepository reservationRepository;

    private ArchivedReservationService service;

    /**
     * Przed każdym testem tworzy serwis z atrapami repozytoriów.
     */
    @BeforeEach
    void setUp() {
        service = new ArchivedReservationService(archivedRepository, reservationRepository);
    }

    /**
     * Archiwizacja zapisuje w archiwum kopię danych rezerwacji, lotu i pasażera
     * oraz datę archiwizacji. Atrapa repozytorium zwraca przy zapisie ten sam obiekt, który dostała.
     */
    @Test
    @DisplayName("Zapisuje w archiwum kopię danych rezerwacji, lotu i pasażera")
    void archiveCopiesReservationData() {
        when(archivedRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        ArchivedReservation archived = service.archive(reservation());

        assertThat(archived.getReservationNumber()).isEqualTo("K7XQ2M");
        assertThat(archived.getSeatNumber()).isEqualTo(12);
        assertThat(archived.getFlightNumber()).isEqualTo("LO123");
        assertThat(archived.getDeparture()).isEqualTo("Warszawa (WAW)");
        assertThat(archived.getArrival()).isEqualTo("Kraków (KRK)");
        assertThat(archived.getDepartureTime()).isEqualTo(DEPARTURE_TIME);
        assertThat(archived.getPassengerFirstName()).isEqualTo("Jan");
        assertThat(archived.getPassengerLastName()).isEqualTo("Kowalski");
        assertThat(archived.getPassengerEmail()).isEqualTo("jan.kowalski@example.com");
        assertThat(archived.getPassengerPhoneNumber()).isEqualTo("+48123456789");
        assertThat(archived.getArchivedAt()).isNotNull();
    }

    /**
     * Po archiwizacji rezerwacja jest usuwana z aktywnych rezerwacji.
     */
    @Test
    @DisplayName("Usuwa zarchiwizowaną rezerwację z aktywnych rezerwacji")
    void archiveDeletesReservation() {
        Reservation reservation = reservation();

        service.archive(reservation);

        verify(reservationRepository).delete(reservation);
    }

    /**
     * Wszystkie rezerwacje lotu trafiają do archiwum i są usuwane z aktywnych rezerwacji.
     */
    @Test
    @DisplayName("Archiwizuje wszystkie rezerwacje lotu")
    void archivesAllReservationsOfFlight() {
        Reservation first = reservation();
        Reservation second = reservation();
        when(reservationRepository.findByFlightId(1L)).thenReturn(List.of(first, second));

        service.archiveByFlight(1L);

        verify(archivedRepository, times(2)).save(any());
        verify(reservationRepository).delete(first);
        verify(reservationRepository).delete(second);
    }

    /**
     * Wszystkie rezerwacje pasażera trafiają do archiwum i są usuwane z aktywnych rezerwacji.
     */
    @Test
    @DisplayName("Archiwizuje wszystkie rezerwacje pasażera")
    void archivesAllReservationsOfPassenger() {
        Reservation first = reservation();
        Reservation second = reservation();
        when(reservationRepository.findByPassengerId(1L)).thenReturn(List.of(first, second));

        service.archiveByPassenger(1L);

        verify(archivedRepository, times(2)).save(any());
        verify(reservationRepository).delete(first);
        verify(reservationRepository).delete(second);
    }

    /**
     * Istniejący wpis archiwum jest zwracany po id.
     */
    @Test
    @DisplayName("Zwraca zarchiwizowaną rezerwację po id")
    void returnsArchivedReservationById() {
        ArchivedReservation archived = new ArchivedReservation(reservation());
        when(archivedRepository.findById(1L)).thenReturn(Optional.of(archived));

        assertThat(service.getById(1L)).isSameAs(archived);
    }

    /**
     * Brak wpisu archiwum o podanym id kończy się wyjątkiem z tym id w komunikacie.
     */
    @Test
    @DisplayName("Rzuca wyjątek, gdy zarchiwizowana rezerwacja o podanym id nie istnieje")
    void throwsWhenArchivedReservationNotFound() {
        when(archivedRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getById(99L))
                .isInstanceOf(ArchivedReservationNotFoundException.class)
                .hasMessageContaining("99");
    }

    /**
     * Zwraca wszystkie wpisy z archiwum.
     */
    @Test
    @DisplayName("Zwraca wszystkie zarchiwizowane rezerwacje")
    void returnsAllArchivedReservations() {
        List<ArchivedReservation> archived = List.of(new ArchivedReservation(reservation()));
        when(archivedRepository.findAll()).thenReturn(archived);

        assertThat(service.getAll()).containsExactlyElementsOf(archived);
    }

    /**
     * Tworzy rezerwację K7XQ2M miejsca 12 w locie LO123 dla pasażera Jana Kowalskiego.
     */
    private static Reservation reservation() {
        Flight flight = new Flight();
        flight.setFlightNumber("LO123");
        flight.setDeparture("Warszawa (WAW)");
        flight.setArrival("Kraków (KRK)");
        flight.setDepartureTime(DEPARTURE_TIME);
        flight.setDurationMinutes(55);
        flight.setTripType(TripType.ONE_WAY);
        flight.setSeatCount(180);

        Passenger passenger = new Passenger();
        passenger.setFirstName("Jan");
        passenger.setLastName("Kowalski");
        passenger.setEmail("jan.kowalski@example.com");
        passenger.setPhoneNumber("+48123456789");

        Reservation reservation = new Reservation();
        reservation.assignReservationNumber("K7XQ2M");
        reservation.setFlight(flight);
        reservation.setPassenger(passenger);
        reservation.setSeatNumber(12);
        return reservation;
    }
}
