package pl.trzaskoma.flight_reservation.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.trzaskoma.flight_reservation.model.Passenger;

public interface PassengerRepository extends JpaRepository<Passenger, Long> {
}
