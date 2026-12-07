package pl.trzaskoma.flight_reservation.exception;

public class SeatAlreadyTakenException extends RuntimeException {

    public SeatAlreadyTakenException(String flightNumber, int seatNumber) {
        super("Seat " + seatNumber + " on flight " + flightNumber + " is already taken");
    }
}
