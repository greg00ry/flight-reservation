package pl.trzaskoma.flight_reservation.service;

import org.springframework.stereotype.Service;
import pl.trzaskoma.flight_reservation.model.ArchivedReservation;
import pl.trzaskoma.flight_reservation.model.Reservation;

/**
 * Wysyłanie maili do pasażerów.
 */
@Service
public class MailService {

    /**
     * Informuje pasażera, że jego miejsce nie istnieje w samolocie po planowanej zmianie liczby miejsc
     * i że musi wybrać inne miejsce.
     *
     * @param reservation  rezerwacja z miejscem spoza nowego zakresu
     * @param newSeatCount planowana nowa liczba miejsc w samolocie
     */
    public void sendSeatChangeRequired(Reservation reservation, int newSeatCount) {
        // TODO: do zaimplementowania
    }

    /**
     * Informuje pasażera, że jego lot został usunięty, a rezerwacja przeniesiona do archiwum.
     * Przyjmuje wpis z archiwum, bo po usunięciu lotu rezerwacja i lot już nie istnieją,
     * a archiwum ma kopię wszystkich potrzebnych danych (numer rezerwacji, lot, email pasażera).
     *
     * @param archivedReservation zarchiwizowana rezerwacja usuniętego lotu
     */
    public void sendFlightCancelled(ArchivedReservation archivedReservation) {
        // TODO: do zaimplementowania
    }

    /**
     * Informuje pasażera, że dane jego lotu zostały zmienione (np. data wylotu, miejsce wylotu lub przylotu).
     *
     * @param reservation rezerwacja w zmienionym locie
     */
    public void sendFlightChanged(Reservation reservation) {
        // TODO: do zaimplementowania
    }

    /**
     * Wysyła pasażerowi potwierdzenie utworzenia rezerwacji z numerem rezerwacji, numerem lotu i datą wylotu.
     *
     * @param reservation nowo utworzona rezerwacja
     */
    public void sendReservationConfirmation(Reservation reservation) {
        // TODO: do zaimplementowania
    }
}
