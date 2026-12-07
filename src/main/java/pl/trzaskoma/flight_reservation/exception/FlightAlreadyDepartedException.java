package pl.trzaskoma.flight_reservation.exception;

/**
 * Rzucany przy próbie rezerwacji miejsca na lot, którego data wylotu już minęła.
 */
public class FlightAlreadyDepartedException extends RuntimeException {

    public FlightAlreadyDepartedException(String flightNumber) {
        super("Flight " + flightNumber + " has already departed");
    }
}
