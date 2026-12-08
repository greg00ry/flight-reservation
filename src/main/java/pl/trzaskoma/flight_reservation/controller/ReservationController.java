package pl.trzaskoma.flight_reservation.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import pl.trzaskoma.flight_reservation.dto.ReservationRequest;
import pl.trzaskoma.flight_reservation.dto.ReservationResponse;
import pl.trzaskoma.flight_reservation.model.Reservation;
import pl.trzaskoma.flight_reservation.service.FlightService;
import pl.trzaskoma.flight_reservation.service.PassengerService;
import pl.trzaskoma.flight_reservation.service.ReservationService;

import java.util.List;

/**
 * API rezerwacji: /api/reservations.
 */
@RestController
@RequestMapping("/api/reservations")
@RequiredArgsConstructor
public class ReservationController {

    private final ReservationService reservationService;
    private final FlightService flightService;
    private final PassengerService passengerService;

    @GetMapping
    public List<ReservationResponse> getAll() {
        return reservationService.getAll().stream().map(ReservationResponse::from).toList();
    }

    @GetMapping("/{id}")
    public ReservationResponse getById(@PathVariable Long id) {
        return ReservationResponse.from(reservationService.getById(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReservationResponse create(@Valid @RequestBody ReservationRequest request) {
        return ReservationResponse.from(reservationService.create(toEntity(request)));
    }

    @PutMapping("/{id}")
    public ReservationResponse update(@PathVariable Long id, @Valid @RequestBody ReservationRequest request) {
        return ReservationResponse.from(reservationService.update(id, toEntity(request)));
    }

    /** Anuluje rezerwację - rezerwacja trafia do archiwum. */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancel(@PathVariable Long id) {
        reservationService.cancel(id);
    }

    /**
     * Zamienia identyfikatory z żądania na encje. Nieistniejący lot lub pasażer
     * kończy się wyjątkiem "nie znaleziono" (404).
     */
    private Reservation toEntity(ReservationRequest request) {
        Reservation reservation = new Reservation();
        reservation.setFlight(flightService.getById(request.flightId()));
        reservation.setPassenger(passengerService.getById(request.passengerId()));
        reservation.setSeatNumber(request.seatNumber());
        return reservation;
    }
}
