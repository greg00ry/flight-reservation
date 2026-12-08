package pl.trzaskoma.flight_reservation.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import pl.trzaskoma.flight_reservation.dto.FlightRequest;
import pl.trzaskoma.flight_reservation.dto.FlightResponse;
import pl.trzaskoma.flight_reservation.service.FlightService;

import java.util.List;

/**
 * API lotów: /api/flights.
 */
@RestController
@RequestMapping("/api/flights")
@RequiredArgsConstructor
public class FlightController {

    private final FlightService flightService;

    @GetMapping
    public List<FlightResponse> getAll() {
        return flightService.getAll().stream().map(FlightResponse::from).toList();
    }

    @GetMapping("/{id}")
    public FlightResponse getById(@PathVariable Long id) {
        return FlightResponse.from(flightService.getById(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FlightResponse create(@Valid @RequestBody FlightRequest request) {
        return FlightResponse.from(flightService.create(request.toEntity()));
    }

    @PutMapping("/{id}")
    public FlightResponse update(@PathVariable Long id, @Valid @RequestBody FlightRequest request) {
        return FlightResponse.from(flightService.update(id, request.toEntity()));
    }

    /** Usuwa lot; jego rezerwacje trafiają do archiwum. */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        flightService.delete(id);
    }
}
