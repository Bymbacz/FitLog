# FitLogMD — Aplikacja do monitorowania sylwetki, diety i treningów (Android)

## Temat i opis merytoryczny
Aplikacja mobilna na system Android wspierająca codzienne monitorowanie treningów, diety, nawyków oraz postępów sylwetkowych z możliwością błyskawicznego eksportu wszystkich zebranych danych do formatu **Markdown** (np. do własnych notatek, archiwizacji lub przesłania podsumowania do dietetyka/trenera).

Główne założenia użytkowe:
- **Rejestracja i import aktywności:** zapisywanie treningów siłowych (ćwiczenia, serie, powtórzenia, ciężar, podgląd wyniku z poprzedniej sesji) oraz pływackich/cardio (dystans, długość basenu, styl, automatyczne przeliczanie długości i tempa na 100 m, kalorie), a także możliwość importu sesji treningowych i dziennej aktywności z zegarka sportowego (Suunto).
- **Moduł żywieniowy:** zapis posiłków w blokach (Śniadanie, Obiad, Kolacja, Przekąski) z automatycznym znacznikiem godziny (z opcją ręcznej edycji) oraz lokalną bazą własnych posiłków do szybkiego dodawania.
- **Interaktywne statystyki i wykresy progresu:** animowane wykresy masy ciała, obwodów, częstotliwości treningów, spalonych kalorii i postępu wyników z możliwością filtrowania po rodzaju aktywności (Wszystkie, Siłownia, Basen), zakresie czasu (7d / 30d / 90d) oraz płynnego przełączania widoków.
- **Nawyki i dokumentacja wizualna (Timelapse):** śledzenie nawodnienia i suplementacji, bezpieczne przechowywanie zdjęć sylwetki w prywatnym magazynie aplikacji, porównanie „Przed / Po” oraz podsumowanie postępów w formie timelapse.
- **Eksport Markdown (1 kliknięcie):** generowanie kompletnego raportu (dieta, treningi, pomiary, statystyki) z wybranego zakresu dat do schowka lub pliku `.md`.

---

## Stos technologiczny i architektura

| Warstwa | Technologia |
|---|---|
| **Język i UI** | Kotlin, Jetpack Compose, Material 3 (Dark Mode First) |
| **Architektura** | MVVM + Repository Pattern, ręczne DI (`AppContainer`), Kotlin Coroutines & StateFlow |
| **Lokalna baza danych** | Room (SQLite) z KSP — pełne działanie offline |
| **Wykresy i analityka** | Autorskie animowane wykresy liniowe i słupkowe na natywnym Jetpack Compose `Canvas` |
| **Aparat i media** | CameraX + prywatny katalog aplikacji (`filesDir`) |
| **Integracje (zegarek / waga)** | Android Health Connect (import treningów i kroków z Suunto App oraz pomiarów z wagi VitaFit) |
| **Powiadomienia** | WorkManager (cykliczne raporty i przypomnienia) |

---

## Zakres projektu: MUST HAVE vs NICE TO HAVE

