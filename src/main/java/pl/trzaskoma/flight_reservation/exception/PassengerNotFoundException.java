package pl.trzaskoma.flight_reservation.exception;

/**
 * Rzucany, gdy pasażer o podanym id nie istnieje.
 */
public class PassengerNotFoundException extends RuntimeException {

    public PassengerNotFoundException(Long id) {
        super("Passenger with id " + id + " not found");
    }
}
