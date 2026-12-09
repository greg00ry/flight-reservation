package pl.trzaskoma.flight_reservation.controller;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import pl.trzaskoma.flight_reservation.exception.ArchivedReservationNotFoundException;
import pl.trzaskoma.flight_reservation.model.ArchivedReservation;
import pl.trzaskoma.flight_reservation.service.ArchivedReservationService;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testy warstwy webowej API archiwum rezerwacji (tylko odczyt).
 * {@code @WebMvcTest} uruchamia tylko kontroler i {@link GlobalExceptionHandler},
 * a {@link ArchivedReservationService} jest atrapą.
 */
@DisplayName("API archiwum rezerwacji")
@WebMvcTest(ArchivedReservationController.class)
class ArchivedReservationControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ArchivedReservationService archivedReservationService;

    /**
     * Wpis archiwum zawiera skopiowane dane lotu i pasażera oraz datę archiwizacji.
     */
    @Test
    @DisplayName("GET /api/archived-reservations zwraca archiwum z danymi lotu i pasażera")
    void returnsArchivedReservations() throws Exception {
        ArchivedReservation archived = new ArchivedReservation(ReservationControllerTests.reservation());
        when(archivedReservationService.getAll()).thenReturn(List.of(archived));

        mockMvc.perform(get("/api/archived-reservations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].reservationNumber").value("K7XQ2M"))
                .andExpect(jsonPath("$[0].flightNumber").value("LO123"))
                .andExpect(jsonPath("$[0].passengerEmail").value("jan.kowalski@example.com"))
                .andExpect(jsonPath("$[0].archivedAt").exists());
    }

    /**
     * Nieistniejący wpis archiwum zwraca 404.
     */
    @Test
    @DisplayName("GET /api/archived-reservations/{id} zwraca 404, gdy wpis nie istnieje")
    void returns404WhenArchivedReservationNotFound() throws Exception {
        when(archivedReservationService.getById(99L)).thenThrow(new ArchivedReservationNotFoundException(99L));

        mockMvc.perform(get("/api/archived-reservations/99"))
                .andExpect(status().isNotFound());
    }

    /**
     * Archiwum jest tylko do odczytu: próba zapisu zwraca 405 (metoda niedozwolona).
     */
    @Test
    @DisplayName("Archiwum jest tylko do odczytu - POST zwraca 405")
    void archiveIsReadOnly() throws Exception {
        mockMvc.perform(post("/api/archived-reservations"))
                .andExpect(status().isMethodNotAllowed());
    }
}
