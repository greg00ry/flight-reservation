package pl.trzaskoma.flight_reservation.controller;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import pl.trzaskoma.flight_reservation.exception.FlightNotFoundException;
import pl.trzaskoma.flight_reservation.model.Flight;
import pl.trzaskoma.flight_reservation.model.TripType;
import pl.trzaskoma.flight_reservation.service.FlightService;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testy warstwy webowej API lotów.
 * <p>
 * {@code @WebMvcTest} uruchamia tylko kontroler i {@link GlobalExceptionHandler} (bez bazy i serwisów),
 * a {@link FlightService} jest atrapą. Sprawdzają adresy, kody HTTP, format JSON, walidację żądań
 * i zamianę wyjątków na odpowiedzi - logikę biznesową sprawdzają testy serwisów.
 */
@DisplayName("API lotów")
@WebMvcTest(FlightController.class)
class FlightControllerTests {

    private static final String VALID_FLIGHT = """
            {"flightNumber": "LO123", "departure": "Warszawa (WAW)", "arrival": "Kraków (KRK)",
             "departureTime": "2027-03-15T10:30:00", "durationMinutes": 55, "tripType": "ONE_WAY", "seatCount": 180}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private FlightService flightService;

    /**
     * GET /api/flights zwraca listę lotów w formacie JSON.
     */
    @Test
    @DisplayName("GET /api/flights zwraca listę lotów")
    void returnsAllFlights() throws Exception {
        when(flightService.getAll()).thenReturn(List.of(flight(1L)));

        mockMvc.perform(get("/api/flights"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].flightNumber").value("LO123"))
                .andExpect(jsonPath("$[0].departureTime").value("2027-03-15T10:30:00"))
                .andExpect(jsonPath("$[0].tripType").value("ONE_WAY"));
    }

    /**
     * Nieistniejący lot zwraca 404 z komunikatem w formacie ProblemDetail.
     */
    @Test
    @DisplayName("GET /api/flights/{id} zwraca 404, gdy lot nie istnieje")
    void returns404WhenFlightNotFound() throws Exception {
        when(flightService.getById(99L)).thenThrow(new FlightNotFoundException(99L));

        mockMvc.perform(get("/api/flights/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value("Flight with id 99 not found"));
    }

    /**
     * Poprawne dane tworzą lot: 201 i lot z nadanym id w odpowiedzi.
     */
    @Test
    @DisplayName("POST /api/flights tworzy lot i zwraca 201")
    void createsFlight() throws Exception {
        when(flightService.create(any())).thenReturn(flight(1L));

        mockMvc.perform(post("/api/flights").contentType(MediaType.APPLICATION_JSON).content(VALID_FLIGHT))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.flightNumber").value("LO123"));
    }

    /**
     * Błędne dane zwracają 400 z listą błędnych pól, a serwis nie jest wywoływany.
     * Liczba jako miejsce przylotu jest odrzucana przez wzorzec nazwy miejsca.
     */
    @Test
    @DisplayName("POST /api/flights z błędnymi danymi zwraca 400 z listą pól")
    void rejectsInvalidFlight() throws Exception {
        String invalid = """
                {"flightNumber": "wrong!", "departure": "Warszawa (WAW)", "arrival": 123,
                 "departureTime": "2027-03-15T10:30:00", "durationMinutes": 0, "tripType": "ONE_WAY", "seatCount": 180}
                """;

        mockMvc.perform(post("/api/flights").contentType(MediaType.APPLICATION_JSON).content(invalid))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.flightNumber").exists())
                .andExpect(jsonPath("$.errors.arrival").exists())
                .andExpect(jsonPath("$.errors.durationMinutes").exists());
        verify(flightService, never()).create(any());
    }

    /**
     * Duplikat numeru lotu (naruszenie unikalnego indeksu w bazie) zwraca 409.
     */
    @Test
    @DisplayName("POST /api/flights z istniejącym numerem lotu zwraca 409")
    void returns409ForDuplicateFlightNumber() throws Exception {
        when(flightService.create(any())).thenThrow(new DataIntegrityViolationException("duplicate"));

        mockMvc.perform(post("/api/flights").contentType(MediaType.APPLICATION_JSON).content(VALID_FLIGHT))
                .andExpect(status().isConflict());
    }

    /**
     * Zmiana lotu przekazuje id z adresu do serwisu i zwraca lot po zmianie.
     */
    @Test
    @DisplayName("PUT /api/flights/{id} zmienia lot i zwraca 200")
    void updatesFlight() throws Exception {
        when(flightService.update(eq(1L), any())).thenReturn(flight(1L));

        mockMvc.perform(put("/api/flights/1").contentType(MediaType.APPLICATION_JSON).content(VALID_FLIGHT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    /**
     * Usunięcie lotu zwraca 204 bez treści.
     */
    @Test
    @DisplayName("DELETE /api/flights/{id} usuwa lot i zwraca 204")
    void deletesFlight() throws Exception {
        mockMvc.perform(delete("/api/flights/1"))
                .andExpect(status().isNoContent());
        verify(flightService).delete(1L);
    }

    /**
     * Usunięcie nieistniejącego lotu zwraca 404.
     */
    @Test
    @DisplayName("DELETE /api/flights/{id} zwraca 404, gdy lot nie istnieje")
    void returns404WhenDeletingMissingFlight() throws Exception {
        doThrow(new FlightNotFoundException(99L)).when(flightService).delete(99L);

        mockMvc.perform(delete("/api/flights/99"))
                .andExpect(status().isNotFound());
    }

    /**
     * Tworzy lot LO123 Warszawa - Kraków o podanym id.
     */
    static Flight flight(Long id) {
        Flight flight = new Flight();
        flight.setId(id);
        flight.setFlightNumber("LO123");
        flight.setDeparture("Warszawa (WAW)");
        flight.setArrival("Kraków (KRK)");
        flight.setDepartureTime(LocalDateTime.of(2027, 3, 15, 10, 30));
        flight.setDurationMinutes(55);
        flight.setTripType(TripType.ONE_WAY);
        flight.setSeatCount(180);
        return flight;
    }
}
