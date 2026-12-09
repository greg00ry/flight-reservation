package pl.trzaskoma.flight_reservation.controller;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import pl.trzaskoma.flight_reservation.exception.PassengerNotFoundException;
import pl.trzaskoma.flight_reservation.model.Passenger;
import pl.trzaskoma.flight_reservation.service.PassengerService;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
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
 * Testy warstwy webowej API pasażerów.
 * {@code @WebMvcTest} uruchamia tylko kontroler i {@link GlobalExceptionHandler}, a {@link PassengerService} jest atrapą.
 */
@DisplayName("API pasażerów")
@WebMvcTest(PassengerController.class)
class PassengerControllerTests {

    private static final String VALID_PASSENGER = """
            {"firstName": "Jan", "lastName": "Kowalski", "email": "jan.kowalski@example.com", "phoneNumber": "+48123456789"}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PassengerService passengerService;

    /**
     * GET /api/passengers zwraca listę pasażerów w formacie JSON.
     */
    @Test
    @DisplayName("GET /api/passengers zwraca listę pasażerów")
    void returnsAllPassengers() throws Exception {
        when(passengerService.getAll()).thenReturn(List.of(passenger(1L)));

        mockMvc.perform(get("/api/passengers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].firstName").value("Jan"))
                .andExpect(jsonPath("$[0].email").value("jan.kowalski@example.com"));
    }

    /**
     * Nieistniejący pasażer zwraca 404.
     */
    @Test
    @DisplayName("GET /api/passengers/{id} zwraca 404, gdy pasażer nie istnieje")
    void returns404WhenPassengerNotFound() throws Exception {
        when(passengerService.getById(99L)).thenThrow(new PassengerNotFoundException(99L));

        mockMvc.perform(get("/api/passengers/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Passenger with id 99 not found"));
    }

    /**
     * Poprawne dane tworzą pasażera: 201 i pasażer z nadanym id w odpowiedzi.
     */
    @Test
    @DisplayName("POST /api/passengers tworzy pasażera i zwraca 201")
    void createsPassenger() throws Exception {
        when(passengerService.create(any())).thenReturn(passenger(1L));

        mockMvc.perform(post("/api/passengers").contentType(MediaType.APPLICATION_JSON).content(VALID_PASSENGER))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1));
    }

    /**
     * Błędne dane (liczba jako imię, zły email, za krótki telefon) zwracają 400 z listą pól,
     * a serwis nie jest wywoływany.
     */
    @Test
    @DisplayName("POST /api/passengers z błędnymi danymi zwraca 400 z listą pól")
    void rejectsInvalidPassenger() throws Exception {
        String invalid = """
                {"firstName": 123, "lastName": "Kowalski", "email": "not-an-email", "phoneNumber": "12"}
                """;

        mockMvc.perform(post("/api/passengers").contentType(MediaType.APPLICATION_JSON).content(invalid))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.firstName").exists())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.phoneNumber").exists());
        verify(passengerService, never()).create(any());
    }

    /**
     * Zmiana pasażera przekazuje id z adresu do serwisu i zwraca pasażera po zmianie.
     */
    @Test
    @DisplayName("PUT /api/passengers/{id} zmienia pasażera i zwraca 200")
    void updatesPassenger() throws Exception {
        when(passengerService.update(eq(1L), any())).thenReturn(passenger(1L));

        mockMvc.perform(put("/api/passengers/1").contentType(MediaType.APPLICATION_JSON).content(VALID_PASSENGER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    /**
     * Usunięcie pasażera zwraca 204 bez treści.
     */
    @Test
    @DisplayName("DELETE /api/passengers/{id} usuwa pasażera i zwraca 204")
    void deletesPassenger() throws Exception {
        mockMvc.perform(delete("/api/passengers/1"))
                .andExpect(status().isNoContent());
        verify(passengerService).delete(1L);
    }

    /**
     * Tworzy pasażera Jana Kowalskiego o podanym id.
     */
    static Passenger passenger(Long id) {
        Passenger passenger = new Passenger();
        passenger.setId(id);
        passenger.setFirstName("Jan");
        passenger.setLastName("Kowalski");
        passenger.setEmail("jan.kowalski@example.com");
        passenger.setPhoneNumber("+48123456789");
        return passenger;
    }
}
