package pl.trzaskoma.flight_reservation.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "passengers")
public class Passenger {

    /**
     * Imię lub nazwisko: zaczyna się od litery, dalej litery (także polskie), spacje, myślniki
     * i apostrofy, np. "Anna Maria", "Kowalska-Nowak", "O'Brien". Odrzuca m.in. cyfry.
     */
    public static final String NAME_PATTERN = "^\\p{L}[\\p{L} '-]*$";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Size(max = 50)
    @Pattern(regexp = NAME_PATTERN)
    @Column(nullable = false, length = 50)
    private String firstName;

    @NotBlank
    @Size(max = 50)
    @Pattern(regexp = NAME_PATTERN)
    @Column(nullable = false, length = 50)
    private String lastName;

    @NotBlank
    @Email
    @Column(nullable = false)
    private String email;

    /** Opcjonalny "+" i 9-15 cyfr, np. +48123456789. */
    @NotBlank
    @Pattern(regexp = "^\\+?\\d{9,15}$")
    @Column(nullable = false, length = 16)
    private String phoneNumber;
}
