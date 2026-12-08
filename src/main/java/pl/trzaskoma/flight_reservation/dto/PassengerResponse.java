package pl.trzaskoma.flight_reservation.dto;

import pl.trzaskoma.flight_reservation.model.Passenger;

/**
 * Pasażer zwracany przez API.
 */
public record PassengerResponse(Long id, String firstName, String lastName, String email, String phoneNumber) {

    public static PassengerResponse from(Passenger passenger) {
        return new PassengerResponse(passenger.getId(), passenger.getFirstName(), passenger.getLastName(),
                passenger.getEmail(), passenger.getPhoneNumber());
    }
}
