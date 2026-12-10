package pl.trzaskoma.flight_reservation.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import pl.trzaskoma.flight_reservation.model.ArchivedReservation;
import pl.trzaskoma.flight_reservation.model.Flight;
import pl.trzaskoma.flight_reservation.model.Reservation;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Wysyłanie maili do pasażerów.
 * <p>
 * Błąd wysyłki jest logowany, ale nie przerywa operacji, która maila wywołała:
 * rezerwacja ma się udać nawet wtedy, gdy serwer pocztowy chwilowo nie działa.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MailService {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    private final JavaMailSender mailSender;

    @Value("${app.mail.from}")
    private String from;

    /**
     * Informuje pasażera, że jego miejsce nie istnieje w samolocie po zmianie liczby miejsc
     * i że musi wybrać inne miejsce.
     *
     * @param reservation  rezerwacja z miejscem spoza nowego zakresu
     * @param newSeatCount nowa liczba miejsc w samolocie
     */
    public void sendSeatChangeRequired(Reservation reservation, int newSeatCount) {
        send(reservation.getPassenger().getEmail(),
                "Wymagana zmiana miejsca - rezerwacja " + reservation.getReservationNumber(),
                """
                Dzień dobry %s,

                w locie %s zmieniła się liczba miejsc. Zarezerwowane przez Panią/Pana miejsce %d
                nie jest już dostępne.

                Prosimy o wybranie nowego miejsca z zakresu 1-%d.

                Numer rezerwacji: %s
                """.formatted(reservation.getPassenger().getFirstName(), reservation.getFlight().getFlightNumber(),
                        reservation.getSeatNumber(), newSeatCount, reservation.getReservationNumber()));
    }

    /**
     * Informuje pasażera, że jego lot został usunięty, a rezerwacja przeniesiona do archiwum.
     * Przyjmuje wpis z archiwum, bo po usunięciu lotu rezerwacja i lot już nie istnieją,
     * a archiwum ma kopię wszystkich potrzebnych danych (numer rezerwacji, lot, email pasażera).
     *
     * @param archivedReservation zarchiwizowana rezerwacja usuniętego lotu
     */
    public void sendFlightCancelled(ArchivedReservation archivedReservation) {
        send(archivedReservation.getPassengerEmail(),
                "Lot " + archivedReservation.getFlightNumber() + " został odwołany",
                """
                Dzień dobry %s,

                z przykrością informujemy, że lot %s (%s - %s) zaplanowany na %s został odwołany.
                Rezerwacja %s została anulowana.
                """.formatted(archivedReservation.getPassengerFirstName(), archivedReservation.getFlightNumber(),
                        archivedReservation.getDeparture(), archivedReservation.getArrival(),
                        format(archivedReservation.getDepartureTime()), archivedReservation.getReservationNumber()));
    }

    /**
     * Potwierdza pasażerowi anulowanie rezerwacji.
     * Przyjmuje wpis z archiwum z tego samego powodu co {@link #sendFlightCancelled(ArchivedReservation)}:
     * w chwili wysyłki rezerwacja jest już usunięta z aktywnych.
     *
     * @param archivedReservation zarchiwizowana, anulowana rezerwacja
     */
    public void sendReservationCancelled(ArchivedReservation archivedReservation) {
        send(archivedReservation.getPassengerEmail(),
                "Anulowanie rezerwacji " + archivedReservation.getReservationNumber(),
                """
                Dzień dobry %s,

                potwierdzamy anulowanie rezerwacji.

                Numer rezerwacji: %s
                Numer lotu: %s
                Trasa: %s - %s
                Data wylotu: %s
                Miejsce: %d
                """.formatted(archivedReservation.getPassengerFirstName(), archivedReservation.getReservationNumber(),
                        archivedReservation.getFlightNumber(), archivedReservation.getDeparture(),
                        archivedReservation.getArrival(), format(archivedReservation.getDepartureTime()),
                        archivedReservation.getSeatNumber()));
    }

    /**
     * Informuje pasażera, że dane jego lotu zostały zmienione (np. data wylotu, miejsce wylotu lub przylotu).
     *
     * @param reservation rezerwacja w zmienionym locie
     */
    public void sendFlightChanged(Reservation reservation) {
        Flight flight = reservation.getFlight();
        send(reservation.getPassenger().getEmail(),
                "Zmiana w locie " + flight.getFlightNumber(),
                """
                Dzień dobry %s,

                dane lotu z Pani/Pana rezerwacji %s zostały zmienione. Aktualne dane:

                Numer lotu: %s
                Trasa: %s - %s
                Data wylotu: %s
                Miejsce: %d
                """.formatted(reservation.getPassenger().getFirstName(), reservation.getReservationNumber(),
                        flight.getFlightNumber(), flight.getDeparture(), flight.getArrival(),
                        format(flight.getDepartureTime()), reservation.getSeatNumber()));
    }

    /**
     * Wysyła pasażerowi potwierdzenie utworzenia rezerwacji z numerem rezerwacji, numerem lotu i datą wylotu.
     *
     * @param reservation nowo utworzona rezerwacja
     */
    public void sendReservationConfirmation(Reservation reservation) {
        Flight flight = reservation.getFlight();
        send(reservation.getPassenger().getEmail(),
                "Potwierdzenie rezerwacji " + reservation.getReservationNumber(),
                """
                Dzień dobry %s,

                potwierdzamy rezerwację.

                Numer rezerwacji: %s
                Numer lotu: %s
                Trasa: %s - %s
                Data wylotu: %s
                Miejsce: %d
                """.formatted(reservation.getPassenger().getFirstName(), reservation.getReservationNumber(),
                        flight.getFlightNumber(), flight.getDeparture(), flight.getArrival(),
                        format(flight.getDepartureTime()), reservation.getSeatNumber()));
    }

    private void send(String to, String subject, String text) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(to);
        message.setSubject(subject);
        message.setText(text);
        try {
            mailSender.send(message);
        } catch (MailException ex) {
            log.error("Could not send mail '{}' to {}", subject, to, ex);
        }
    }

    private static String format(LocalDateTime dateTime) {
        return dateTime.format(DATE_FORMAT);
    }
}
