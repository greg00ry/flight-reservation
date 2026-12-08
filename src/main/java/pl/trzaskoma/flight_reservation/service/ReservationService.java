package pl.trzaskoma.flight_reservation.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.trzaskoma.flight_reservation.exception.FlightAlreadyDepartedException;
import pl.trzaskoma.flight_reservation.exception.InvalidSeatNumberException;
import pl.trzaskoma.flight_reservation.exception.ReservationNotFoundException;
import pl.trzaskoma.flight_reservation.exception.SeatAlreadyTakenException;
import pl.trzaskoma.flight_reservation.model.Flight;
import pl.trzaskoma.flight_reservation.model.Reservation;
import pl.trzaskoma.flight_reservation.repository.ArchivedReservationRepository;
import pl.trzaskoma.flight_reservation.repository.ReservationRepository;

@Service
@RequiredArgsConstructor
public class ReservationService {

    static final int MAX_NUMBER_ATTEMPTS = 5;

    private final ReservationRepository reservationRepository;
    private final ArchivedReservationRepository archivedReservationRepository;
    private final ReservationNumberGenerator numberGenerator;
    private final ArchivedReservationService archivedReservationService;

    /**
     * Tworzy rezerwację po sprawdzeniu, czy wybrane miejsce można zarezerwować.
     *
     * @param reservation rezerwacja z ustawionym lotem, pasażerem i numerem miejsca
     * @return zapisana rezerwacja z nadanym numerem rezerwacji
     * @throws FlightAlreadyDepartedException gdy lot już się odbył
     * @throws InvalidSeatNumberException gdy numer miejsca jest spoza zakresu 1…liczba miejsc w samolocie
     * @throws SeatAlreadyTakenException gdy miejsce jest już zarezerwowane
     */
    @Transactional
    public Reservation create(Reservation reservation) {
        Flight flight = reservation.getFlight();
        int seat = reservation.getSeatNumber();

        if (reservation.isFlightDeparted()) {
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

        // Numer nadajemy dopiero po walidacji, żeby nie losować go dla odrzuconych rezerwacji.
        reservation.assignReservationNumber(generateUniqueNumber());
        return reservationRepository.save(reservation);
    }

    /**
     * Anuluje rezerwację. Rezerwacja nie jest usuwana, tylko przenoszona do archiwum,
     * żeby historia rezerwacji pozostała do odczytu.
     *
     * @param id identyfikator rezerwacji
     * @throws ReservationNotFoundException gdy rezerwacja nie istnieje
     */
    @Transactional
    public void cancel(Long id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new ReservationNotFoundException(id));
        archivedReservationService.archive(reservation);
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
