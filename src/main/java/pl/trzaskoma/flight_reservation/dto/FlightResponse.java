package pl.trzaskoma.flight_reservation.dto;

import pl.trzaskoma.flight_reservation.model.Flight;
import pl.trzaskoma.flight_reservation.model.TripType;

import java.time.LocalDateTime;

/**
 * Lot zwracany przez API.
 */
public record FlightResponse(
        Long id,
        String flightNumber,
        String departure,
        String arrival,
        LocalDateTime departureTime,
        int durationMinutes,
        TripType tripType,
        int seatCount) {

    public static FlightResponse from(Flight flight) {
        return new FlightResponse(flight.getId(), flight.getFlightNumber(), flight.getDeparture(),
                flight.getArrival(), flight.getDepartureTime(), flight.getDurationMinutes(),
                flight.getTripType(), flight.getSeatCount());
    }
}
