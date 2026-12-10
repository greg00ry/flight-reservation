# Flight Reservation: dokumentacja API

**Adres bazowy:** `http://localhost:8080/api`
**Format:** JSON (`Content-Type: application/json`)
**Daty:** ISO 8601 bez strefy czasowej, np. `2027-03-15T10:30:00`

## Przegląd

| Metoda | Ścieżka | Opis |
|---|---|---|
| GET | `/flights` | lista lotów |
| GET | `/flights/{id}` | jeden lot |
| POST | `/flights` | nowy lot |
| PUT | `/flights/{id}` | zmiana lotu (wysyła maile do pasażerów) |
| DELETE | `/flights/{id}` | usunięcie lotu (rezerwacje → archiwum, maile do pasażerów) |
| GET | `/passengers` | lista pasażerów |
| GET | `/passengers/{id}` | jeden pasażer |
| POST | `/passengers` | nowy pasażer |
| PUT | `/passengers/{id}` | zmiana danych pasażera |
| DELETE | `/passengers/{id}` | usunięcie pasażera (rezerwacje → archiwum) |
| GET | `/reservations` | lista aktywnych rezerwacji |
| GET | `/reservations/{id}` | jedna rezerwacja |
| POST | `/reservations` | nowa rezerwacja (mail z potwierdzeniem) |
| PUT | `/reservations/{id}` | zmiana lotu, pasażera lub miejsca |
| DELETE | `/reservations/{id}` | anulowanie rezerwacji (→ archiwum, mail z potwierdzeniem) |
| GET | `/archived-reservations` | lista zarchiwizowanych rezerwacji |
| GET | `/archived-reservations/{id}` | jedna zarchiwizowana rezerwacja |

---

## Loty: `/api/flights`

### Model żądania

| Pole | Typ | Wymagania |
|---|---|---|
| `flightNumber` | string | 2 znaki kodu linii + 1–4 cyfry + opcjonalna litera, np. `LO123`, `FR1234`; unikalny |
| `departure` | string | niepuste, maks. 100 znaków; zaczyna się od litery, dalej tylko litery, spacje, kropki, myślniki i nawiasy, np. `Warszawa (WAW)`, `Bielsko-Biała` |
| `arrival` | string | jak `departure` |
| `departureTime` | datetime | wymagane |
| `durationMinutes` | int | > 0 |
| `tripType` | enum | `ONE_WAY` lub `ROUND_TRIP` |
| `seatCount` | int | > 0 |

### Model odpowiedzi
```json
{
  "id": 1,
  "flightNumber": "LO123",
  "departure": "Warszawa (WAW)",
  "arrival": "Kraków (KRK)",
  "departureTime": "2027-03-15T10:30:00",
  "durationMinutes": 55,
  "tripType": "ONE_WAY",
  "seatCount": 180
}
```

### `GET /flights`
Zwraca `200` z tablicą lotów (pustą, gdy lotów nie ma).

### `GET /flights/{id}`
Zwraca `200` z lotem albo `404`, gdy lot nie istnieje.

### `POST /flights`
```bash
curl -X POST localhost:8080/api/flights -H "Content-Type: application/json" -d '{
  "flightNumber": "LO123",
  "departure": "Warszawa (WAW)",
  "arrival": "Kraków (KRK)",
  "departureTime": "2027-03-15T10:30:00",
  "durationMinutes": 55,
  "tripType": "ONE_WAY",
  "seatCount": 180
}'
```

| Status | Kiedy |
|---|---|
| `201` | utworzono; w odpowiedzi lot z nadanym `id` |
| `400` | błędne dane (lista pól w `errors`) |
| `409` | lot o takim numerze już istnieje |

### `PUT /flights/{id}`
Ciało żądania jak w `POST`, czyli pełne dane lotu.

**Efekty uboczne:**
- każdy pasażer z rezerwacją w tym locie dostaje maila **„Zmiana w locie”**,
- jeśli nowa liczba miejsc jest mniejsza niż numer zarezerwowanego miejsca, pasażer dostaje dodatkowo maila **„Wymagana zmiana miejsca”** z nowym zakresem miejsc. Zmiana lotu i tak się zapisuje, a nowe miejsce pasażera musi mieścić się w nowej liczbie miejsc.

