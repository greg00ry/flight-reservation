package pl.trzaskoma.flight_reservation.dto;

import pl.trzaskoma.flight_reservation.model.Flight;
import pl.trzaskoma.flight_reservation.model.Passenger;
import pl.trzaskoma.flight_reservation.model.Reservation;

import java.time.LocalDateTime;

/**
 * Rezerwacja zwracana przez API. Zawiera dane wymagane w zadaniu: numer rezerwacji, numer lotu,
 * wybrane miejsce, dane pasażera i informację, czy wylot już się odbył.
 */
public record ReservationResponse(
        Long id,
        String reservationNumber,
        Long flightId,
        String flightNumber,
        LocalDateTime departureTime,
        int seatNumber,
        Long passengerId,
        String passengerFirstName,
        String passengerLastName,
        String passengerEmail,
        String passengerPhoneNumber,
        boolean flightDeparted) {

    public static ReservationResponse from(Reservation reservation) {
        Flight flight = reservation.getFlight();
        Passenger passenger = reservation.getPassenger();
        return new ReservationResponse(reservation.getId(), reservation.getReservationNumber(),
                flight.getId(), flight.getFlightNumber(), flight.getDepartureTime(), reservation.getSeatNumber(),
                passenger.getId(), passenger.getFirstName(), passenger.getLastName(),
                passenger.getEmail(), passenger.getPhoneNumber(), reservation.isFlightDeparted());
    }
}
