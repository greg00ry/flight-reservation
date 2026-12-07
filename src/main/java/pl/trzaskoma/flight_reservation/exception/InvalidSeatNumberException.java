package pl.trzaskoma.flight_reservation.exception;

public class InvalidSeatNumberException extends RuntimeException {

    public InvalidSeatNumberException(String flightNumber, int seatNumber, int seatCount) {
        super("Seat " + seatNumber + " does not exist on flight " + flightNumber
                + " (available seats: 1-" + seatCount + ")");
    }
}
