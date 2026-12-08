package pl.trzaskoma.flight_reservation.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pl.trzaskoma.flight_reservation.exception.FlightAlreadyDepartedException;
import pl.trzaskoma.flight_reservation.exception.InvalidSeatNumberException;
import pl.trzaskoma.flight_reservation.exception.ReservationNotFoundException;
import pl.trzaskoma.flight_reservation.exception.SeatAlreadyTakenException;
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
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Testy jednostkowe logiki biznesowej rezerwacji: tworzenie, odczyt, zmiana i anulowanie.
 * <p>
 * Repozytorium i generator numerów są zastąpione atrapami (Mockito), więc testy działają bez bazy
 * i bez Springa, są szybkie i sprawdzają wyłącznie reguły z {@link ReservationService}.
 * Atrapa generatora pozwala wymusić konkretne numery, np. kolizję, której nie da się
 * powtarzalnie uzyskać przy prawdziwym losowaniu.
 */
@DisplayName("Serwis rezerwacji: operacje CRUD")
@ExtendWith(MockitoExtension.class)
class ReservationServiceTests {

    @Mock
    private ReservationRepository repository;

    @Mock
    private ArchivedReservationRepository archivedRepository;

    @Mock
    private ReservationNumberGenerator numberGenerator;

    @Mock
    private ArchivedReservationService archivedReservationService;

    @Mock
    private MailService mailService;

    private ReservationService service;

    /**
     * Przed każdym testem tworzy serwis z atrapami repozytoriów, generatora, serwisu archiwum i serwisu maili.
     */
    @BeforeEach
    void setUp() {
        service = new ReservationService(repository, archivedRepository, numberGenerator, archivedReservationService, mailService);
    }

    /**
     * Poprawna rezerwacja dostaje numer z generatora i zostaje zapisana.
     * Atrapa repozytorium zwraca przy zapisie ten sam obiekt, który dostała.
     */
    @Test
    @DisplayName("Tworzy rezerwację i nadaje jej wygenerowany numer")
    void createsReservationWithGeneratedNumber() {
        when(numberGenerator.generate()).thenReturn("ABC234");
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        Reservation created = service.create(reservation(futureFlight(), 12));

        assertThat(created.getReservationNumber()).isEqualTo("ABC234");
        verify(repository).save(created);
    }

    /**
     * Po zapisie rezerwacji pasażer dostaje mailem potwierdzenie.
     */
    @Test
    @DisplayName("Wysyła potwierdzenie rezerwacji po jej utworzeniu")
    void sendsConfirmationAfterCreate() {
        when(numberGenerator.generate()).thenReturn("ABC234");
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        Reservation created = service.create(reservation(futureFlight(), 12));

        verify(mailService).sendReservationConfirmation(created);
    }

    /**
     * Odrzucona rezerwacja (zajęte miejsce) nie wysyła potwierdzenia.
     */
    @Test
    @DisplayName("Nie wysyła potwierdzenia, gdy rezerwacja zostaje odrzucona")
    void doesNotSendConfirmationWhenRejected() {
        Flight flight = futureFlight();
        when(repository.existsByFlightIdAndSeatNumber(flight.getId(), 12)).thenReturn(true);

        assertThatThrownBy(() -> service.create(reservation(flight, 12)))
                .isInstanceOf(SeatAlreadyTakenException.class);
        verify(mailService, never()).sendReservationConfirmation(any());
    }

    /**
     * Gdy pierwszy wylosowany numer jest zajęty, serwis losuje ponownie i nadaje drugi, wolny numer.
     */
    @Test
    @DisplayName("Losuje numer ponownie, gdy wylosowany jest już zajęty")
    void retriesWhenGeneratedNumberIsAlreadyUsed() {
        when(numberGenerator.generate()).thenReturn("TAKEN1", "FREE22");
        when(repository.existsByReservationNumber("TAKEN1")).thenReturn(true);
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        Reservation created = service.create(reservation(futureFlight(), 12));

        assertThat(created.getReservationNumber()).isEqualTo("FREE22");
    }

    /**
     * Numer zajęty przez rezerwację z archiwum też jest traktowany jako zajęty,
     * więc serwis losuje ponownie.
     */
    @Test
    @DisplayName("Losuje numer ponownie, gdy wylosowany jest zajęty przez rezerwację z archiwum")
    void retriesWhenGeneratedNumberIsUsedInArchive() {
        when(numberGenerator.generate()).thenReturn("ARCHIV", "FREE22");
        when(archivedRepository.existsByReservationNumber("ARCHIV")).thenReturn(true);
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        Reservation created = service.create(reservation(futureFlight(), 12));

        assertThat(created.getReservationNumber()).isEqualTo("FREE22");
    }

