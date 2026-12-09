package pl.trzaskoma.flight_reservation.controller;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import pl.trzaskoma.flight_reservation.exception.FlightAlreadyDepartedException;
import pl.trzaskoma.flight_reservation.exception.FlightNotFoundException;
import pl.trzaskoma.flight_reservation.exception.InvalidSeatNumberException;
import pl.trzaskoma.flight_reservation.exception.ReservationNotFoundException;
import pl.trzaskoma.flight_reservation.exception.SeatAlreadyTakenException;
import pl.trzaskoma.flight_reservation.model.Reservation;
import pl.trzaskoma.flight_reservation.service.FlightService;
import pl.trzaskoma.flight_reservation.service.PassengerService;
import pl.trzaskoma.flight_reservation.service.ReservationService;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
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
 * Testy warstwy webowej API rezerwacji.
 * <p>
 * {@code @WebMvcTest} uruchamia tylko kontroler i {@link GlobalExceptionHandler}, a serwisy są atrapami.
 * Oprócz kodów HTTP sprawdzają, że kontroler zamienia {@code flightId} i {@code passengerId} z żądania
 * na lot i pasażera oraz że odpowiedź zawiera dane wymagane w zadaniu.
 */
@DisplayName("API rezerwacji")
@WebMvcTest(ReservationController.class)
class ReservationControllerTests {

