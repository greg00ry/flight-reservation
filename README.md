# Flight Reservation

Prosty system rezerwacji lotów: operacje CRUD dla lotów, pasażerów i rezerwacji.

## Technologie

- Java 21
- Spring Boot 4 (Web MVC, Data JPA, Validation, Mail)
- H2 (baza danych w pamięci)
- Lombok
- JUnit 5 + AssertJ

## Uruchomienie

Wymagana jest Java 21 lub nowsza. Maven nie musi być zainstalowany, bo projekt zawiera Maven Wrapper (`mvnw`).

```bash
# uruchomienie aplikacji (port 8080)
./mvnw spring-boot:run

# uruchomienie testów
./mvnw test
```

Na Windowsie zamiast `./mvnw` użyj `mvnw.cmd`.

Baza H2 działa w pamięci, więc dane znikają po zatrzymaniu aplikacji.

## Model danych

```
Passenger 1 ──── * Reservation * ──── 1 Flight
```

| Encja | Pola |
|---|---|
| `Flight` | numer lotu, miejsce wylotu, miejsce przylotu, data i godzina wylotu, czas trwania (min), typ podróży (w jedną stronę / tam i z powrotem), liczba miejsc |
| `Passenger` | imię, nazwisko, email, numer telefonu |
| `Reservation` | numer rezerwacji, lot, pasażer, numer miejsca, czy wylot już się odbył (wyliczane) |

## Decyzje projektowe

### Rezerwacja

#### Osobny klucz techniczny (`id`) i numer rezerwacji (`reservationNumber`)

Rozważałem użycie numeru rezerwacji jako klucza głównego. Zdecydowałem się jednak na dwa osobne pola:

- `id` (`Long`, nadawany automatycznie przez bazę) służy tylko wewnątrz systemu, np. do relacji między tabelami,
- `reservationNumber` (np. `K7XQ2M`) to numer, który widzi klient w mailu i podaje przy obsłudze rezerwacji.

Powody:

1. **Bezpieczeństwo.** Klucz z autoinkrementacji to kolejne liczby 1, 2, 3… Gdyby był jednocześnie numerem rezerwacji, klient z rezerwacją nr 15 mógłby łatwo zgadnąć numer cudzej rezerwacji (14, 16). Losowy numer jest praktycznie nie do odgadnięcia.
2. **Elastyczność.** Format numeru rezerwacji to decyzja biznesowa i może się zmienić, np. dojdzie prefiks. Zmiana klucza głównego, na który wskazują inne tabele, jest kłopotliwa. Zmiana zwykłej kolumny jest prosta.
3. **Spring Data JPA.** Encja z ręcznie ustawionym `id` jest przy `save()` traktowana jako już istniejąca, więc wykonywany jest dodatkowy `SELECT` i scalenie (`merge`) zamiast zwykłego `INSERT`. Przy `@GeneratedValue` ten problem nie występuje.
4. **Wydajność.** Krótki `Long` jest wydajniejszy jako klucz i w indeksach niż tekst.

#### Jak generowany jest numer rezerwacji

- 6 losowych znaków z alfabetu bez znaków łatwych do pomylenia (`0`/`O`, `1`/`I`), żeby klient mógł go bez problemu przepisać lub podyktować przez telefon.
- Generowany przez `SecureRandom`, bo zwykły `Random` jest przewidywalny.
- Nadawany automatycznie przy pierwszym zapisie (`@PrePersist`), więc rezerwacja nigdy nie trafi do bazy bez numeru.
- Kolumna ma `unique = true` (baza nie dopuści duplikatu) oraz `updatable = false` (numer raz nadany się nie zmienia), a w kodzie nie ma do niego settera.
- 6 znaków z 32-znakowego alfabetu daje ponad miliard kombinacji, więc kolizja jest bardzo mało prawdopodobna. Gdyby jednak wystąpiła, zabezpiecza przed nią unikalny indeks.

#### Numer miejsca jest w rezerwacji, a nie w locie

