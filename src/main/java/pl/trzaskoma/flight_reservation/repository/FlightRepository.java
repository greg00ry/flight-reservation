package pl.trzaskoma.flight_reservation.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.trzaskoma.flight_reservation.model.Flight;

import java.util.Optional;

/**
 * Dostęp do lotów w bazie danych.
 * Podstawowe operacje CRUD (save, findById, findAll, deleteById) dziedziczy z {@link JpaRepository}.
 * Implementację tworzy Spring Data, a zapytania generuje na podstawie nazw metod.
 */
public interface FlightRepository extends JpaRepository<Flight, Long> {

    /**
     * Wyszukuje lot po numerze lotu, np. LO123.
     *
     * @param flightNumber numer lotu
     * @return znaleziony lot lub pusty {@link Optional}, gdy lot o takim numerze nie istnieje
     */
    Optional<Flight> findByFlightNumber(String flightNumber);
}
