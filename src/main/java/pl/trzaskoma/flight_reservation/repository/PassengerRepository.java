package pl.trzaskoma.flight_reservation.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.trzaskoma.flight_reservation.model.Passenger;

/**
 * Dostęp do pasażerów w bazie danych.
 * Podstawowe operacje CRUD (save, findById, findAll, deleteById) dziedziczy z {@link JpaRepository}.
 * Implementację tworzy Spring Data.
 */
public interface PassengerRepository extends JpaRepository<Passenger, Long> {
}
