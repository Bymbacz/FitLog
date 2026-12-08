# FitLogMD — Aplikacja do monitorowania sylwetki, diety i treningów (Android)

## Temat i opis merytoryczny
Aplikacja mobilna na system Android wspierająca codzienne monitorowanie treningów, diety, nawyków oraz postępów sylwetkowych z możliwością błyskawicznego eksportu wszystkich zebranych danych do formatu **Markdown** (np. do własnych notatek, archiwizacji lub przesłania podsumowania do dietetyka/trenera).

Główne założenia użytkowe:
- **Rejestracja i import aktywności:** katalog 10 dyscyplin (m.in. siłownia, basen, ścianka wspinaczkowa, bieganie, łyżwy, narty, rower, góry) z ulubionymi i presetami sesji, **kreator planów siłowych** oraz pełnoekranowy **tryb aktywnego treningu krok po kroku** ze stoperem przerw i podglądem poprzednich wyników.
- **Moduł żywieniowy i skaner kodów:** zapis posiłków w 4 blokach z edytowalną godziną, pełnoekranowa wyszukiwarka z kategoriami, lokalna polska baza produktów bazowych, wyszukiwanie online w **Open Food Facts PL** oraz **skaner kodów kreskowych** (CameraX + ML Kit).
- **Interaktywne statystyki i analityka 1RM/PR:** animowane wykresy masy ciała, obwodów, częstotliwości, spalonych kalorii i progresu, rozwijany filtr wielu dyscyplin oraz moduł analityki siłowej wyliczający szacowane **1RM (wzór Epleya)** i rekordy życiowe (**PR**).
- **Nawyki i inteligentna sesja zdjęciowa (Timelapse):** śledzenie nawodnienia i suplementacji, prywatny magazyn zdjęć (WebP) lub podpinanie zdjęć z galerii bez dublowania plików, prowadzona sesja `Przód → Bok → Tył` z **Ghost Overlay**, automatycznym dopasowaniem pozy (**ML Kit Pose Detection**) i wyzwalaniem gestem lub głosem, suwak „Przed / Po”, odtwarzacz timelapse oraz **eksport wideo do MP4**.
- **Personalizacja, integracje i bezpieczeństwo danych:** 4 motywy kolorystyczne (Dark / AMOLED / Ocean / Light), własne cele dzienne, integracja z **Android Health Connect** (kroki i treningi z Suunto, waga z VitaFit), cykliczne powiadomienia (**WorkManager**), eksport raportu **Markdown** jednym kliknięciem oraz pełna kopia zapasowa i przywracanie bazy (**JSON**).

---

## Stos technologiczny i architektura

| Warstwa | Technologia |
|---|---|
| **Język i UI** | Kotlin, Jetpack Compose, Material 3 (4 motywy: Dark / AMOLED / Ocean / Light), lokalizacja `strings.xml` (PL/EN) |
| **Architektura** | MVVM + Repository Pattern, ręczne DI (`AppContainer`), Kotlin Coroutines & StateFlow |
| **Lokalna baza danych i ustawienia** | Room v7 (SQLite z indeksami i KSP) + Jetpack DataStore Preferences — pełne działanie offline |
| **Wykresy i analityka** | Autorskie animowane wykresy liniowe i słupkowe na natywnym Jetpack Compose `Canvas` |
| **Aparat, AI i wideo** | CameraX + Google ML Kit (Pose Detection, Barcode Scanning), Coil, natywny koder `MediaCodec` + `MediaMuxer` (eksport MP4) |
| **API zewnętrzne** | Open Food Facts (Search-a-licious + API v2) — zapytania online na żądanie bez zaśmiecania pamięci urządzenia |
| **Integracje i tło** | Android Health Connect (Suunto + VitaFit), WorkManager, Android SpeechRecognizer, Storage Access Framework (backup JSON) |

---

## Zakres projektu: MUST HAVE vs NICE TO HAVE

