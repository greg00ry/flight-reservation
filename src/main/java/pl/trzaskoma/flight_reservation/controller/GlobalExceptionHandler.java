package pl.trzaskoma.flight_reservation.controller;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import pl.trzaskoma.flight_reservation.exception.*;

import java.util.Map;
import java.util.TreeMap;

/**
 * Zamienia wyjątki na odpowiedzi HTTP w standardowym formacie ProblemDetail (RFC 9457):
 * {@code {"status": 404, "title": "Not Found", "detail": "Flight with id 5 not found", ...}}.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    /** Zasób o podanym id nie istnieje. */
    @ExceptionHandler({
            FlightNotFoundException.class,
            PassengerNotFoundException.class,
            ReservationNotFoundException.class,
            ArchivedReservationNotFoundException.class})
    public ProblemDetail handleNotFound(RuntimeException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    /** Miejsce jest już zarezerwowane - konflikt z istniejącą rezerwacją. */
    @ExceptionHandler(SeatAlreadyTakenException.class)
    public ProblemDetail handleSeatTaken(SeatAlreadyTakenException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
    }

    /** Żądanie jest poprawne technicznie, ale łamie regułę biznesową (miejsce poza samolotem, lot się odbył). */
    @ExceptionHandler({InvalidSeatNumberException.class, FlightAlreadyDepartedException.class})
    public ProblemDetail handleBusinessRule(RuntimeException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, ex.getMessage());
    }

    /** Błędy walidacji danych wejściowych (@Valid) - zwraca listę pól z opisem błędu. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new TreeMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(error -> errors.put(error.getField(), error.getDefaultMessage()));
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Invalid request data");
        problem.setProperty("errors", errors);
        return problem;
    }

    /**
     * Naruszenie ograniczenia w bazie, np. istniejący już numer lotu albo to samo miejsce
     * zarezerwowane w tej samej chwili przez dwie osoby (unikalny indeks zatrzymał drugą rezerwację).
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail handleDataIntegrity(DataIntegrityViolationException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "Data conflicts with existing records (e.g. duplicate flight number or seat already taken)");
    }
}
