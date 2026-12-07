package pl.trzaskoma.flight_reservation.exception;

/**
 * Rzucany, gdy wybrane miejsce w danym locie ma już rezerwację.
 */
public class SeatAlreadyTakenException extends RuntimeException {

    public SeatAlreadyTakenException(String flightNumber, int seatNumber) {
        super("Seat " + seatNumber + " on flight " + flightNumber + " is already taken");
    }
}
