package pl.trzaskoma.flight_reservation.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.trzaskoma.flight_reservation.model.Reservation;

import java.util.List;
import java.util.Optional;

/**
 * Dostęp do rezerwacji w bazie danych.
 * Podstawowe operacje CRUD (save, findById, findAll, deleteById) dziedziczy z {@link JpaRepository}.
 * Implementację tworzy Spring Data, a zapytania generuje na podstawie nazw metod.
 */
public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    /**
     * Wyszukuje rezerwację po numerze widocznym dla klienta, np. K7XQ2M.
     *
     * @param reservationNumber numer rezerwacji
     * @return znaleziona rezerwacja lub pusty {@link Optional}, gdy rezerwacja o takim numerze nie istnieje
     */
    Optional<Reservation> findByReservationNumber(String reservationNumber);

    /**
     * Sprawdza, czy numer rezerwacji jest już zajęty.
     * Używane przy generowaniu numeru, żeby nie nadać dwóm rezerwacjom tego samego.
     *
     * @param reservationNumber numer rezerwacji
     * @return {@code true}, jeśli istnieje rezerwacja o takim numerze
     */
    boolean existsByReservationNumber(String reservationNumber);

    /**
     * Sprawdza, czy miejsce w danym locie jest już zarezerwowane.
     *
     * @param flightId   identyfikator lotu (id z bazy, nie numer lotu)
     * @param seatNumber numer miejsca
     * @return {@code true}, jeśli miejsce jest zajęte
     */
    boolean existsByFlightIdAndSeatNumber(Long flightId, int seatNumber);

    /**
     * Zwraca wszystkie rezerwacje w danym locie.
     *
     * @param flightId identyfikator lotu (id z bazy, nie numer lotu)
     * @return lista rezerwacji (pusta, gdy lot nie ma rezerwacji)
     */
    List<Reservation> findByFlightId(Long flightId);

    /**
     * Zwraca wszystkie rezerwacje pasażera.
     *
     * @param passengerId identyfikator pasażera
     * @return lista rezerwacji (pusta, gdy pasażer nie ma rezerwacji)
     */
    List<Reservation> findByPassengerId(Long passengerId);

    /**
     * Zwraca rezerwacje w danym locie z numerem miejsca większym niż podany,
     * czyli miejscami, które nie istnieją po zmniejszeniu liczby miejsc w samolocie.
     *
     * @param flightId   identyfikator lotu
     * @param seatNumber największy istniejący numer miejsca
     * @return lista rezerwacji (pusta, gdy wszystkie miejsca mieszczą się w zakresie)
     */
    List<Reservation> findByFlightIdAndSeatNumberGreaterThan(Long flightId, int seatNumber);
}
