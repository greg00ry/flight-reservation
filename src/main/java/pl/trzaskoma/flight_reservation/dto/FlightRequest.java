package pl.trzaskoma.flight_reservation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import pl.trzaskoma.flight_reservation.model.Flight;
import pl.trzaskoma.flight_reservation.model.TripType;

import java.time.LocalDateTime;

/**
 * Dane lotu przesyłane przez klienta API przy tworzeniu i zmianie lotu.
 */
public record FlightRequest(
        @NotBlank @Pattern(regexp = "^[A-Z0-9]{2}\\d{1,4}[A-Z]?$") String flightNumber,
        @NotBlank @Size(max = 100) @Pattern(regexp = Flight.PLACE_PATTERN) String departure,
        @NotBlank @Size(max = 100) @Pattern(regexp = Flight.PLACE_PATTERN) String arrival,
        @NotNull LocalDateTime departureTime,
        @Positive int durationMinutes,
        @NotNull TripType tripType,
        @Positive int seatCount) {

    public Flight toEntity() {
        Flight flight = new Flight();
        flight.setFlightNumber(flightNumber);
        flight.setDeparture(departure);
        flight.setArrival(arrival);
        flight.setDepartureTime(departureTime);
        flight.setDurationMinutes(durationMinutes);
        flight.setTripType(tripType);
        flight.setSeatCount(seatCount);
        return flight;
    }
}
