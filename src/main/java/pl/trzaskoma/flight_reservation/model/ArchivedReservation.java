package pl.trzaskoma.flight_reservation.model;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Zarchiwizowana rezerwacja - kopia rezerwacji, której lot lub pasażer został usunięty.
 * <p>
 * Przechowuje dane lotu i pasażera jako zwykłe kolumny (kopię z chwili archiwizacji),
 * a nie relacje, bo lot i pasażer mogą już nie istnieć. Dzięki temu historia rezerwacji
 * pozostaje do odczytu po ich usunięciu.
 * <p>
 * Nie ma setterów: archiwum się nie zmienia, wpis powstaje tylko przez konstruktor.
 */
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "archived_reservations")
public class ArchivedReservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String reservationNumber;

    @Column(nullable = false)
    private int seatNumber;

    // Kopia danych lotu

    @Column(nullable = false, length = 8)
    private String flightNumber;

    @Column(nullable = false, length = 100)
    private String departure;

    @Column(nullable = false, length = 100)
    private String arrival;

    @Column(nullable = false)
    private LocalDateTime departureTime;

    // Kopia danych pasażera

    @Column(nullable = false, length = 50)
    private String passengerFirstName;

    @Column(nullable = false, length = 50)
    private String passengerLastName;

    @Column(nullable = false)
    private String passengerEmail;

    @Column(nullable = false, length = 16)
    private String passengerPhoneNumber;

    /** Kiedy rezerwacja trafiła do archiwum. */
    @Column(nullable = false)
    private LocalDateTime archivedAt;

    /**
     * Tworzy wpis archiwum, kopiując dane rezerwacji, jej lotu i pasażera.
     *
     * @param reservation rezerwacja do zarchiwizowania
     */
    public ArchivedReservation(Reservation reservation) {
        Flight flight = reservation.getFlight();
        Passenger passenger = reservation.getPassenger();

        this.reservationNumber = reservation.getReservationNumber();
        this.seatNumber = reservation.getSeatNumber();

        this.flightNumber = flight.getFlightNumber();
        this.departure = flight.getDeparture();
        this.arrival = flight.getArrival();
        this.departureTime = flight.getDepartureTime();

        this.passengerFirstName = passenger.getFirstName();
        this.passengerLastName = passenger.getLastName();
        this.passengerEmail = passenger.getEmail();
        this.passengerPhoneNumber = passenger.getPhoneNumber();

        this.archivedAt = LocalDateTime.now();
    }
}
