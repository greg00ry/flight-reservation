package pl.trzaskoma.flight_reservation.exception;

public class FlightAlreadyDepartedException extends RuntimeException {

    public FlightAlreadyDepartedException(String flightNumber) {
        super("Flight " + flightNumber + " has already departed");
    }
}
