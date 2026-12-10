# Flight Reservation

System do rezerwacji lotów napisany w Spring Boot. Można dodawać, zmieniać, usuwać i odczytywać loty, pasażerów i rezerwacje. Po utworzeniu rezerwacji pasażer dostaje maila.

Opis endpointów, błędów i maili jest w [API.md](API.md).

## Technologie

- Java 21
- Spring Boot 4 (Web MVC, Data JPA, Validation, Mail)
- H2 (baza w pamięci)
- Lombok
- JUnit 5, Mockito, AssertJ

## Uruchomienie

Potrzebna jest Java 21. Maven nie jest potrzebny, bo projekt ma Maven Wrapper.

Maile lokalnie odbiera Mailpit. Najprościej uruchomić go w Dockerze:

```bash
docker run -d --rm --name mailpit -p 8025:8025 -p 1025:1025 axllent/mailpit
```

Porty muszą być dokładnie takie:

- `1025` to port SMTP, na który aplikacja wysyła maile (ustawiony w `application.properties` jako `spring.mail.port`),
- `8025` to strona, na której widać maile: `http://localhost:8025`.

Mailpit pokazuje tylko maile wysłane wtedy, gdy był uruchomiony. Trzyma je w pamięci, więc po zatrzymaniu kontenera znikają.

Bez Mailpita aplikacja też działa, tylko błąd wysyłki maila trafi do logów.

Uruchomienie aplikacji (port 8080):

```bash
./mvnw spring-boot:run
```

Testy:

```bash
./mvnw test
```

Na Windowsie zamiast `./mvnw` jest `mvnw.cmd`.

Baza działa w pamięci, więc po zatrzymaniu aplikacji dane znikają.

## Model danych

```
Passenger 1 ──── * Reservation * ──── 1 Flight
```

## Decyzje projektowe


### Numer rezerwacji

Rezerwacja ma osobno `id` z bazy i `reservationNumber` (np. `K7XQ2M`), który dostaje pasażer. Gdyby numerem rezerwacji było `id`, numery szłyby po kolei (1, 2, 3) i łatwo byłoby zgadnąć cudzą rezerwację. Numer jest losowany z 6 znaków bez tych, które łatwo pomylić (`0`/`O`, `1`/`I`). Przed zapisem serwis sprawdza, czy numer nie jest zajęty, a kolumna ma unikalny indeks.

### Numer miejsca

W zadaniu numer miejsca jest w klasie lotu, ale jeden lot ma wiele rezerwacji i każda ma swoje miejsce. Dlatego numer miejsca jest w rezerwacji, a lot ma liczbę miejsc (`seatCount`), żeby było wiadomo, jakie miejsca istnieją.

### Data wylotu

Na liście pól lotu w zadaniu nie ma daty wylotu, ale jest potrzebna do maila i do sprawdzenia, czy wylot już się odbył. Dlatego lot ma pole `departureTime`.

### Lot w jedną stronę lub z powrotem

Typ lotu to enum `TripType` (`ONE_WAY`, `ROUND_TRIP`) zamiast `boolean`. Jest czytelniejszy i można go łatwo rozszerzyć.

### Dane pasażera i numer lotu w rezerwacji

Rezerwacja ma zawierać numer lotu oraz imię, nazwisko, email i telefon pasażera. Nie kopiuję tych danych do rezerwacji, tylko rezerwacja wskazuje na lot i pasażera. Dzięki temu dane są w jednym miejscu, a zmianę np. telefonu pasażera od razu widać we wszystkich jego rezerwacjach. W odpowiedzi API te dane i tak są w rezerwacji.

Email pasażera nie jest unikalny, bo jedna osoba może kupić bilety dla całej rodziny i podać wszędzie swój adres.

### Czy wylot już się odbył

Ta informacja jest wyliczana z daty wylotu, a nie zapisywana w bazie. Zapisana flaga musiałaby być aktualizowana, a wyliczana jest zawsze aktualna.

### Sprawdzanie, czy miejsce jest zajęte

Sprawdzanie jest w dwóch miejscach:

1. Serwis przed zapisem sprawdza, czy miejsce jest wolne i czy w ogóle istnieje w samolocie. Jeśli nie, zwraca czytelny błąd.
2. Baza ma unikalny indeks na parze (lot, miejsce). Samo sprawdzenie w kodzie nie wystarczy, bo może wystąpić race condition: dwie osoby rezerwują to samo miejsce w tej samej chwili, obie przechodzą sprawdzenie, zanim któraś zapisze rezerwację, i obie próbują zapisać. Indeks pilnuje, żeby zapisała się tylko jedna rezerwacja, a druga dostaje błąd 409.

Ten sam problem dotyczy numeru rezerwacji, dlatego kolumna z numerem też ma unikalny indeks.

Nie da się też zarezerwować miejsca w locie, który już się odbył.

### Mail po utworzeniu rezerwacji

Mail zawiera numer rezerwacji, numer lotu i datę wylotu. Jeśli serwer pocztowy nie działa, błąd jest logowany, ale rezerwacja i tak się zapisuje. Rezerwacja jest ważniejsza niż mail.

### Usuwanie lotów i pasażerów

Na lot i pasażera wskazują rezerwacje, więc nie da się ich po prostu usunąć z bazy. Przed usunięciem lotu lub pasażera jego rezerwacje trafiają do archiwum (`archived_reservations`). Anulowana rezerwacja też trafia do archiwum. Archiwum przechowuje kopię danych, więc da się je odczytać nawet po usunięciu lotu lub pasażera.

### Walidacja i obsługa błędów

Dane wejściowe są walidowane (np. format numeru lotu, email, telefon, imię tylko z liter). Błędy są zwracane w jednym formacie (`ProblemDetail`) z odpowiednim kodem:

| Kod | Kiedy |
|---|---|
| 400 | niepoprawne dane, z listą błędnych pól |
| 404 | lot, pasażer lub rezerwacja nie istnieje |
| 409 | miejsce zajęte albo numer lotu już istnieje |
| 422 | miejsce nie istnieje w samolocie albo lot już się odbył |
