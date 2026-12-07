package pl.trzaskoma.flight_reservation.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.security.SecureRandom;
import java.time.LocalDateTime;

/**
 * Rezerwacja miejsca w locie przez pasażera.
 * Decyzje projektowe opisane w README.md, sekcja "Rezerwacja".
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "reservations",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_reservation_flight_seat",
                columnNames = {"flight_id", "seat_number"}))
public class Reservation {

    private static final String NUMBER_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"; // bez 0/O i 1/I
    private static final int NUMBER_LENGTH = 6;
    private static final SecureRandom RANDOM = new SecureRandom();

    /** ID - używany tylko w bazie danych. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Numer widoczny dla klienta (mail, API), np. K7XQ2M. Nadawany automatycznie przy zapisie. */
    @Setter(AccessLevel.NONE)
    @Column(nullable = false, unique = true, updatable = false, length = NUMBER_LENGTH)
    private String reservationNumber;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "flight_id", nullable = false)
    private Flight flight;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "passenger_id", nullable = false)
    private Passenger passenger;

    @Positive
    @Column(name = "seat_number", nullable = false)
    private int seatNumber;

    /** Czy wylot już się odbył - wyliczane z daty wylotu, nie przechowywane w bazie. */
    public boolean isFlightDeparted() {
        return flight.getDepartureTime().isBefore(LocalDateTime.now());
    }

    @PrePersist
    void assignReservationNumber() {
        if (reservationNumber == null) {
            reservationNumber = generateReservationNumber();
        }
    }

    static String generateReservationNumber() {
        StringBuilder sb = new StringBuilder(NUMBER_LENGTH);
        for (int i = 0; i < NUMBER_LENGTH; i++) {
            sb.append(NUMBER_ALPHABET.charAt(RANDOM.nextInt(NUMBER_ALPHABET.length())));
        }
        return sb.toString();
    }
}
