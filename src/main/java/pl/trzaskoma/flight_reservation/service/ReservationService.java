package pl.trzaskoma.flight_reservation.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.trzaskoma.flight_reservation.exception.FlightAlreadyDepartedException;
import pl.trzaskoma.flight_reservation.exception.InvalidSeatNumberException;
import pl.trzaskoma.flight_reservation.exception.ReservationNotFoundException;
import pl.trzaskoma.flight_reservation.exception.SeatAlreadyTakenException;
import pl.trzaskoma.flight_reservation.model.ArchivedReservation;
import pl.trzaskoma.flight_reservation.model.Flight;
import pl.trzaskoma.flight_reservation.model.Reservation;
import pl.trzaskoma.flight_reservation.repository.ArchivedReservationRepository;
import pl.trzaskoma.flight_reservation.repository.ReservationRepository;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReservationService {

    static final int MAX_NUMBER_ATTEMPTS = 5;

    private final ReservationRepository reservationRepository;
    private final ArchivedReservationRepository archivedReservationRepository;
    private final ReservationNumberGenerator numberGenerator;
    private final ArchivedReservationService archivedReservationService;
    private final MailService mailService;

    /**
     * Tworzy rezerwację po sprawdzeniu, czy wybrane miejsce można zarezerwować.
     *
     * @param reservation rezerwacja z ustawionym lotem, pasażerem i numerem miejsca
     * Po zapisie pasażer dostaje mailem potwierdzenie rezerwacji.
     *
     * @return zapisana rezerwacja z nadanym numerem rezerwacji
     * @throws FlightAlreadyDepartedException gdy lot już się odbył
     * @throws InvalidSeatNumberException gdy numer miejsca jest spoza zakresu 1…liczba miejsc w samolocie
     * @throws SeatAlreadyTakenException gdy miejsce jest już zarezerwowane
     */
    @Transactional
    public Reservation create(Reservation reservation) {
        validateSeat(reservation.getFlight(), reservation.getSeatNumber());

        // Numer nadajemy dopiero po walidacji, żeby nie losować go dla odrzuconych rezerwacji.
        reservation.assignReservationNumber(generateUniqueNumber());
        Reservation saved = reservationRepository.save(reservation);
        mailService.sendReservationConfirmation(saved);
        return saved;
    }

    /**
     * Zwraca rezerwację o podanym id.
     *
     * @param id identyfikator rezerwacji
     * @return znaleziona rezerwacja
     * @throws ReservationNotFoundException gdy rezerwacja nie istnieje
     */
    @Transactional(readOnly = true)
    public Reservation getById(Long id) {
        return reservationRepository.findById(id)
                .orElseThrow(() -> new ReservationNotFoundException(id));
    }

    /**
     * Zwraca wszystkie aktywne rezerwacje (bez zarchiwizowanych).
     *
     * @return lista rezerwacji (pusta, gdy nie ma żadnej)
     */
    @Transactional(readOnly = true)
    public List<Reservation> getAll() {
        return reservationRepository.findAll();
    }

    /**
     * Zwraca wszystkie rezerwacje w danym locie.
     *
     * @param flightId identyfikator lotu
     * @return lista rezerwacji (pusta, gdy lot nie ma rezerwacji)
     */
    @Transactional(readOnly = true)
    public List<Reservation> getAllByFlight(Long flightId) {
        return reservationRepository.findByFlightId(flightId);
    }

    /**
     * Zwraca rezerwacje w locie, których miejsce nie istnieje przy podanej liczbie miejsc.
     *
     * @param flightId  identyfikator lotu
     * @param seatCount liczba miejsc w samolocie
     * @return rezerwacje z numerem miejsca większym niż {@code seatCount}
     */
    @Transactional(readOnly = true)
    public List<Reservation> getAllWithSeatOutsideRange(Long flightId, int seatCount) {
        return reservationRepository.findByFlightIdAndSeatNumberGreaterThan(flightId, seatCount);
    }

    /**
     * Zmienia lot, pasażera lub miejsce w rezerwacji. Numer rezerwacji się nie zmienia.
     * Nowe miejsce przechodzi tę samą walidację co przy tworzeniu rezerwacji.
     *
     * @param id      identyfikator rezerwacji do zmiany
     * @param updated nowe dane rezerwacji (lot, pasażer, numer miejsca)
     * @return rezerwacja po zmianie
     * @throws ReservationNotFoundException gdy rezerwacja nie istnieje
     * @throws FlightAlreadyDepartedException gdy nowy lot już się odbył
     * @throws InvalidSeatNumberException gdy numer miejsca jest spoza zakresu 1…liczba miejsc w samolocie
     * @throws SeatAlreadyTakenException gdy nowe miejsce jest już zarezerwowane
     */
    @Transactional
    public Reservation update(Long id, Reservation updated) {
        Reservation reservation = getById(id);
        Flight newFlight = updated.getFlight();
        int newSeat = updated.getSeatNumber();

        // Pozostanie na tym samym miejscu w tym samym locie nie jest konfliktem z samym sobą.
        boolean sameSeat = reservation.getFlight().getId().equals(newFlight.getId())
                && reservation.getSeatNumber() == newSeat;
        if (!sameSeat) {
            validateSeat(newFlight, newSeat);
        }

        reservation.setFlight(newFlight);
        reservation.setPassenger(updated.getPassenger());
        reservation.setSeatNumber(newSeat);
        // Bez save(): encja pobrana w tej transakcji jest śledzona przez Hibernate,
        // więc zmiany zapisują się automatycznie przy zatwierdzeniu transakcji.
        return reservation;
    }

    /**
     * Anuluje rezerwację. Rezerwacja nie znika bez śladu, tylko jest przenoszona do archiwum,
     * żeby historia rezerwacji pozostała do odczytu. Pasażer dostaje mail z potwierdzeniem anulowania.
     *
     * @param id identyfikator rezerwacji
     * @throws ReservationNotFoundException gdy rezerwacja nie istnieje
     */
    @Transactional
    public void cancel(Long id) {
        ArchivedReservation archived = archiveAndDelete(getById(id));
        mailService.sendReservationCancelled(archived);
    }

    /**
     * Przenosi do archiwum wszystkie rezerwacje w danym locie. Wywoływane przed usunięciem lotu.
     *
     * @param flightId identyfikator lotu
     * @return wpisy w archiwum, np. do powiadomienia pasażerów o odwołaniu lotu
     */
    @Transactional
    public List<ArchivedReservation> archiveAllByFlight(Long flightId) {
        return reservationRepository.findByFlightId(flightId).stream()
                .map(this::archiveAndDelete)
                .toList();
    }

    /**
     * Przenosi do archiwum wszystkie rezerwacje pasażera. Wywoływane przed usunięciem pasażera.
     *
     * @param passengerId identyfikator pasażera
     */
    @Transactional
    public void archiveAllByPassenger(Long passengerId) {
        reservationRepository.findByPassengerId(passengerId).forEach(this::archiveAndDelete);
    }

    /**
     * Usuwa rezerwację z aktywnych rezerwacji.
     * <p>
     * Nie jest publiczna, bo rezerwacji nie usuwamy bez archiwizacji - z zewnątrz dostępne jest
     * tylko {@link #cancel(Long)}, które najpierw zapisuje kopię w archiwum.
     * <p>
     * Bez własnego {@code @Transactional}: wywoływana z wnętrza tej klasy, więc działa w transakcji
     * metody, która ją wywołała ({@link #cancel(Long)}, {@link #archiveAllByFlight(Long)}...).
     *
     * @param reservation rezerwacja do usunięcia
     */
    private void delete(Reservation reservation) {
        reservationRepository.delete(reservation);
    }

    /**
     * Zapisuje kopię rezerwacji w archiwum, a potem usuwa ją z aktywnych rezerwacji.
     */
    private ArchivedReservation archiveAndDelete(Reservation reservation) {
        // Jedna transakcja: jeśli usunięcie się nie uda, kopia w archiwum też nie zostanie zapisana,
        // więc rezerwacja nigdy nie będzie jednocześnie w obu tabelach ani w żadnej.
        ArchivedReservation archived = archivedReservationService.archive(reservation);
        delete(reservation);
        return archived;
    }

    /**
     * Sprawdza, czy miejsce w locie można zarezerwować.
     *
     * @throws FlightAlreadyDepartedException gdy lot już się odbył
     * @throws InvalidSeatNumberException gdy numer miejsca jest spoza zakresu 1…liczba miejsc w samolocie
     * @throws SeatAlreadyTakenException gdy miejsce jest już zarezerwowane
     */
    private void validateSeat(Flight flight, int seat) {
        if (flight.getDepartureTime().isBefore(LocalDateTime.now())) {
            throw new FlightAlreadyDepartedException(flight.getFlightNumber());
        }
        if (seat < 1 || seat > flight.getSeatCount()) {
            throw new InvalidSeatNumberException(flight.getFlightNumber(), seat, flight.getSeatCount());
        }
        // Sprawdzenie w kodzie daje czytelny komunikat dla użytkownika. Przy dwóch równoczesnych
        // rezerwacjach tego samego miejsca obie mogą je przejść - wtedy chroni unikalny indeks w bazie.
        if (reservationRepository.existsByFlightIdAndSeatNumber(flight.getId(), seat)) {
            throw new SeatAlreadyTakenException(flight.getFlightNumber(), seat);
        }
    }

    /**
     * Losuje numer i sprawdza w bazie, czy nie jest zajęty. Kolizja jest bardzo mało prawdopodobna,
     * ale limit prób chroni przed nieskończoną pętlą (np. gdyby generator był błędny).
     */
    private String generateUniqueNumber() {
        for (int attempt = 0; attempt < MAX_NUMBER_ATTEMPTS; attempt++) {
            String number = numberGenerator.generate();
            // Numer nie może się powtórzyć także z rezerwacją z archiwum.
            if (!reservationRepository.existsByReservationNumber(number)
                    && !archivedReservationRepository.existsByReservationNumber(number)) {
                return number;
            }
        }
        throw new IllegalStateException(
                "Could not generate a unique reservation number in " + MAX_NUMBER_ATTEMPTS + " attempts");
    }
}
