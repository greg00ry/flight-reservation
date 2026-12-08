package pl.trzaskoma.flight_reservation.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.trzaskoma.flight_reservation.exception.FlightNotFoundException;
import pl.trzaskoma.flight_reservation.model.ArchivedReservation;
import pl.trzaskoma.flight_reservation.model.Flight;
import pl.trzaskoma.flight_reservation.repository.FlightRepository;

import java.util.List;

/**
 * Operacje CRUD na lotach.
 */
@Service
@RequiredArgsConstructor
public class FlightService {

    private final FlightRepository flightRepository;
    private final ReservationService reservationService;
    private final MailService mailService;

    /**
     * Zapisuje nowy lot.
     *
     * @param flight dane nowego lotu
     * @return zapisany lot z nadanym id
     */
    @Transactional
    public Flight create(Flight flight) {
        return flightRepository.save(flight);
    }

    /**
     * Zwraca lot o podanym id.
     *
     * @param id identyfikator lotu
     * @return znaleziony lot
     * @throws FlightNotFoundException gdy lot nie istnieje
     */
    @Transactional(readOnly = true)
    public Flight getById(Long id) {
        return flightRepository.findById(id)
                .orElseThrow(() -> new FlightNotFoundException(id));
    }

    /**
     * Zwraca wszystkie loty.
     *
     * @return lista lotów (pusta, gdy nie ma żadnego)
     */
    @Transactional(readOnly = true)
    public List<Flight> getAll() {
        return flightRepository.findAll();
    }

    /**
     * Aktualizuje dane istniejącego lotu.
     * <p>
     * Wszyscy pasażerowie lotu dostają maila o zmianie.
     * Po zmniejszeniu liczby miejsc pasażerowie, których miejsce przestało istnieć, dostają maila
     * z prośbą o wybranie nowego miejsca. Nowe miejsce musi mieścić się w nowej liczbie miejsc,
     * co sprawdza walidacja w {@link ReservationService}.
     *
     * @param id      identyfikator lotu do zmiany
     * @param updated nowe dane lotu
     * @return lot po zmianie
     * @throws FlightNotFoundException gdy lot nie istnieje
     */
    @Transactional
    public Flight update(Long id, Flight updated) {
        Flight flight = getById(id);
        flight.setFlightNumber(updated.getFlightNumber());
        flight.setDeparture(updated.getDeparture());
        flight.setArrival(updated.getArrival());
        flight.setDepartureTime(updated.getDepartureTime());
        flight.setDurationMinutes(updated.getDurationMinutes());
        flight.setTripType(updated.getTripType());
        flight.setSeatCount(updated.getSeatCount());

        reservationService.getAllByFlight(id).forEach(mailService::sendFlightChanged);
        reservationService.getAllWithSeatOutsideRange(id, flight.getSeatCount())
                .forEach(reservation -> mailService.sendSeatChangeRequired(reservation, flight.getSeatCount()));

        // Bez save(): encja pobrana w tej transakcji jest śledzona przez Hibernate,
        // więc zmiany zapisują się automatycznie przy zatwierdzeniu transakcji.
        return flight;
    }

    /**
     * Usuwa lot. Jego rezerwacje są wcześniej przenoszone do archiwum, a pasażerowie dostają maila o odwołaniu lotu.
     *
     * @param id identyfikator lotu do usunięcia
     * @throws FlightNotFoundException gdy lot nie istnieje
     */
    @Transactional
    public void delete(Long id) {
        if (!flightRepository.existsById(id)) {
            throw new FlightNotFoundException(id);
        }
        // Najpierw archiwum: baza nie pozwoli usunąć lotu, na który wskazują rezerwacje.
        List<ArchivedReservation> archived = reservationService.archiveAllByFlight(id);
        flightRepository.deleteById(id);
        archived.forEach(mailService::sendFlightCancelled);
    }
}
