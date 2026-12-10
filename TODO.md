# TODO

## Maile

- [ ] **Link w mailu o wymaganej zmianie miejsca** (`MailService.sendSeatChangeRequired`)
  - Mail prosi pasażera o wybranie nowego miejsca, ale nie mówi, gdzie ma to zrobić.
  - Potrzebny link do strony zmiany miejsca, np. `{app.base-url}/reservations/{reservationNumber}`.
    Adres bazowy aplikacji powinien być w `application.properties`, a nie wpisany w kodzie.
  - Wymaga strony, na którą link prowadzi, czyli frontendu. Bez niego link mógłby prowadzić najwyżej do API.

- [ ] **Do decyzji: inne operacje bez maila**
  - Usunięcie pasażera (`PassengerService.delete`) archiwizuje jego rezerwacje bez powiadomienia.
  - Zmiana rezerwacji (`ReservationService.update`, np. inne miejsce) nie wysyła potwierdzenia zmiany.