| Status | Kiedy |
|---|---|
| `200` | zmieniono; w odpowiedzi lot po zmianie |
| `400` | błędne dane |
| `404` | lot nie istnieje |
| `409` | numer lotu zajęty przez inny lot |

### `DELETE /flights/{id}`
**Efekty uboczne:** wszystkie rezerwacje lotu trafiają do archiwum, a pasażerowie dostają maila **„Lot … został odwołany”**.

| Status | Kiedy |
|---|---|
| `204` | usunięto |
| `404` | lot nie istnieje |

---

## Pasażerowie: `/api/passengers`

### Model żądania

| Pole | Typ | Wymagania |
|---|---|---|
| `firstName` | string | niepuste, maks. 50 znaków; zaczyna się od litery, dalej tylko litery, spacje, myślniki i apostrofy, np. `Anna Maria`, `O'Brien` |
| `lastName` | string | jak `firstName`, np. `Kowalska-Nowak` |
| `email` | string | poprawny adres email |
| `phoneNumber` | string | opcjonalny `+` i 9–15 cyfr, np. `+48123456789` |

### Model odpowiedzi
```json
{
  "id": 1,
  "firstName": "Jan",
  "lastName": "Kowalski",
  "email": "jan.kowalski@example.com",
  "phoneNumber": "+48123456789"
}
```

### `GET /passengers`, `GET /passengers/{id}`
Zwracają `200`; dla nieistniejącego pasażera `404`.

### `POST /passengers`
```bash
curl -X POST localhost:8080/api/passengers -H "Content-Type: application/json" -d '{
  "firstName": "Jan",
  "lastName": "Kowalski",
  "email": "jan.kowalski@example.com",
  "phoneNumber": "+48123456789"
}'
```
Zwraca `201` albo `400` przy błędnych danych.

### `PUT /passengers/{id}`
Ciało żądania jak w `POST`. Zwraca `200`, `400` albo `404`. Zmiana danych pasażera od razu obowiązuje we wszystkich jego rezerwacjach.

### `DELETE /passengers/{id}`
**Efekt uboczny:** rezerwacje pasażera trafiają do archiwum. Pasażer nie dostaje maila.

Zwraca `204` albo `404`.

---

## Rezerwacje: `/api/reservations`

### Model żądania

| Pole | Typ | Wymagania |
|---|---|---|
| `flightId` | long | wymagane; `id` istniejącego lotu |
| `passengerId` | long | wymagane; `id` istniejącego pasażera |
| `seatNumber` | int | > 0 |

### Model odpowiedzi
```json
{
  "id": 1,
  "reservationNumber": "K7XQ2M",
  "flightId": 1,
  "flightNumber": "LO123",
  "departureTime": "2027-03-15T10:30:00",
  "seatNumber": 12,
  "passengerId": 1,
  "passengerFirstName": "Jan",
  "passengerLastName": "Kowalski",
  "passengerEmail": "jan.kowalski@example.com",
  "passengerPhoneNumber": "+48123456789",
  "flightDeparted": false
}
```
- **`reservationNumber`**: 6 znaków nadawanych automatycznie. Nie zawiera znaków łatwych do pomylenia (0, O, 1, I) i nigdy się nie zmienia.
- **`flightDeparted`**: wyliczane na bieżąco z daty wylotu.

### `GET /reservations`, `GET /reservations/{id}`
Zwracają `200`; dla nieistniejącej rezerwacji `404`. Lista zawiera tylko aktywne rezerwacje, bez archiwum.

### `POST /reservations`
```bash
curl -X POST localhost:8080/api/reservations -H "Content-Type: application/json" -d '{
  "flightId": 1,
  "passengerId": 1,
  "seatNumber": 12
}'
```
**Efekt uboczny:** pasażer dostaje maila **„Potwierdzenie rezerwacji”** z numerem rezerwacji, numerem lotu i datą wylotu.

| Status | Kiedy |
|---|---|
| `201` | utworzono; w odpowiedzi rezerwacja z numerem |
| `400` | błędne dane |
| `404` | lot lub pasażer nie istnieje |
| `409` | miejsce jest już zarezerwowane |
| `422` | miejsce spoza zakresu 1…`seatCount` albo lot już się odbył |

