package pl.trzaskoma.flight_reservation.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.trzaskoma.flight_reservation.exception.PassengerNotFoundException;
import pl.trzaskoma.flight_reservation.model.Passenger;
import pl.trzaskoma.flight_reservation.repository.PassengerRepository;

import java.util.List;

/**
 * Operacje CRUD na pasażerach.
 */
@Service
@RequiredArgsConstructor
public class PassengerService {

    private final PassengerRepository passengerRepository;
    private final ArchivedReservationService archivedReservationService;

    /**
     * Zapisuje nowego pasażera.
     *
     * @param passenger dane nowego pasażera
     * @return zapisany pasażer z nadanym id
     */
    @Transactional
    public Passenger create(Passenger passenger) {
        return passengerRepository.save(passenger);
    }

    /**
     * Zwraca pasażera o podanym id.
     *
     * @param id identyfikator pasażera
     * @return znaleziony pasażer
     * @throws PassengerNotFoundException gdy pasażer nie istnieje
     */
    @Transactional(readOnly = true)
    public Passenger getById(Long id) {
        return passengerRepository.findById(id)
                .orElseThrow(() -> new PassengerNotFoundException(id));
    }

    /**
     * Zwraca wszystkich pasażerów.
     *
     * @return lista pasażerów (pusta, gdy nie ma żadnego)
     */
    @Transactional(readOnly = true)
    public List<Passenger> getAll() {
        return passengerRepository.findAll();
    }

    /**
     * Aktualizuje dane istniejącego pasażera.
     *
     * @param id      identyfikator pasażera do zmiany
     * @param updated nowe dane pasażera
     * @return pasażer po zmianie
     * @throws PassengerNotFoundException gdy pasażer nie istnieje
     */
    @Transactional
    public Passenger update(Long id, Passenger updated) {
        Passenger passenger = getById(id);
        passenger.setFirstName(updated.getFirstName());
        passenger.setLastName(updated.getLastName());
        passenger.setEmail(updated.getEmail());
        passenger.setPhoneNumber(updated.getPhoneNumber());
        // Bez save(): encja pobrana w tej transakcji jest śledzona przez Hibernate,
        // więc zmiany zapisują się automatycznie przy zatwierdzeniu transakcji.
        return passenger;
    }

    /**
     * Usuwa pasażera. Jego rezerwacje są wcześniej przenoszone do archiwum.
     *
     * @param id identyfikator pasażera do usunięcia
     * @throws PassengerNotFoundException gdy pasażer nie istnieje
     */
    @Transactional
    public void delete(Long id) {
        if (!passengerRepository.existsById(id)) {
            throw new PassengerNotFoundException(id);
        }
        // Najpierw archiwum: baza nie pozwoli usunąć pasażera, na którego wskazują rezerwacje.
        archivedReservationService.archiveByPassenger(id);
        passengerRepository.deleteById(id);
    }
}
