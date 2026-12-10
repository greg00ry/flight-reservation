package pl.trzaskoma.flight_reservation.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;
import pl.trzaskoma.flight_reservation.model.ArchivedReservation;
import pl.trzaskoma.flight_reservation.model.Flight;
import pl.trzaskoma.flight_reservation.model.Passenger;
import pl.trzaskoma.flight_reservation.model.Reservation;
import pl.trzaskoma.flight_reservation.model.TripType;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

/**
 * Testy jednostkowe treści i adresowania maili.
 * Wysyłka jest zastąpiona atrapą {@link JavaMailSender}, która przechwytuje wiadomość do sprawdzenia.
 */
@DisplayName("Serwis maili")
@ExtendWith(MockitoExtension.class)
class MailServiceTests {

    @Mock
    private JavaMailSender mailSender;

    private MailService service;

    /**
     * Przed każdym testem tworzy serwis z atrapą wysyłki i ustawia adres nadawcy
     * (w aplikacji pochodzi on z application.properties).
     */
    @BeforeEach
    void setUp() {
        service = new MailService(mailSender);
        ReflectionTestUtils.setField(service, "from", "noreply@test.local");
    }

    /**
     * Potwierdzenie trafia na adres pasażera i zawiera dane wymagane w zadaniu:
     * numer rezerwacji, numer lotu i datę wylotu.
     */
    @Test
    @DisplayName("Potwierdzenie rezerwacji zawiera numer rezerwacji, numer lotu i datę wylotu")
    void confirmationContainsRequiredData() {
        service.sendReservationConfirmation(reservation());

        SimpleMailMessage message = sentMessage();
        assertThat(message.getFrom()).isEqualTo("noreply@test.local");
        assertThat(message.getTo()).containsExactly("jan.kowalski@example.com");
        assertThat(message.getSubject()).contains("K7XQ2M");
        assertThat(message.getText()).contains("K7XQ2M", "LO123", "15.03.2027 10:30");
    }

    /**
     * Mail o wymaganej zmianie miejsca podaje stare miejsce i nowy dostępny zakres.
     */
    @Test
    @DisplayName("Mail o zmianie miejsca podaje stare miejsce i nowy zakres miejsc")
    void seatChangeMailContainsSeatAndNewRange() {
        service.sendSeatChangeRequired(reservation(), 150);

        assertThat(sentMessage().getText()).contains("miejsce 12", "1-150");
    }

    /**
     * Mail o odwołaniu lotu korzysta z danych z archiwum, bo lot i rezerwacja już nie istnieją.
     */
    @Test
    @DisplayName("Mail o odwołaniu lotu korzysta z danych z archiwum")
    void cancellationMailUsesArchivedData() {
        service.sendFlightCancelled(new ArchivedReservation(reservation()));

        SimpleMailMessage message = sentMessage();
        assertThat(message.getTo()).containsExactly("jan.kowalski@example.com");
        assertThat(message.getText()).contains("LO123", "K7XQ2M", "odwołany");
    }

    /**
     * Mail o anulowaniu rezerwacji korzysta z danych z archiwum, bo rezerwacja jest już usunięta.
     */
    @Test
    @DisplayName("Mail o anulowaniu rezerwacji korzysta z danych z archiwum")
    void reservationCancelledMailUsesArchivedData() {
        service.sendReservationCancelled(new ArchivedReservation(reservation()));

        SimpleMailMessage message = sentMessage();
        assertThat(message.getTo()).containsExactly("jan.kowalski@example.com");
        assertThat(message.getSubject()).isEqualTo("Anulowanie rezerwacji K7XQ2M");
        assertThat(message.getText()).contains("K7XQ2M", "LO123", "15.03.2027 10:30");
    }

    /**
     * Mail o zmianie lotu podaje aktualne dane lotu.
     */
    @Test
    @DisplayName("Mail o zmianie lotu podaje aktualne dane lotu")
    void flightChangedMailContainsCurrentData() {
        service.sendFlightChanged(reservation());

        assertThat(sentMessage().getText()).contains("LO123", "Warszawa (WAW) - Kraków (KRK)", "15.03.2027 10:30");
    }

    /**
     * Błąd serwera pocztowego jest logowany i nie przerywa operacji, która wysłała maila.
     */
    @Test
    @DisplayName("Błąd wysyłki nie przerywa operacji")
    void sendFailureDoesNotThrow() {
        doThrow(new MailSendException("SMTP down")).when(mailSender).send(any(SimpleMailMessage.class));

        assertThatCode(() -> service.sendReservationConfirmation(reservation())).doesNotThrowAnyException();
    }

    /**
     * Zwraca wiadomość przekazaną do atrapy wysyłki.
     */
    private SimpleMailMessage sentMessage() {
        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());
        return captor.getValue();
    }

    /**
     * Tworzy rezerwację K7XQ2M miejsca 12 w locie LO123 Warszawa - Kraków dla Jana Kowalskiego.
     */
    private static Reservation reservation() {
        Flight flight = new Flight();
        flight.setFlightNumber("LO123");
        flight.setDeparture("Warszawa (WAW)");
        flight.setArrival("Kraków (KRK)");
        flight.setDepartureTime(LocalDateTime.of(2027, 3, 15, 10, 30));
        flight.setDurationMinutes(55);
        flight.setTripType(TripType.ONE_WAY);
        flight.setSeatCount(180);

        Passenger passenger = new Passenger();
        passenger.setFirstName("Jan");
        passenger.setLastName("Kowalski");
        passenger.setEmail("jan.kowalski@example.com");
        passenger.setPhoneNumber("+48123456789");

        Reservation reservation = new Reservation();
        reservation.assignReservationNumber("K7XQ2M");
        reservation.setFlight(flight);
        reservation.setPassenger(passenger);
        reservation.setSeatNumber(12);
        return reservation;
    }
}
