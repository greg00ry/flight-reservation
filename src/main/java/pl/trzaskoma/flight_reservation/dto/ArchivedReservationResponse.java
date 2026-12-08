package pl.trzaskoma.flight_reservation.dto;

import pl.trzaskoma.flight_reservation.model.ArchivedReservation;

import java.time.LocalDateTime;

/**
 * Zarchiwizowana rezerwacja zwracana przez API.
 */
public record ArchivedReservationResponse(
        Long id,
        String reservationNumber,
        String flightNumber,
        String departure,
        String arrival,
        LocalDateTime departureTime,
        int seatNumber,
        String passengerFirstName,
        String passengerLastName,
        String passengerEmail,
        String passengerPhoneNumber,
        LocalDateTime archivedAt) {

    public static ArchivedReservationResponse from(ArchivedReservation archived) {
        return new ArchivedReservationResponse(archived.getId(), archived.getReservationNumber(),
                archived.getFlightNumber(), archived.getDeparture(), archived.getArrival(),
                archived.getDepartureTime(), archived.getSeatNumber(), archived.getPassengerFirstName(),
                archived.getPassengerLastName(), archived.getPassengerEmail(),
                archived.getPassengerPhoneNumber(), archived.getArchivedAt());
    }
}
