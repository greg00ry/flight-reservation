package pl.trzaskoma.flight_reservation.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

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

    /** ID - używany tylko w bazie danych. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Numer widoczny dla klienta (mail, API), np. K7XQ2M.
     * Nadaje go ReservationService przez assignReservationNumber() - raz, bez możliwości zmiany.
     */
    @Setter(AccessLevel.NONE)
    @Column(nullable = false, unique = true, updatable = false, length = 20)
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

    public void assignReservationNumber(String reservationNumber) {
        if (this.reservationNumber != null) {
            throw new IllegalStateException("Reservation number already assigned: " + this.reservationNumber);
        }
        this.reservationNumber = reservationNumber;
    }
}
