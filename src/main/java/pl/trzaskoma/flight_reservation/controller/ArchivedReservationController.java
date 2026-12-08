package pl.trzaskoma.flight_reservation.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pl.trzaskoma.flight_reservation.dto.ArchivedReservationResponse;
import pl.trzaskoma.flight_reservation.service.ArchivedReservationService;

import java.util.List;

/**
 * API archiwum rezerwacji (tylko odczyt): /api/archived-reservations.
 */
@RestController
@RequestMapping("/api/archived-reservations")
@RequiredArgsConstructor
public class ArchivedReservationController {

    private final ArchivedReservationService archivedReservationService;

    @GetMapping
    public List<ArchivedReservationResponse> getAll() {
        return archivedReservationService.getAll().stream().map(ArchivedReservationResponse::from).toList();
    }

    @GetMapping("/{id}")
    public ArchivedReservationResponse getById(@PathVariable Long id) {
        return ArchivedReservationResponse.from(archivedReservationService.getById(id));
    }
}
