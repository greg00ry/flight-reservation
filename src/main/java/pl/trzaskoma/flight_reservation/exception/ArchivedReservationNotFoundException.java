package pl.trzaskoma.flight_reservation.exception;

/**
 * Rzucany, gdy zarchiwizowana rezerwacja o podanym id nie istnieje.
 */
public class ArchivedReservationNotFoundException extends RuntimeException {

    public ArchivedReservationNotFoundException(Long id) {
        super("Archived reservation with id " + id + " not found");
    }
}
