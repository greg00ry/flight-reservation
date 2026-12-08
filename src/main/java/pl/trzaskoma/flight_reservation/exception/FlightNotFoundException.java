package pl.trzaskoma.flight_reservation.exception;

/**
 * Rzucany, gdy lot o podanym id nie istnieje.
 */
public class FlightNotFoundException extends RuntimeException {

    public FlightNotFoundException(Long id) {
        super("Flight with id " + id + " not found");
    }
}