    private static final String REQUEST = """
            {"flightId": 1, "passengerId": 1, "seatNumber": 12}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReservationService reservationService;

    @MockitoBean
    private FlightService flightService;

    @MockitoBean
    private PassengerService passengerService;

    /**
     * Odpowiedź zawiera dane wymagane w zadaniu: numer rezerwacji, numer lotu, miejsce,
     * dane pasażera i informację, czy wylot się odbył.
     */
    @Test
    @DisplayName("GET /api/reservations/{id} zwraca rezerwację z danymi lotu i pasażera")
    void returnsReservationWithFlightAndPassengerData() throws Exception {
        when(reservationService.getById(1L)).thenReturn(reservation());

        mockMvc.perform(get("/api/reservations/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reservationNumber").value("K7XQ2M"))
                .andExpect(jsonPath("$.flightNumber").value("LO123"))
                .andExpect(jsonPath("$.seatNumber").value(12))
                .andExpect(jsonPath("$.passengerFirstName").value("Jan"))
                .andExpect(jsonPath("$.passengerLastName").value("Kowalski"))
                .andExpect(jsonPath("$.passengerEmail").value("jan.kowalski@example.com"))
                .andExpect(jsonPath("$.passengerPhoneNumber").value("+48123456789"))
                .andExpect(jsonPath("$.flightDeparted").value(false));
    }

    /**
     * GET /api/reservations zwraca listę rezerwacji.
     */
    @Test
    @DisplayName("GET /api/reservations zwraca listę rezerwacji")
    void returnsAllReservations() throws Exception {
        when(reservationService.getAll()).thenReturn(List.of(reservation()));

        mockMvc.perform(get("/api/reservations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].reservationNumber").value("K7XQ2M"));
    }

    /**
     * Nieistniejąca rezerwacja zwraca 404.
     */
    @Test
    @DisplayName("GET /api/reservations/{id} zwraca 404, gdy rezerwacja nie istnieje")
    void returns404WhenReservationNotFound() throws Exception {
        when(reservationService.getById(99L)).thenThrow(new ReservationNotFoundException(99L));

        mockMvc.perform(get("/api/reservations/99"))
                .andExpect(status().isNotFound());
    }

    /**
     * Kontroler pobiera lot i pasażera po id z żądania i przekazuje je do serwisu razem z miejscem.
     */
    @Test
    @DisplayName("POST /api/reservations tworzy rezerwację z lotem i pasażerem z żądania")
    void createsReservation() throws Exception {
        when(flightService.getById(1L)).thenReturn(FlightControllerTests.flight(1L));
        when(passengerService.getById(1L)).thenReturn(PassengerControllerTests.passenger(1L));
        when(reservationService.create(any())).thenReturn(reservation());

        mockMvc.perform(post("/api/reservations").contentType(MediaType.APPLICATION_JSON).content(REQUEST))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.reservationNumber").value("K7XQ2M"));
        verify(reservationService).create(argThat(r ->
                r.getFlight().getId() == 1L && r.getPassenger().getId() == 1L && r.getSeatNumber() == 12));
    }

    /**
     * Brak wymaganych pól zwraca 400 z listą pól, a serwis nie jest wywoływany.
     */
    @Test
    @DisplayName("POST /api/reservations bez wymaganych pól zwraca 400")
    void rejectsInvalidReservation() throws Exception {
        mockMvc.perform(post("/api/reservations").contentType(MediaType.APPLICATION_JSON).content("{\"seatNumber\": 0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.flightId").exists())
                .andExpect(jsonPath("$.errors.passengerId").exists())
                .andExpect(jsonPath("$.errors.seatNumber").exists());
        verify(reservationService, never()).create(any());
    }

    /**
     * Rezerwacja na nieistniejący lot zwraca 404.
     */
    @Test
    @DisplayName("POST /api/reservations zwraca 404, gdy lot nie istnieje")
    void returns404WhenFlightNotFound() throws Exception {
        when(flightService.getById(1L)).thenThrow(new FlightNotFoundException(1L));

        mockMvc.perform(post("/api/reservations").contentType(MediaType.APPLICATION_JSON).content(REQUEST))
                .andExpect(status().isNotFound());
        verify(reservationService, never()).create(any());
    }

    /**
     * Zajęte miejsce zwraca 409 z komunikatem z wyjątku.
     */
    @Test
    @DisplayName("POST /api/reservations zwraca 409, gdy miejsce jest zajęte")
    void returns409WhenSeatTaken() throws Exception {
        givenFlightAndPassengerExist();
        when(reservationService.create(any())).thenThrow(new SeatAlreadyTakenException("LO123", 12));

        mockMvc.perform(post("/api/reservations").contentType(MediaType.APPLICATION_JSON).content(REQUEST))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Seat 12 on flight LO123 is already taken"));
    }

    /**
     * Miejsce spoza samolotu zwraca 422.
     */
    @Test
    @DisplayName("POST /api/reservations zwraca 422 dla miejsca spoza samolotu")
    void returns422WhenSeatOutsideOfPlane() throws Exception {
        givenFlightAndPassengerExist();
        when(reservationService.create(any())).thenThrow(new InvalidSeatNumberException("LO123", 999, 180));

        mockMvc.perform(post("/api/reservations").contentType(MediaType.APPLICATION_JSON).content(REQUEST))
                .andExpect(status().isUnprocessableContent());
    }

    /**
     * Rezerwacja na lot, który już się odbył, zwraca 422.
     */
    @Test
    @DisplayName("POST /api/reservations zwraca 422 dla lotu, który już się odbył")
    void returns422WhenFlightDeparted() throws Exception {
        givenFlightAndPassengerExist();
        when(reservationService.create(any())).thenThrow(new FlightAlreadyDepartedException("LO123"));

        mockMvc.perform(post("/api/reservations").contentType(MediaType.APPLICATION_JSON).content(REQUEST))
                .andExpect(status().isUnprocessableContent());
    }

    /**
     * Zmiana rezerwacji przekazuje id z adresu do serwisu i zwraca rezerwację po zmianie.
     */
    @Test
    @DisplayName("PUT /api/reservations/{id} zmienia rezerwację i zwraca 200")
    void updatesReservation() throws Exception {
        givenFlightAndPassengerExist();
        when(reservationService.update(eq(1L), any())).thenReturn(reservation());

        mockMvc.perform(put("/api/reservations/1").contentType(MediaType.APPLICATION_JSON).content(REQUEST))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reservationNumber").value("K7XQ2M"));
    }

    /**
     * DELETE anuluje rezerwację (przeniesienie do archiwum) i zwraca 204.
     */
    @Test
    @DisplayName("DELETE /api/reservations/{id} anuluje rezerwację i zwraca 204")
    void cancelsReservation() throws Exception {
        mockMvc.perform(delete("/api/reservations/1"))
                .andExpect(status().isNoContent());
        verify(reservationService).cancel(1L);
    }

    /**
     * Anulowanie nieistniejącej rezerwacji zwraca 404.
     */
    @Test
    @DisplayName("DELETE /api/reservations/{id} zwraca 404, gdy rezerwacja nie istnieje")
    void returns404WhenCancellingMissingReservation() throws Exception {
        doThrow(new ReservationNotFoundException(99L)).when(reservationService).cancel(99L);

        mockMvc.perform(delete("/api/reservations/99"))
                .andExpect(status().isNotFound());
    }

    /**
     * Ustawia atrapy tak, żeby lot i pasażer o id 1 istniały.
     */
    private void givenFlightAndPassengerExist() {
        when(flightService.getById(1L)).thenReturn(FlightControllerTests.flight(1L));
        when(passengerService.getById(1L)).thenReturn(PassengerControllerTests.passenger(1L));
    }

    /**
     * Tworzy rezerwację K7XQ2M miejsca 12 w locie LO123 (wylot w 2027) dla Jana Kowalskiego.
     */
    static Reservation reservation() {
        Reservation reservation = new Reservation();
        reservation.setId(1L);
        reservation.assignReservationNumber("K7XQ2M");
        reservation.setFlight(FlightControllerTests.flight(1L));
        reservation.setPassenger(PassengerControllerTests.passenger(1L));
        reservation.setSeatNumber(12);
        return reservation;
    }
}
