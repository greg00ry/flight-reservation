package pl.trzaskoma.flight_reservation.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.trzaskoma.flight_reservation.exception.ArchivedReservationNotFoundException;
import pl.trzaskoma.flight_reservation.model.ArchivedReservation;
import pl.trzaskoma.flight_reservation.model.Reservation;
import pl.trzaskoma.flight_reservation.repository.ArchivedReservationRepository;

import java.util.List;

/**
 * Zapis i odczyt archiwum rezerwacji.
 * Zarządza tylko tabelą archiwum - usuwaniem aktywnych rezerwacji zajmuje się {@link ReservationService}.
 */
@Service
@RequiredArgsConstructor
public class ArchivedReservationService {

    private final ArchivedReservationRepository archivedReservationRepository;

    /**
     * Zapisuje w archiwum kopię rezerwacji. Samej rezerwacji nie usuwa.
     *
     * @param reservation rezerwacja do zarchiwizowania
     * @return wpis w archiwum
     */
    @Transactional
    public ArchivedReservation archive(Reservation reservation) {
        return archivedReservationRepository.save(new ArchivedReservation(reservation));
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
