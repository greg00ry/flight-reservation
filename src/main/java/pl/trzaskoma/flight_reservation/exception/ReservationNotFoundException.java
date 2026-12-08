package pl.trzaskoma.flight_reservation.exception;

/**
 * Rzucany, gdy rezerwacja o podanym id nie istnieje.
 */
public class ReservationNotFoundException extends RuntimeException {

    public ReservationNotFoundException(Long id) {
        super("Reservation with id " + id + " not found");
    }
}