### `PUT /reservations/{id}`
Ciało żądania jak w `POST`. Pozwala zmienić lot, pasażera lub miejsce, a numer rezerwacji pozostaje ten sam. Nowe miejsce przechodzi tę samą walidację co przy tworzeniu. Pozostanie na dotychczasowym miejscu nie jest błędem. Zmiana rezerwacji nie wysyła maila.

| Status | Kiedy |
|---|---|
| `200` | zmieniono |
| `400` | błędne dane |
| `404` | rezerwacja, lot lub pasażer nie istnieje |
| `409` | nowe miejsce jest zajęte |
| `422` | miejsce spoza zakresu albo lot już się odbył |

### `DELETE /reservations/{id}`
Anuluje rezerwację. Rezerwacja **nie jest kasowana**, tylko przenoszona do archiwum.

**Efekt uboczny:** pasażer dostaje maila **„Anulowanie rezerwacji”** z numerem rezerwacji, numerem lotu i datą wylotu.

Zwraca `204` albo `404`.

---

## Archiwum rezerwacji: `/api/archived-reservations`

Tylko do odczytu. Trafiają tu rezerwacje anulowane oraz rezerwacje usuniętych lotów i pasażerów. Wpis przechowuje **kopię danych z chwili archiwizacji**, dlatego jest czytelny także po usunięciu lotu lub pasażera.

### Model odpowiedzi
```json
{
  "id": 1,
  "reservationNumber": "K7XQ2M",
  "flightNumber": "LO123",
  "departure": "Warszawa (WAW)",
  "arrival": "Kraków (KRK)",
  "departureTime": "2027-03-15T10:30:00",
  "seatNumber": 12,
  "passengerFirstName": "Jan",
  "passengerLastName": "Kowalski",
  "passengerEmail": "jan.kowalski@example.com",
  "passengerPhoneNumber": "+48123456789",
  "archivedAt": "2026-12-08T11:31:38.191534"
}
```

### `GET /archived-reservations`, `GET /archived-reservations/{id}`
Zwracają `200`; dla nieistniejącego wpisu `404`.

---

## Błędy

Błędy mają standardowy format **ProblemDetail** (RFC 9457):
```json
{
  "status": 409,
  "title": "Conflict",
  "detail": "Seat 12 on flight LO123 is already taken"
}
```

Błąd walidacji dodatkowo zawiera listę błędnych pól:
```json
{
  "status": 400,
  "title": "Bad Request",
  "detail": "Invalid request data",
  "errors": {
    "email": "musi być poprawnie sformatowanym adresem e-mail",
    "phoneNumber": "musi pasować do wyrażenia ^\\+?\\d{9,15}$"
  }
}
```

| Status | Znaczenie |
|---|---|
| `400` | błędne dane wejściowe |
| `404` | zasób o podanym `id` nie istnieje |
| `409` | konflikt z istniejącymi danymi: zajęte miejsce, zajęty numer lotu, dwie równoczesne rezerwacje tego samego miejsca |
| `422` | złamana reguła biznesowa: miejsce nie istnieje w samolocie albo lot już się odbył |

**Uwagi:**
- Komunikaty walidacji pól są w języku systemu, na którym działa aplikacja. Komunikaty pozostałych błędów są po angielsku.
- Nieprawidłowy JSON albo nieznana wartość `tripType` zwraca `400`, ale w domyślnym formacie Springa (`timestamp`, `status`, `error`, `path`), a nie jako ProblemDetail.

---

## Maile

| Zdarzenie | Mail |
|---|---|
| `POST /reservations` | potwierdzenie rezerwacji |
| `PUT /flights/{id}` | zmiana w locie (do wszystkich pasażerów lotu) |
| `PUT /flights/{id}` ze zmniejszeniem liczby miejsc | wymagana zmiana miejsca (do pasażerów spoza nowego zakresu) |
| `DELETE /flights/{id}` | odwołanie lotu |
| `DELETE /reservations/{id}` | potwierdzenie anulowania rezerwacji |

Lokalnie maile odbiera Mailpit (`localhost:1025`, podgląd w przeglądarce: `http://localhost:8025`):
```bash
docker run -d --rm --name mailpit -p 8025:8025 -p 1025:1025 axllent/mailpit
```
Gdy serwer pocztowy nie działa, operacja i tak się udaje, a błąd wysyłki trafia do logów.
