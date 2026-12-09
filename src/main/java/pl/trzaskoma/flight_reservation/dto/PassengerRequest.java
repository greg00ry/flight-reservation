package pl.trzaskoma.flight_reservation.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import pl.trzaskoma.flight_reservation.model.Passenger;

/**
 * Dane pasażera przesyłane przez klienta API przy tworzeniu i zmianie pasażera.
 */
public record PassengerRequest(
        @NotBlank @Size(max = 50) @Pattern(regexp = Passenger.NAME_PATTERN) String firstName,
        @NotBlank @Size(max = 50) @Pattern(regexp = Passenger.NAME_PATTERN) String lastName,
        @NotBlank @Email String email,
        @NotBlank @Pattern(regexp = "^\\+?\\d{9,15}$") String phoneNumber) {

    public Passenger toEntity() {
        Passenger passenger = new Passenger();
        passenger.setFirstName(firstName);
        passenger.setLastName(lastName);
        passenger.setEmail(email);
        passenger.setPhoneNumber(phoneNumber);
        return passenger;
    }
}
