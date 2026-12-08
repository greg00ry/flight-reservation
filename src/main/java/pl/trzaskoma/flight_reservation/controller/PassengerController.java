package pl.trzaskoma.flight_reservation.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import pl.trzaskoma.flight_reservation.dto.PassengerRequest;
import pl.trzaskoma.flight_reservation.dto.PassengerResponse;
import pl.trzaskoma.flight_reservation.service.PassengerService;

import java.util.List;

/**
 * API pasażerów: /api/passengers.
 */
@RestController
@RequestMapping("/api/passengers")
@RequiredArgsConstructor
public class PassengerController {

    private final PassengerService passengerService;

    @GetMapping
    public List<PassengerResponse> getAll() {
        return passengerService.getAll().stream().map(PassengerResponse::from).toList();
    }

    @GetMapping("/{id}")
    public PassengerResponse getById(@PathVariable Long id) {
        return PassengerResponse.from(passengerService.getById(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PassengerResponse create(@Valid @RequestBody PassengerRequest request) {
        return PassengerResponse.from(passengerService.create(request.toEntity()));
    }

    @PutMapping("/{id}")
    public PassengerResponse update(@PathVariable Long id, @Valid @RequestBody PassengerRequest request) {
        return PassengerResponse.from(passengerService.update(id, request.toEntity()));
    }

    /** Usuwa pasażera; jego rezerwacje trafiają do archiwum. */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        passengerService.delete(id);
    }
}