    /**
     * Gdy generator ciągle zwraca zajęty numer, serwis przerywa po limicie prób
     * zamiast kręcić się w nieskończonej pętli, a rezerwacja nie jest zapisywana.
     */
    @Test
    @DisplayName("Przerywa po 5 nieudanych próbach wylosowania wolnego numeru")
    void failsAfterTooManyNumberCollisions() {
        when(numberGenerator.generate()).thenReturn("TAKEN1");
        when(repository.existsByReservationNumber("TAKEN1")).thenReturn(true);

        assertThatThrownBy(() -> service.create(reservation(futureFlight(), 12)))
                .isInstanceOf(IllegalStateException.class);
        verify(repository, never()).save(any());
    }

    /**
     * Rezerwacja zajętego miejsca kończy się wyjątkiem z numerem miejsca i lotu w komunikacie
     * i nie jest zapisywana.
     */
    @Test
    @DisplayName("Odrzuca rezerwację zajętego miejsca")
    void rejectsSeatAlreadyTaken() {
        Flight flight = futureFlight();
        when(repository.existsByFlightIdAndSeatNumber(flight.getId(), 12)).thenReturn(true);

        assertThatThrownBy(() -> service.create(reservation(flight, 12)))
                .isInstanceOf(SeatAlreadyTakenException.class)
                .hasMessageContaining("12")
                .hasMessageContaining("LO123");
        verify(repository, never()).save(any());
    }

    /**
     * Numer miejsca musi mieścić się w zakresie 1…liczba miejsc.
     * Sprawdza obie granice: miejsce 181 w samolocie ze 180 miejscami oraz miejsce 0.
     */
    @Test
    @DisplayName("Odrzuca numer miejsca spoza zakresu 1…liczba miejsc")
    void rejectsSeatOutsideOfPlane() {
        assertThatThrownBy(() -> service.create(reservation(futureFlight(), 181)))
                .isInstanceOf(InvalidSeatNumberException.class);
        assertThatThrownBy(() -> service.create(reservation(futureFlight(), 0)))
                .isInstanceOf(InvalidSeatNumberException.class);
        verify(repository, never()).save(any());
    }

    /**
     * Nie można zarezerwować miejsca na lot, którego data wylotu już minęła.
     */
    @Test
    @DisplayName("Odrzuca rezerwację na lot, który już się odbył")
    void rejectsReservationForDepartedFlight() {
        Flight flight = futureFlight();
        flight.setDepartureTime(LocalDateTime.now().minusHours(1));

        assertThatThrownBy(() -> service.create(reservation(flight, 12)))
                .isInstanceOf(FlightAlreadyDepartedException.class);
        verify(repository, never()).save(any());
    }

    /**
     * Istniejąca rezerwacja jest zwracana po id.
     */
    @Test
    @DisplayName("Zwraca rezerwację po id")
    void returnsReservationById() {
        Reservation reservation = reservation(futureFlight(), 12);
        when(repository.findById(1L)).thenReturn(Optional.of(reservation));

        assertThat(service.getById(1L)).isSameAs(reservation);
    }

