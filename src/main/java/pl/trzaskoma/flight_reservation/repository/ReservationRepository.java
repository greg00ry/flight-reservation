package pl.trzaskoma.flight_reservation.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.trzaskoma.flight_reservation.model.Reservation;

import java.util.Optional;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    Optional<Reservation> findByReservationNumber(String reservationNumber);

    boolean existsByReservationNumber(String reservationNumber);

    boolean existsByFlightIdAndSeatNumber(Long flightId, int seatNumber);
}
