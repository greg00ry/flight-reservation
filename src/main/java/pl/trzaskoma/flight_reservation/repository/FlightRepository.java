package pl.trzaskoma.flight_reservation.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.trzaskoma.flight_reservation.model.Flight;

import java.util.Optional;

public interface FlightRepository extends JpaRepository<Flight, Long> {

    Optional<Flight> findByFlightNumber(String flightNumber);
}
