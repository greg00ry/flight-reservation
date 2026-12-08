package pl.trzaskoma.flight_reservation.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pl.trzaskoma.flight_reservation.exception.PassengerNotFoundException;
import pl.trzaskoma.flight_reservation.model.Passenger;
import pl.trzaskoma.flight_reservation.repository.PassengerRepository;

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
 * Testy jednostkowe operacji CRUD na pasażerach.
 * Repozytorium jest zastąpione atrapą (Mockito), więc testy działają bez bazy i bez Springa.
 */
@DisplayName("Serwis pasażerów: operacje CRUD")
@ExtendWith(MockitoExtension.class)
class PassengerServiceTests {

    @Mock
    private PassengerRepository repository;

    @Mock
    private ArchivedReservationService archivedReservationService;

    private PassengerService service;

    /**
     * Przed każdym testem tworzy serwis z atrapami repozytorium i serwisu archiwum.
     */
    @BeforeEach
    void setUp() {
        service = new PassengerService(repository, archivedReservationService);
    }

    /**
     * Nowy pasażer jest przekazywany do repozytorium i zwracany po zapisie.
     */
    @Test
    @DisplayName("Zapisuje nowego pasażera")
    void createsPassenger() {
        Passenger passenger = passenger("Jan", "Kowalski");
        when(repository.save(passenger)).thenReturn(passenger);

        Passenger created = service.create(passenger);

        assertThat(created).isSameAs(passenger);
        verify(repository).save(passenger);
    }

    /**
     * Istniejący pasażer jest zwracany po id.
     */
    @Test
    @DisplayName("Zwraca pasażera po id")
    void returnsPassengerById() {
        Passenger passenger = passenger("Jan", "Kowalski");
        when(repository.findById(1L)).thenReturn(Optional.of(passenger));

        assertThat(service.getById(1L)).isSameAs(passenger);
    }

    /**
     * Brak pasażera o podanym id kończy się wyjątkiem z tym id w komunikacie.
     */
    @Test
    @DisplayName("Rzuca wyjątek, gdy pasażer o podanym id nie istnieje")
    void throwsWhenPassengerNotFound() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getById(99L))
                .isInstanceOf(PassengerNotFoundException.class)
                .hasMessageContaining("99");
    }

    /**
     * Zwraca wszystkich pasażerów z repozytorium.
     */
    @Test
    @DisplayName("Zwraca wszystkich pasażerów")
    void returnsAllPassengers() {
        List<Passenger> passengers = List.of(passenger("Jan", "Kowalski"), passenger("Anna", "Nowak"));
        when(repository.findAll()).thenReturn(passengers);

        assertThat(service.getAll()).containsExactlyElementsOf(passengers);
    }

    /**
     * Aktualizacja przepisuje wszystkie dane na istniejącego pasażera.
     * Nie sprawdza save(), bo serwis go nie wywołuje - zmiany zapisuje Hibernate przy końcu transakcji.
     */
    @Test
    @DisplayName("Aktualizuje dane istniejącego pasażera")
    void updatesPassenger() {
        Passenger existing = passenger("Jan", "Kowalski");
        when(repository.findById(1L)).thenReturn(Optional.of(existing));
        Passenger changes = passenger("Janusz", "Nowak");
        changes.setEmail("janusz.nowak@example.com");
        changes.setPhoneNumber("+48987654321");

        Passenger updated = service.update(1L, changes);

        assertThat(updated).isSameAs(existing);
        assertThat(updated.getFirstName()).isEqualTo("Janusz");
        assertThat(updated.getLastName()).isEqualTo("Nowak");
        assertThat(updated.getEmail()).isEqualTo("janusz.nowak@example.com");
        assertThat(updated.getPhoneNumber()).isEqualTo("+48987654321");
    }

    /**
     * Aktualizacja nieistniejącego pasażera kończy się wyjątkiem.
     */
    @Test
    @DisplayName("Rzuca wyjątek przy aktualizacji nieistniejącego pasażera")
    void throwsWhenUpdatingMissingPassenger() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(99L, passenger("Jan", "Kowalski")))
                .isInstanceOf(PassengerNotFoundException.class);
    }

    /**
     * Przed usunięciem pasażera jego rezerwacje są przenoszone do archiwum - w tej kolejności,
     * bo baza nie pozwala usunąć pasażera, na którego wskazują rezerwacje.
     */
    @Test
    @DisplayName("Archiwizuje rezerwacje pasażera, a potem usuwa pasażera")
    void deletesPassenger() {
        when(repository.existsById(1L)).thenReturn(true);

        service.delete(1L);

        InOrder order = inOrder(archivedReservationService, repository);
        order.verify(archivedReservationService).archiveByPassenger(1L);
        order.verify(repository).deleteById(1L);
    }

    /**
     * Usunięcie nieistniejącego pasażera kończy się wyjątkiem, a repozytorium nie jest proszone o usunięcie.
     */
    @Test
    @DisplayName("Rzuca wyjątek przy usuwaniu nieistniejącego pasażera")
    void throwsWhenDeletingMissingPassenger() {
        when(repository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> service.delete(99L))
                .isInstanceOf(PassengerNotFoundException.class);
        verify(repository, never()).deleteById(any());
    }

    /**
     * Tworzy pasażera o podanym imieniu i nazwisku z poprawnym emailem i telefonem.
     */
    private static Passenger passenger(String firstName, String lastName) {
        Passenger passenger = new Passenger();
        passenger.setFirstName(firstName);
        passenger.setLastName(lastName);
        passenger.setEmail("jan.kowalski@example.com");
        passenger.setPhoneNumber("+48123456789");
        return passenger;
    }
}
