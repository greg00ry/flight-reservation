package pl.trzaskoma.flight_reservation.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pl.trzaskoma.flight_reservation.exception.FlightNotFoundException;
import pl.trzaskoma.flight_reservation.model.Flight;
import pl.trzaskoma.flight_reservation.model.TripType;
import pl.trzaskoma.flight_reservation.repository.FlightRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Testy jednostkowe operacji CRUD na lotach.
 * Repozytorium jest zastąpione atrapą (Mockito), więc testy działają bez bazy i bez Springa.
 */
@DisplayName("Serwis lotów: operacje CRUD")
@ExtendWith(MockitoExtension.class)
class FlightServiceTests {

    @Mock
    private FlightRepository repository;

    @Mock
    private ArchivedReservationService archivedReservationService;

    private FlightService service;

    /**
     * Przed każdym testem tworzy serwis z atrapami repozytorium i serwisu archiwum.
     */
    @BeforeEach
    void setUp() {
        service = new FlightService(repository, archivedReservationService);
    }

    /**
     * Nowy lot jest przekazywany do repozytorium i zwracany po zapisie.
     */
    @Test
    @DisplayName("Zapisuje nowy lot")
    void createsFlight() {
        Flight flight = flight("LO123");
        when(repository.save(flight)).thenReturn(flight);

        Flight created = service.create(flight);

        assertThat(created).isSameAs(flight);
        verify(repository).save(flight);
    }

    /**
     * Istniejący lot jest zwracany po id.
     */
    @Test
    @DisplayName("Zwraca lot po id")
    void returnsFlightById() {
        Flight flight = flight("LO123");
        when(repository.findById(1L)).thenReturn(Optional.of(flight));

        assertThat(service.getById(1L)).isSameAs(flight);
    }

    /**
     * Brak lotu o podanym id kończy się wyjątkiem z tym id w komunikacie.
     */
    @Test
    @DisplayName("Rzuca wyjątek, gdy lot o podanym id nie istnieje")
    void throwsWhenFlightNotFound() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getById(99L))
                .isInstanceOf(FlightNotFoundException.class)
                .hasMessageContaining("99");
    }

    /**
     * Zwraca wszystkie loty z repozytorium.
     */
    @Test
    @DisplayName("Zwraca wszystkie loty")
    void returnsAllFlights() {
        List<Flight> flights = List.of(flight("LO123"), flight("FR1234"));
        when(repository.findAll()).thenReturn(flights);

        assertThat(service.getAll()).containsExactlyElementsOf(flights);
    }

    /**
     * Aktualizacja przepisuje wszystkie dane na istniejący lot.
     * Nie sprawdza save(), bo serwis go nie wywołuje - zmiany zapisuje Hibernate przy końcu transakcji.
     */
    @Test
    @DisplayName("Aktualizuje dane istniejącego lotu")
    void updatesFlight() {
        Flight existing = flight("LO123");
        when(repository.findById(1L)).thenReturn(Optional.of(existing));
        LocalDateTime newDepartureTime = LocalDateTime.of(2027, 3, 15, 10, 30);
        Flight changes = new Flight();
        changes.setFlightNumber("LO456");
        changes.setDeparture("Gdańsk (GDN)");
        changes.setArrival("Londyn (LHR)");
        changes.setDepartureTime(newDepartureTime);
        changes.setDurationMinutes(130);
        changes.setTripType(TripType.ROUND_TRIP);
        changes.setSeatCount(150);

        Flight updated = service.update(1L, changes);

        assertThat(updated).isSameAs(existing);
        assertThat(updated.getFlightNumber()).isEqualTo("LO456");
        assertThat(updated.getDeparture()).isEqualTo("Gdańsk (GDN)");
        assertThat(updated.getArrival()).isEqualTo("Londyn (LHR)");
        assertThat(updated.getDepartureTime()).isEqualTo(newDepartureTime);
        assertThat(updated.getDurationMinutes()).isEqualTo(130);
        assertThat(updated.getTripType()).isEqualTo(TripType.ROUND_TRIP);
        assertThat(updated.getSeatCount()).isEqualTo(150);
    }

    /**
     * Aktualizacja nieistniejącego lotu kończy się wyjątkiem.
     */
    @Test
    @DisplayName("Rzuca wyjątek przy aktualizacji nieistniejącego lotu")
    void throwsWhenUpdatingMissingFlight() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(99L, flight("LO123")))
                .isInstanceOf(FlightNotFoundException.class);
    }

    /**
     * Przed usunięciem lotu jego rezerwacje są przenoszone do archiwum - w tej kolejności,
     * bo baza nie pozwala usunąć lotu, na który wskazują rezerwacje.
     */
    @Test
    @DisplayName("Archiwizuje rezerwacje lotu, a potem usuwa lot")
    void deletesFlight() {
        when(repository.existsById(1L)).thenReturn(true);

        service.delete(1L);

        InOrder order = inOrder(archivedReservationService, repository);
        order.verify(archivedReservationService).archiveByFlight(1L);
        order.verify(repository).deleteById(1L);
    }

    /**
     * Usunięcie nieistniejącego lotu kończy się wyjątkiem, a repozytorium nie jest proszone o usunięcie.
     */
    @Test
    @DisplayName("Rzuca wyjątek przy usuwaniu nieistniejącego lotu")
    void throwsWhenDeletingMissingFlight() {
        when(repository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> service.delete(99L))
                .isInstanceOf(FlightNotFoundException.class);
        verify(repository, never()).deleteById(any());
    }

    /**
     * Tworzy lot Warszawa - Kraków o podanym numerze, z wylotem za tydzień i 180 miejscami.
     */
    private static Flight flight(String flightNumber) {
        Flight flight = new Flight();
        flight.setFlightNumber(flightNumber);
        flight.setDeparture("Warszawa (WAW)");
        flight.setArrival("Kraków (KRK)");
        flight.setDepartureTime(LocalDateTime.now().plusDays(7));
        flight.setDurationMinutes(55);
        flight.setTripType(TripType.ONE_WAY);
        flight.setSeatCount(180);
        return flight;
    }
}
