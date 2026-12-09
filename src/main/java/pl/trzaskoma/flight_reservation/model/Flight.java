package pl.trzaskoma.flight_reservation.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "flights")
public class Flight {

    /**
     * Nazwa miejsca wylotu/przylotu: zaczyna się od litery, dalej litery (także polskie), spacje,
     * kropki, myślniki i nawiasy, np. "Warszawa (WAW)", "Bielsko-Biała". Odrzuca m.in. same cyfry.
     */
    public static final String PLACE_PATTERN = "^\\p{L}[\\p{L} .()-]*$";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Np. LO123, FR1234 - 2 znaki kodu linii + 1-4 cyfry + opcjonalna litera. */
    @NotBlank
    @Pattern(regexp = "^[A-Z0-9]{2}\\d{1,4}[A-Z]?$")
    @Column(nullable = false, unique = true, length = 8)
    private String flightNumber;

    @NotBlank
    @Size(max = 100)
    @Pattern(regexp = PLACE_PATTERN)
    @Column(nullable = false, length = 100)
    private String departure;

    @NotBlank
    @Size(max = 100)
    @Pattern(regexp = PLACE_PATTERN)
    @Column(nullable = false, length = 100)
    private String arrival;

    @NotNull
    @Column(nullable = false)
    private LocalDateTime departureTime;

    @Positive
    @Column(nullable = false)
    private int durationMinutes;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private TripType tripType;

    /** Liczba miejsc w samolocie; numer konkretnego miejsca jest w Reservation. */
    @Positive
    @Column(nullable = false)
    private int seatCount;
}