| Priorytet | Funkcjonalność | Status |
|---|---|---|
| **MUST** | Interfejs w trybie ciemnym (z opcją motywów i trybu jasnego) oraz 4 głównymi ekranami (Dziś, Trening, Dieta, Progres) | Zrobione |
| **MUST** | Lokalna baza danych Room (SQLite) dla treningów, posiłków, nawyków, pomiarów, planów siłowych i zdjęć | Zrobione |
| **MUST** | Ekran główny (Dziś): bilans kalorii i makroskładników, szybki licznik wody (+250 / +500 ml), kroki oraz checklista suplementów | Zrobione |
| **MUST** | Moduł diety: bloki posiłków z edytowalną godziną, wyszukiwarka z kategoriami oraz własna baza zapisanych posiłków | Zrobione |
| **MUST** | Rejestr treningów siłowych (serie, powtórzenia, ciężar, objętość, podpowiedź poprzedniego wyniku) oraz basenu (dystans, długości, tempo) | Zrobione |
| **MUST** | Pomiary wagi i obwodów ciała + dynamiczne wykresy progresu z filtrowaniem i płynnym przełączaniem | Zrobione |
| **MUST** | Zdjęcia sylwetki (prywatny magazyn WebP / linkowanie z galerii) + porównanie „Przed / Po” i odtwarzacz timelapse | Zrobione |
| **MUST** | Kompletny eksport do Markdown (Dziś / 7 dni / 30 dni) — kopiowanie 1 kliknięciem do schowka i udostępnianie pliku `.md` | Zrobione |
| **NICE** | Integracja z **Health Connect** — import sesji treningowych i kroków z zegarka Suunto oraz wagi z VitaFit (z deduplikacją) | Zrobione |
| **NICE** | Powiadomienia cykliczne (**WorkManager**): przypomnienia o podsumowaniu tygodnia, miesiąca i nawykach | Zrobione |
| **NICE** | Inteligentna sesja zdjęciowa: Ghost Overlay + dopasowanie pozy (**ML Kit Pose**) + wyzwalanie gestem/głosem + **eksport MP4** | Zrobione |
| **NICE** | Wyszukiwanie produktów w **Open Food Facts PL** + **skaner kodów kreskowych** + polska baza starterowa offline | Zrobione |
| **NICE** | Zaawansowana analityka siłowa (szacowane **1RM**, rekordy **PR**) + plany siłowe i **tryb aktywnego treningu** | Zrobione |
| **NICE** | Pełna kopia zapasowa i przywracanie lokalnej bazy danych (**JSON**) + edycja wpisów i wybór daty wstecznej | Zrobione |
| **NICE** | Rozbudowa UI/UX: Dieta 2.0 (wartości na 100g, producent, miary domowe), elastyczne napoje z kaloriami, auto-sync Health Connect, własne godziny powiadomień, Streak & Heatmapa, karta podsumowania miesiąca PNG | Planowane |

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

### Tydzień 3 (Środa — Domknięcie MVP, Treningi 2.0, AI Kamera, Integracje i Backup)
- **UI i Ustawienia (DataStore):** wdrożono ekran Ustawień (4 motywy kolorystyczne, edycja celów dziennych), klikalny kalendarz z przyciskiem „Dzisiaj”, odchudzony dolny pasek nawigacji oraz poprawki układu na kompaktowych ekranach (Samsung S24).
- **Eksport Markdown i Dieta PL:** dodano generator raportów `.md` (schowek + `FileProvider`), pełnoekranową wyszukiwarkę posiłków z przypisaniem do kategorii, polską bazę starterową, integrację z **Open Food Facts PL** (Search-a-licious + API v2) oraz **skaner kodów kreskowych** (ML Kit).
- **Moduł Sylwetki i MP4:** wdrożono 3 zakładki na ekranie Progres, kompresję zdjęć WebP (1920 px) i bezduplikatowe podpinanie zdjęć z galerii, prowadzoną sesję zdjęciową (`Przód / Bok / Tył`) z **Ghost Overlay**, **ML Kit Pose Matching** (z poprawką lustrzanego odbicia przedniej kamery), wyzwalaczem gestem i głosem, suwak „Przed / Po”, odtwarzacz timelapse oraz natywny **eksport wideo MP4** (`MediaCodec` + `MediaMuxer`).
- **Treningi 2.0 i Analityka 1RM/PR:** rozszerzono katalog do 10 dyscyplin (z ulubionymi, presetami i rozwijanym filtrem wielokrotnego wyboru), dodano polską bazę ćwiczeń, kreator planów siłowych, **tryb aktywnego treningu krok po kroku** ze stoperem przerw oraz kartę progresu **1RM i PR**.
- **Health Connect, WorkManager i Backup:** podpięto import kroków/treningów (Suunto) i wagi (VitaFit) z deduplikacją po `externalId`, dodano cykliczne powiadomienia w tle, edycję zapisanych wpisów z datą wsteczną oraz eksport/import całej bazy do pliku **JSON** (Room v7).

### Kolejny etap (Plan — Pakiety usprawnień UX i analityki)
- **Pakiet 1:** poprawa płynności przejść między ekranami, naprawienie ujemnej osi Y i uciętych etykiet wykresów, rozwijany selektor zakresu czasu (`7d / 30d / 90d / 6M / Rok / Całość`), realistyczna delta i 7-dniowy trend wagi.
- **Pakiet 2:** elastyczne nawodnienie (dowolna objętość, kawa/herbata z kaloriami), ręczna edycja kroków, auto-synchronizacja Health Connect oraz wybór własnych godzin powiadomień (w tym koniec miesiąca kalendarzowego).
- **Pakiety 3–5:** Dieta 2.0 (wartości na 100g/ml, producent, miary domowe, kopiowanie z wczoraj), personalizowane PR i wykresy per dyscyplina (wspinaczka, kalistenika, basen), system motywacji (**Streak & Heatmapa**), karta podsumowania miesiąca PNG oraz szlify wydaniowe.

---

## Uruchomienie projektu
1. Sklonuj repozytorium i otwórz w **Android Studio** (wersja wspierająca Kotlin DSL / Compose).
2. Zsynchronizuj zależności Gradle (`Sync Project with Gradle Files`).
3. Uruchom konfigurację `app` na fizycznym urządzeniu (zalecane dla aparatu CameraX i Health Connect) lub emulatorze z systemem **Android 8.0 (API 26)** lub nowszym.