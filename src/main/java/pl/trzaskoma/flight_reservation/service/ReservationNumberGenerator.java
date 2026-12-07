package pl.trzaskoma.flight_reservation.service;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;

/**
 * Generuje numery rezerwacji widoczne dla klienta: 6 losowych znaków, np. K7XQ2M.
 * Alfabet bez znaków łatwych do pomylenia (0/O, 1/I).
 */
@Component
public class ReservationNumberGenerator {

    static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    static final int LENGTH = 6;

    private final SecureRandom random = new SecureRandom();

    public String generate() {
        StringBuilder sb = new StringBuilder(LENGTH);
        for (int i = 0; i < LENGTH; i++) {
            sb.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return sb.toString();
    }
}
