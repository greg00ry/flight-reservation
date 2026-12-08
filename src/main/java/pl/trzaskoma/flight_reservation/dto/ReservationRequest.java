package pl.trzaskoma.flight_reservation.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * Dane rezerwacji przesyłane przez klienta API: który lot, który pasażer i które miejsce.
 */
public record ReservationRequest(
        @NotNull Long flightId,
        @NotNull Long passengerId,
        @Positive int seatNumber) {
}