| Priorytet | Funkcjonalność | Status |
|---|---|---|
| **MUST** | Nowoczesny interfejs w trybie ciemnym (Dark Mode) z 4 głównymi ekranami (Dziś, Trening, Dieta, Progres) | Zrobione |
| **MUST** | Lokalna baza danych Room (SQLite) dla treningów, posiłków, nawyków i pomiarów ciała | Zrobione |
| **MUST** | Ekran główny (Dziś): bilans kalorii i makroskładników, szybki licznik wody (+250 / +500 ml) oraz checklista suplementów | Zrobione |
| **MUST** | Moduł diety: bloki posiłków z automatyczną godziną (edytowalną) + własna baza zapisanych posiłków | Zrobione |
| **MUST** | Rejestr treningów siłowych (serie, powtórzenia, ciężar, objętość, podpowiedź poprzedniego wyniku) oraz basenu (dystans, długości, tempo) | Zrobione |
| **MUST** | Pomiary wagi i obwodów ciała + dynamiczne wykresy progresu (częstotliwość, kalorie, waga, obwody) z filtrowaniem i płynnym przełączaniem | Zrobione |
| **MUST** | Zdjęcia sylwetki w prywatnym katalogu aplikacji + widok porównania „Przed / Po” i podgląd timelapse | Do zrobienia |
| **MUST** | Kompletny eksport do Markdown (dzień / tydzień / miesiąc, wszystkie dane i podsumowania) — kopiowanie 1 kliknięciem do schowka i zapis `.md` | Do zrobienia |
| **NICE** | Integracja z **Health Connect** — automatyczny import sesji treningowych i kroków z zegarka sportowego (Suunto) oraz wagi (VitaFit) | Planowane |
| **NICE** | Powiadomienia cykliczne (WorkManager): przypomnienie o raporcie tygodniowym/miesięcznym i nawykach | Planowane |
| **NICE** | Eksport podsumowania timelapse (miesiąc / rok) do pliku wideo MP4 lub GIF | Planowane |
| **NICE** | Wyszukiwanie produktów w zewnętrznej bazie (Open Food Facts API) + skaner kodów kreskowych | Planowane |
| **NICE** | Zaawansowana analityka siłowa (szacowane 1RM, rekordy życiowe PR) | Planowane |
| **NICE** | Kopia zapasowa i przywracanie lokalnej bazy danych (JSON / `.db`) | Planowane |

---

## Dziennik aktualizacji (Cotygodniowe raporty — Środy)

### Tydzień 1 (Środa — Konfiguracja projektu)
- Utworzono repozytorium GitHub, doprecyzowano temat, architekturę i tabelę MUST / NICE.
- Skonfigurowano projekt Android (Kotlin, Jetpack Compose, Material 3, minSdk 26).
- Wdrożono bazowy motyw Dark Mode oraz szkielet dolnej nawigacji (Dziś, Trening, Dieta, Progres).

### Tydzień 2 (Środa — Baza danych Room oraz moduły Dziś, Dieta, Trening i Progres)
- Wdrożono warstwę danych Room (schemat v3, encje, DAO, repozytoria oraz `AppContainer`) i spójny system komponentów UI (`FitComponents`).
- Zbudowano ekran **Dziś**: przełącznik daty, podsumowanie kalorii i makroskładników, szybki licznik nawodnienia oraz interaktywną listę suplementów.
- Zbudowano moduł **Diety**: 4 bloki posiłków z automatycznym znacznikiem czasu (edytowalnym) i własną bazą szablonów posiłków.
- Zbudowano moduł **Treningów**: rejestracja siłowni (z automatycznym podglądem ostatniego wyniku danego ćwiczenia i objętością) oraz basenu (wyliczanie długości basenu i tempa na 100 m) wraz z filtrami aktywności.
- Zbudowano moduł **Progresu**: zapis pomiarów masy ciała i obwodów oraz autorski, animowany silnik wykresów na Compose `Canvas` (wykresy liniowe i słupkowe z filtrami czasu i aktywności oraz wskaźnikiem delty postępu).

### Tydzień 3 (Plan)
- Implementacja generatora raportów **Markdown** (wybór zakresu dat, kopiowanie do schowka jednym kliknięciem, eksport pliku `.md`).
- Implementacja modułu **zdjęć sylwetki** (CameraX, prywatny magazyn plików, porównanie „Przed / Po”, odtwarzacz timelapse).

---

## Uruchomienie projektu
1. Sklonuj repozytorium i otwórz w **Android Studio** (wersja wspierająca Kotlin DSL / Compose).
2. Zsynchronizuj zależności Gradle (`Sync Project with Gradle Files`).
3. Uruchom konfigurację `app` na emulatorze lub fizycznym urządzeniu z systemem **Android 8.0 (API 26)** lub nowszym.