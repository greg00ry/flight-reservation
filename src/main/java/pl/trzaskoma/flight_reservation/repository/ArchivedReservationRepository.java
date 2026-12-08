package pl.trzaskoma.flight_reservation.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.trzaskoma.flight_reservation.model.ArchivedReservation;

/**
 * Dostęp do zarchiwizowanych rezerwacji w bazie danych.
 * Podstawowe operacje (save, findById, findAll) dziedziczy z {@link JpaRepository}.
 * Implementację tworzy Spring Data, a zapytania generuje na podstawie nazw metod.
 */
public interface ArchivedReservationRepository extends JpaRepository<ArchivedReservation, Long> {

    /**
     * Sprawdza, czy numer rezerwacji jest zajęty przez zarchiwizowaną rezerwację.
     * Używane przy generowaniu numeru, żeby nowa rezerwacja nie dostała numeru z archiwum.
     *
     * @param reservationNumber numer rezerwacji
     * @return {@code true}, jeśli w archiwum istnieje rezerwacja o takim numerze
     */
    boolean existsByReservationNumber(String reservationNumber);
}
