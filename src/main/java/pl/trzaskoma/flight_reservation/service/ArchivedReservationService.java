package pl.trzaskoma.flight_reservation.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.trzaskoma.flight_reservation.exception.ArchivedReservationNotFoundException;
import pl.trzaskoma.flight_reservation.model.ArchivedReservation;
import pl.trzaskoma.flight_reservation.model.Reservation;
import pl.trzaskoma.flight_reservation.repository.ArchivedReservationRepository;
import pl.trzaskoma.flight_reservation.repository.ReservationRepository;

import java.util.List;

/**
 * Archiwizacja rezerwacji i odczyt archiwum.
 */
@Service
@RequiredArgsConstructor
public class ArchivedReservationService {

    private final ArchivedReservationRepository archivedReservationRepository;
    private final ReservationRepository reservationRepository;

    /**
     * Przenosi rezerwację do archiwum: zapisuje jej kopię w archiwum i usuwa ją z aktywnych rezerwacji.
     *
     * @param reservation rezerwacja do zarchiwizowania
     * @return wpis w archiwum
     */
    @Transactional
    public ArchivedReservation archive(Reservation reservation) {
        // Jedna transakcja: jeśli usunięcie się nie uda, kopia w archiwum też nie zostanie zapisana,
        // więc rezerwacja nigdy nie będzie jednocześnie w obu tabelach ani w żadnej.
        ArchivedReservation archived = archivedReservationRepository.save(new ArchivedReservation(reservation));
        reservationRepository.delete(reservation);
        return archived;
    }

    /**
     * Przenosi do archiwum wszystkie rezerwacje w danym locie. Wywoływane przed usunięciem lotu.
     *
     * @param flightId identyfikator lotu
     */
    @Transactional
    public void archiveByFlight(Long flightId) {
        reservationRepository.findByFlightId(flightId).forEach(this::archive);
    }

    /**
     * Przenosi do archiwum wszystkie rezerwacje pasażera. Wywoływane przed usunięciem pasażera.
     *
     * @param passengerId identyfikator pasażera
     */
    @Transactional
    public void archiveByPassenger(Long passengerId) {
        reservationRepository.findByPassengerId(passengerId).forEach(this::archive);
    }

    /**
     * Zwraca zarchiwizowaną rezerwację o podanym id.
     *
     * @param id identyfikator wpisu w archiwum
     * @return znaleziona zarchiwizowana rezerwacja
     * @throws ArchivedReservationNotFoundException gdy wpis nie istnieje
     */
    @Transactional(readOnly = true)
    public ArchivedReservation getById(Long id) {
        return archivedReservationRepository.findById(id)
                .orElseThrow(() -> new ArchivedReservationNotFoundException(id));
    }

    /**
     * Zwraca wszystkie zarchiwizowane rezerwacje.
     *
     * @return lista zarchiwizowanych rezerwacji (pusta, gdy archiwum jest puste)
     */
    @Transactional(readOnly = true)
    public List<ArchivedReservation> getAll() {
        return archivedReservationRepository.findAll();
    }
}