Treść zadania wymienia „numer miejsca przypisanego do rezerwacji” wśród pól lotu. Jeden lot ma jednak wiele miejsc i wiele rezerwacji, więc jedno pole w locie mogłoby przechowywać tylko jedno miejsce. Dlatego:

- `Flight` przechowuje **liczbę miejsc** (`seatCount`),
- `Reservation` przechowuje **numer konkretnego miejsca** (`seatNumber`).

#### Ochrona przed podwójną rezerwacją miejsca

Zadanie wymaga sprawdzenia, czy wybrane miejsce nie zostało już zarezerwowane. Zabezpieczenie działa na dwóch poziomach:

1. **W kodzie**: przed zapisem serwis wywołuje `ReservationRepository.existsByFlightIdAndSeatNumber(...)`, żeby zwrócić użytkownikowi czytelny komunikat. *(Serwis jeszcze nie powstał.)*
2. **W bazie**: unikalny indeks na parze (`flight_id`, `seat_number`). Samo sprawdzenie w kodzie nie wystarcza: dwie osoby rezerwujące to samo miejsce w tej samej chwili mogłyby obie przejść sprawdzenie, zanim któraś zapisze rezerwację. Indeks w bazie gwarantuje, że zapisze się tylko jedna.

#### Dane pasażera w rezerwacji (relacja zamiast kopii)

Zadanie wymienia w rezerwacji imię i nazwisko, email i telefon pasażera. Rezerwacja nie kopiuje tych danych, tylko wskazuje na pasażera (`@ManyToOne`). Dzięki temu:

- dane są w jednym miejscu: zmiana telefonu pasażera od razu obowiązuje we wszystkich jego rezerwacjach,
- nie ma ryzyka, że kopie w różnych rezerwacjach będą się różnić.

Te same dane i tak są dostępne przez rezerwację (`reservation.getPassenger()`).

Analogicznie numer lotu jest dostępny przez relację z lotem. Kolumna nazywa się `flight_id`, bo przechowuje identyfikator lotu, a nie jego numer.

#### „Czy wylot już się odbył” jest wyliczane, a nie przechowywane

Metoda `isFlightDeparted()` porównuje datę wylotu z bieżącą datą. Przechowywanie tej informacji w bazie wymagałoby ręcznego lub cyklicznego aktualizowania flagi, która mogłaby być nieaktualna. Wartość wyliczana jest zawsze poprawna.

#### Leniwe ładowanie relacji

Relacje z lotem i pasażerem mają `fetch = FetchType.LAZY`, więc powiązane obiekty są pobierane z bazy dopiero przy pierwszym użyciu, a nie przy każdym odczycie rezerwacji.

### Lot

- **Data i godzina wylotu (`departureTime`)**: tego pola nie ma na liście w zadaniu, ale jest potrzebne do maila z datą wylotu i do sprawdzenia, czy wylot już się odbył.
- **Numer lotu jako `String`**: prawdziwe numery lotów zawierają litery (`LO123`, `FR1234`). Format jest walidowany i unikalny.
- **Czas trwania w minutach (`durationMinutes`)**: jednostka jest zawarta w nazwie pola, żeby nie było wątpliwości.
- **Typ podróży jako enum `TripType` (`ONE_WAY`, `ROUND_TRIP`)**: czytelniejszy niż `boolean` i łatwy do rozszerzenia, np. o podróż wieloodcinkową.

### Pasażer

- Walidacja danych: imię i nazwisko niepuste, poprawny format emaila, telefon jako opcjonalny `+` i 9–15 cyfr.

### Encje i Lombok

Encje używają `@Getter`, `@Setter` i `@NoArgsConstructor` zamiast `@Data`. `@Data` generuje `equals`, `hashCode` i `toString` na podstawie wszystkich pól, łącznie z relacjami. W encjach JPA może to prowadzić do niepotrzebnego ładowania danych z bazy, nieskończonej rekurencji w `toString` przy relacjach dwukierunkowych oraz błędów w kolekcjach typu `Set`.