    /**
     * Brak rezerwacji o podanym id kończy się wyjątkiem z tym id w komunikacie.
     */
    @Test
    @DisplayName("Rzuca wyjątek, gdy rezerwacja o podanym id nie istnieje")
    void throwsWhenReservationNotFound() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getById(99L))
                .isInstanceOf(ReservationNotFoundException.class)
                .hasMessageContaining("99");
    }

    /**
     * Zwraca wszystkie rezerwacje z repozytorium.
     */
    @Test
    @DisplayName("Zwraca wszystkie rezerwacje")
    void returnsAllReservations() {
        List<Reservation> reservations = List.of(reservation(futureFlight(), 1), reservation(futureFlight(), 2));
        when(repository.findAll()).thenReturn(reservations);

        assertThat(service.getAll()).containsExactlyElementsOf(reservations);
    }

    /**
     * Zmiana na wolne miejsce przepisuje miejsce i pasażera, a numer rezerwacji zostaje ten sam.
     */
    @Test
    @DisplayName("Zmienia miejsce i pasażera w rezerwacji")
    void updatesSeatAndPassenger() {
        Flight flight = futureFlight();
        Reservation existing = reservation(flight, 12);
        existing.assignReservationNumber("ABC234");
        when(repository.findById(1L)).thenReturn(Optional.of(existing));
        Passenger newPassenger = new Passenger();

        Reservation updated = service.update(1L, reservation(flight, 20, newPassenger));

        assertThat(updated).isSameAs(existing);
        assertThat(updated.getSeatNumber()).isEqualTo(20);
        assertThat(updated.getPassenger()).isSameAs(newPassenger);
        assertThat(updated.getReservationNumber()).isEqualTo("ABC234");
    }

    /**
     * Pozostawienie tego samego miejsca w tym samym locie (np. przy zmianie samego pasażera)
     * nie jest traktowane jako rezerwacja zajętego miejsca.
     */
    @Test
    @DisplayName("Pozwala zachować własne miejsce przy zmianie rezerwacji")
    void updateKeepingSameSeatIsAllowed() {
        Flight flight = futureFlight();
        when(repository.findById(1L)).thenReturn(Optional.of(reservation(flight, 12)));

        Reservation updated = service.update(1L, reservation(flight, 12));

        assertThat(updated.getSeatNumber()).isEqualTo(12);
        verify(repository, never()).existsByFlightIdAndSeatNumber(any(), anyInt());
    }

    /**
     * Zmiana na miejsce zajęte przez inną rezerwację kończy się wyjątkiem, a miejsce się nie zmienia.
     */
    @Test
    @DisplayName("Odrzuca zmianę na zajęte miejsce")
    void updateRejectsSeatAlreadyTaken() {
        Flight flight = futureFlight();
        Reservation existing = reservation(flight, 12);
        when(repository.findById(1L)).thenReturn(Optional.of(existing));
        when(repository.existsByFlightIdAndSeatNumber(flight.getId(), 20)).thenReturn(true);

        assertThatThrownBy(() -> service.update(1L, reservation(flight, 20)))
                .isInstanceOf(SeatAlreadyTakenException.class);
        assertThat(existing.getSeatNumber()).isEqualTo(12);
    }

    /**
     * Zmiana nieistniejącej rezerwacji kończy się wyjątkiem.
     */
    @Test
    @DisplayName("Rzuca wyjątek przy zmianie nieistniejącej rezerwacji")
    void throwsWhenUpdatingMissingReservation() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(99L, reservation(futureFlight(), 12)))
                .isInstanceOf(ReservationNotFoundException.class);
    }

    /**
     * Anulowanie najpierw zapisuje kopię rezerwacji w archiwum, a dopiero potem usuwa ją z aktywnych.
     */
    @Test
    @DisplayName("Anulowanie przenosi rezerwację do archiwum")
    void cancelArchivesReservation() {
        Reservation reservation = reservation(futureFlight(), 12);
        when(repository.findById(1L)).thenReturn(Optional.of(reservation));

        service.cancel(1L);

        InOrder order = inOrder(archivedReservationService, repository);
        order.verify(archivedReservationService).archive(reservation);
        order.verify(repository).delete(reservation);
    }

    /**
     * Wszystkie rezerwacje lotu trafiają do archiwum i są usuwane z aktywnych rezerwacji.
     */
    @Test
    @DisplayName("Archiwizuje wszystkie rezerwacje lotu")
    void archivesAllReservationsOfFlight() {
        Reservation first = reservation(futureFlight(), 1);
        Reservation second = reservation(futureFlight(), 2);
        when(repository.findByFlightId(1L)).thenReturn(List.of(first, second));

        service.archiveAllByFlight(1L);

        verify(archivedReservationService).archive(first);
        verify(archivedReservationService).archive(second);
        verify(repository).delete(first);
        verify(repository).delete(second);
    }

    /**
     * Wszystkie rezerwacje pasażera trafiają do archiwum i są usuwane z aktywnych rezerwacji.
     */
    @Test
    @DisplayName("Archiwizuje wszystkie rezerwacje pasażera")
    void archivesAllReservationsOfPassenger() {
        Reservation first = reservation(futureFlight(), 1);
        Reservation second = reservation(futureFlight(), 2);
        when(repository.findByPassengerId(1L)).thenReturn(List.of(first, second));

        service.archiveAllByPassenger(1L);

        verify(archivedReservationService).archive(first);
        verify(archivedReservationService).archive(second);
        verify(repository).delete(first);
        verify(repository).delete(second);
    }

    /**
     * Anulowanie nieistniejącej rezerwacji kończy się wyjątkiem, a nic nie trafia do archiwum.
     */
    @Test
    @DisplayName("Rzuca wyjątek przy anulowaniu nieistniejącej rezerwacji")
    void throwsWhenCancellingMissingReservation() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.cancel(99L))
                .isInstanceOf(ReservationNotFoundException.class)
                .hasMessageContaining("99");
        verify(archivedReservationService, never()).archive(any());
    }

    /**
     * Tworzy lot z wylotem za tydzień i 180 miejscami - poprawny do rezerwacji.
     */
    private static Flight futureFlight() {
        Flight flight = new Flight();
        flight.setId(1L);
        flight.setFlightNumber("LO123");
        flight.setDeparture("Warszawa (WAW)");
        flight.setArrival("Kraków (KRK)");
        flight.setDepartureTime(LocalDateTime.now().plusDays(7));
        flight.setDurationMinutes(55);
        flight.setTripType(TripType.ONE_WAY);
        flight.setSeatCount(180);
        return flight;
    }

    /**
     * Tworzy rezerwację wybranego miejsca w podanym locie (bez numeru rezerwacji).
     */
    private static Reservation reservation(Flight flight, int seat) {
        return reservation(flight, seat, new Passenger());
    }

    /**
     * Tworzy rezerwację wybranego miejsca w podanym locie dla podanego pasażera (bez numeru rezerwacji).
     */
    private static Reservation reservation(Flight flight, int seat, Passenger passenger) {
        Reservation reservation = new Reservation();
        reservation.setFlight(flight);
        reservation.setPassenger(passenger);
        reservation.setSeatNumber(seat);
        return reservation;
    }
}
