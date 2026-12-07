package pl.trzaskoma.flight_reservation.exception;

/**
 * Rzucany, gdy wybrany numer miejsca nie istnieje w samolocie,
 * czyli jest spoza zakresu 1…liczba miejsc w locie.
 */
public class InvalidSeatNumberException extends RuntimeException {

    public InvalidSeatNumberException(String flightNumber, int seatNumber, int seatCount) {
        super("Seat " + seatNumber + " does not exist on flight " + flightNumber
                + " (available seats: 1-" + seatCount + ")");
    }
}
