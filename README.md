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

Numer nadaje `ReservationService` przy tworzeniu rezerwacji, korzystając z klasy `ReservationNumberGenerator`:

- 6 losowych znaków z alfabetu bez znaków łatwych do pomylenia (`0`/`O`, `1`/`I`), żeby klient mógł numer bez problemu przepisać lub podyktować przez telefon,
- `SecureRandom` zamiast zwykłego `Random`, który jest przewidywalny,
- 6 znaków z 32-znakowego alfabetu daje ponad miliard kombinacji.

**Unikalność** zapewniają dwa poziomy:
1. Serwis po wylosowaniu numeru sprawdza w bazie (`existsByReservationNumber`), czy nie jest zajęty, i w razie kolizji losuje ponownie (maksymalnie 5 prób, żeby błąd w generatorze nie skończył się nieskończoną pętlą).
2. Kolumna ma unikalny indeks, który chroni przed sytuacją, gdy dwie rezerwacje w tej samej chwili wylosują ten sam numer.

**Niezmienność:** numer nadaje się metodą `assignReservationNumber()`, która rzuca wyjątek przy próbie ponownego nadania. Encja nie ma do niego settera, a kolumna ma `updatable = false`.

#### Dlaczego generator jest w osobnej klasie, a nie w encji

Pierwsza wersja generowała numer w samej encji, w metodzie z `@PrePersist` (wywoływanej przez Hibernate tuż przed zapisem). Przeniosłem to do osobnej klasy `ReservationNumberGenerator`, wstrzykiwanej do `ReservationService`, bo:

1. **Unikalność można sprawdzić w bazie.** W metodzie `@PrePersist` nie wolno wykonywać zapytań do bazy (zabrania tego specyfikacja JPA), więc nie dało się sprawdzić, czy numer jest wolny. Serwis może to zrobić.
2. **Testowalność.** W testach `ReservationService` generator jest zastępowany atrapą (mockiem) zwracającą znany numer, np. `"ABC234"`. Dzięki temu da się przetestować np. ponowne losowanie po kolizji, co przy losowym numerze w encji byłoby niemożliwe.
3. **Logika jest widoczna.** Czytając `ReservationService.create()`, od razu widać, skąd bierze się numer. Przy `@PrePersist` działo się to „magicznie” w encji.
4. **Encja odpowiada za dane, serwis za logikę biznesową.** Generowanie numeru to reguła biznesowa.

#### Dlaczego bez interfejsu

Rozważałem interfejs `ReservationNumberGenerator` z implementacją `RandomReservationNumberGenerator`, żeby format numeru można było wymienić bez zmian w serwisie (zasada odwracania zależności, „D” w SOLID). Zrezygnowałem z niego, bo:

- istnieje tylko jedna implementacja, a interfejs „na zapas” to dodatkowy kod bez realnej korzyści (zasada YAGNI, *You Aren't Gonna Need It*),
- do testów interfejs nie jest potrzebny, bo Mockito potrafi podmienić zwykłą klasę.

Gdyby pojawiła się potrzeba drugiego formatu numeru, wyodrębnienie interfejsu jest prostą zmianą.

#### Walidacja przy tworzeniu rezerwacji

`ReservationService.create()` przed zapisem sprawdza kolejno:

| Warunek | Wyjątek |
|---|---|
| lot już się odbył | `FlightAlreadyDepartedException` |
| numer miejsca spoza zakresu 1…`seatCount` | `InvalidSeatNumberException` |
| miejsce jest już zarezerwowane | `SeatAlreadyTakenException` |

#### Ochrona przed podwójną rezerwacją miejsca

Zadanie wymaga sprawdzenia, czy wybrane miejsce nie zostało już zarezerwowane. Zabezpieczenie działa na dwóch poziomach:

1. **W kodzie**: `ReservationService.create()` przed zapisem sprawdza `existsByFlightIdAndSeatNumber(...)` i rzuca `SeatAlreadyTakenException` z czytelnym komunikatem.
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

- Walidacja danych: imię i nazwisko zaczynają się od litery i zawierają tylko litery, spacje, myślniki i apostrofy; poprawny format emaila; telefon jako opcjonalny `+` i 9–15 cyfr.

#### Pasażer a użytkownik: email może się powtarzać

W pełnym systemie rezerwacji rozdzieliłbym dwa pojęcia:

- **użytkownika (kupującego)**: osobę z kontem, która kupuje bilety i dostaje potwierdzenia,
- **pasażera**: osobę, która leci.

Jeden kupujący może kupić bilety dla kilku pasażerów, np. rodzic dla całej rodziny.

Zadanie definiuje tylko pasażera i nie obejmuje kont ani logowania, dlatego `Passenger` łączy obie role. Email pasażera jest traktowany jako **adres kontaktowy do spraw rezerwacji**, a nie identyfikator osoby, i **nie jest unikalny**: gdy jedna osoba kupuje bilety dla rodziny, wszyscy pasażerowie mogą mieć jej adres, a potwierdzenia trafią do kupującego.

### Encje i Lombok

Encje używają `@Getter`, `@Setter` i `@NoArgsConstructor` zamiast `@Data`. `@Data` generuje `equals`, `hashCode` i `toString` na podstawie wszystkich pól, łącznie z relacjami. W encjach JPA może to prowadzić do niepotrzebnego ładowania danych z bazy, nieskończonej rekurencji w `toString` przy relacjach dwukierunkowych oraz błędów w kolekcjach typu `Set`.
