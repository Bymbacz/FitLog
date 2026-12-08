# FitLogMD — Aplikacja do monitorowania sylwetki, diety i treningów (Android)

## Temat i opis merytoryczny
Aplikacja mobilna na system Android wspierająca codzienne monitorowanie treningów, diety, nawyków oraz postępów sylwetkowych z możliwością błyskawicznego eksportu danych do formatu **Markdown**, generowania kart podsumowania miesiąca (**PNG**) oraz pełnej kopii zapasowej **JSON**.

Główne założenia użytkowe:
- **Ekran główny w układzie Bento Grid (Dziś):** bilans kalorii i makroskładników z gładkimi paskami postępu, 2-kolumnowe kafelki z pierścieniami kołowymi dla **płynów** (dowolna objętość, korekta/odejmowanie, presety napojów w tym kawa z mlekiem i izotonik doliczane jednocześnie do płynów i kalorii) oraz **kroków** (auto-sync + ręczna edycja), kompaktowa karta **treningu dnia**, checklista suplementów, dzienny streak nawyków oraz **Pull-to-Refresh** synchronizujący Health Connect.
- **Dieta 2.0 (100 g/ml, producent i miary domowe):** 4 bloki posiłków z edytowalną godziną, podsumowaniem kalorii i makro na każdy blok oraz szybkim kopiowaniem bloku **z wczoraj**. Dwie czyste bazy produktów: prywatna **Moja baza** offline (wartości na 100 g/ml lub gotowa porcja, wyszukiwanie po nazwie i producencie) oraz wyszukiwarka **Online PL** (Open Food Facts + skaner kodów kreskowych). Kalkulator porcji obsługuje miary domowe (opakowanie/szt., łyżeczka, łyżka, garść, kromka, szklanka), szybkie mnożniki (`0.5×–2×`) oraz automatyczne wliczanie napojów do dziennych płynów.
- **Treningi 2.0 i personalizowana analityka:** katalog 10 dyscyplin (z ulubionymi, presetami sesji i wielokrotnym filtrem ze stałym paskiem akcji), kreator planów siłowych i pełnoekranowy **tryb aktywnego treningu** ze stoperem przerw. Obsługa **polskiej skali boulderowej (1–10)** i linowej (`4a–8b`) na ściance wspinaczkowej, **tryb kalisteniczny** (wykres i PR powtórzeń dla ćwiczeń bez ciężaru), wyszukiwalny selektor ćwiczeń, szacowane **1RM (Epley)**, podział dyscyplin (%) oraz dedykowane rekordy PR pod każdy sport.
- **Sylwetka, AI Kamera, Streak & Heatmapa:** prywatny magazyn zdjęć WebP lub podpinanie zdjęć z galerii bez dublowania, prowadzona sesja `Przód → Bok → Tył` z **Ghost Overlay**, automatycznym dopasowaniem pozy (**ML Kit Pose Detection**) i wyzwalaniem gestem lub głosem, suwak „Przed / Po”, odtwarzacz timelapse i **eksport wideo MP4**. W Progresie dostępna jest 12-tygodniowa **Heatmapa aktywności** z podwójnym streakiem (dzienny nawyków + tygodniowy treningowy z edytowalnym celem), pełna skala czasu (`7d / 30d / 90d / 6M / Rok / Całość`), realistyczna delta wagi i 7-dniowa linia trendu.
- **Onboarding, udostępnianie i automatyzacja:** 4-slajdowe wprowadzenie z konfiguracją celów na start i podpowiedziami w pustych stanach, pełnoekranowy **kreator kart podsumowania miesiąca PNG** (Stories 9:16 i Post 4:5, 4 style tła, podgląd na żywo, opcjonalne zdjęcia Przed/Po, zapis do Galerii), automatyczna synchronizacja **Android Health Connect** (przy otwarciu apki i w tle co 6h), cykliczne powiadomienia z własnymi godzinami i końcem miesiąca kalendarzowego (**WorkManager**), eksport **Markdown** oraz backup/restore **JSON**.

---

## Stos technologiczny i architektura

| Warstwa | Technologia |
|---|---|
| **Język i UI** | Kotlin, Jetpack Compose, Material 3 (4 motywy: Dark / AMOLED / Ocean / Light), układ Bento Grid, lokalizacja `strings.xml` (PL/EN) |
| **Architektura** | MVVM + Repository Pattern, ręczne DI (`AppContainer`), Kotlin Coroutines & StateFlow |
| **Lokalna baza danych i ustawienia** | Room v9 (SQLite z indeksami i KSP) + Jetpack DataStore Preferences — pełne działanie offline |
| **Wykresy i grafika** | Autorskie animowane wykresy liniowe, słupkowe, pierścienie kołowe i generator kart PNG na natywnym `Canvas` |
| **Aparat, AI i wideo** | CameraX + Google ML Kit (Pose Detection + Play Services Barcode Scanning), Coil, natywny koder `MediaCodec` + `MediaMuxer` (MP4) |
| **API zewnętrzne** | Open Food Facts (Search-a-licious + API v2) — zapytania online na żądanie bez zaśmiecania pamięci urządzenia |
| **Integracje i tło** | Android Health Connect (auto-sync Suunto + VitaFit), WorkManager, Android SpeechRecognizer, MediaStore / FileProvider, SAF (backup JSON) |
| **Optymalizacja wydania** | Android Gradle Plugin R8 (`optimization`), filtr ABI `arm64-v8a` dla Release APK |

---

## Zakres projektu: MUST HAVE vs NICE TO HAVE

| Priorytet | Funkcjonalność | Status |
|---|---|---|
| **MUST** | Nowoczesny interfejs (4 motywy kolorystyczne, układ Bento Grid) z 4 głównymi ekranami (Dziś, Treningi, Dieta, Progres) | Zrobione |
| **MUST** | Lokalna baza danych Room v9 (SQLite) dla treningów, posiłków, nawyków, pomiarów, planów siłowych i zdjęć | Zrobione |
| **MUST** | Ekran główny (Dziś): bilans kalorii i makro, elastyczne płyny (kawa/herbata z kaloriami, korekta), kroki (auto + ręczne), trening dnia i suplementy | Zrobione |
| **MUST** | Moduł diety 2.0: wartości na 100 g/ml, producent, miary domowe, płyny, sumy makro w blokach, kopiowanie z wczoraj, Open Food Facts PL + skaner kodów | Zrobione |
| **MUST** | Rejestr treningów (10 dyscyplin, plany siłowe, aktywny trening ze stoperem, basen z tempem /100m, ścianka 1–10 / 4a–8b) | Zrobione |
| **MUST** | Pomiary wagi i obwodów + dynamiczne wykresy (zakresy do `Całość`, 7-dniowy trend wagi, personalizowane PR per dyscyplina, tryb kalisteniczny) | Zrobione |
| **MUST** | Zdjęcia sylwetki (prywatny magazyn WebP / linkowanie z galerii) + prowadzona sesja AI, suwak „Przed / Po” i odtwarzacz timelapse | Zrobione |
| **MUST** | Kompletny eksport do Markdown (Dziś / 7 dni / 30 dni) — kopiowanie 1 kliknięciem do schowka i udostępnianie pliku `.md` | Zrobione |
| **NICE** | Integracja z **Health Connect** — automatyczna synchronizacja w tle i przy starcie aplikacji (Suunto + VitaFit) + Pull-to-Refresh | Zrobione |
| **NICE** | Powiadomienia cykliczne (**WorkManager**) z własnymi godzinami, wyborem dnia tygodnia (Pn–Nd) oraz końcem miesiąca kalendarzowego | Zrobione |
| **NICE** | Inteligentna sesja zdjęciowa (Ghost Overlay + ML Kit Pose + gest/głos) oraz **eksport wideo MP4** | Zrobione |
| **NICE** | System motywacji: **podwójny Streak** (dzienny nawyków + tygodniowy treningowy) oraz **12-tygodniowa Heatmapa aktywności** | Zrobione |
| **NICE** | Pełnoekranowy kreator **kart podsumowania miesiąca PNG** (Instagram Stories 9:16 i Post 4:5, 4 style tła, zapis do Galerii) | Zrobione |
| **NICE** | **Onboarding** przy pierwszym uruchomieniu (4 slajdy + konfiguracja celów) oraz wskazówki w pustych stanach (Empty States) | Zrobione |
| **NICE** | Pełna kopia zapasowa i przywracanie bazy (**JSON**) oraz odchudzony Release APK (R8 + `arm64-v8a`) | Zrobione |
| **NICE** | Finalne szlify wydaniowe: interaktywny podgląd punktów na wykresach (tooltip), haptyka, własna ikona aplikacji oraz ciemny Splash Screen | Planowane |

---

## Dziennik aktualizacji (Cotygodniowe raporty — Środy)

### Tydzień 1 (Środa — Konfiguracja projektu)
- Utworzono repozytorium GitHub, doprecyzowano temat, architekturę i tabelę MUST / NICE.
- Skonfigurowano projekt Android (Kotlin, Jetpack Compose, Material 3, minSdk 26).
- Wdrożono bazowy motyw Dark Mode oraz szkielet dolnej nawigacji (Dziś, Trening, Dieta, Progres).

### Tydzień 2 (Środa — Baza danych Room oraz moduły Dziś, Dieta, Trening i Progres)
- Wdrożono warstwę danych Room (schemat v3, encje, DAO, repozytoria oraz `AppContainer`) i spójny system komponentów UI (`FitComponents`).
- Zbudowano ekrany **Dziś**, **Dieta**, **Trening** i **Progres** wraz z autorskim silnikiem wykresów na Compose `Canvas`.

### Tydzień 3 (Środa — Domknięcie MVP, Treningi 2.0, AI Kamera, Integracje i Backup)
- Dodano ekran Ustawień (DataStore, 4 motywy, cele), generator raportów **Markdown**, wyszukiwarkę **Open Food Facts PL** i skaner kodów kreskowych (ML Kit).
- Wdrożono moduł Sylwetki (CameraX + ML Kit Pose Matching, Ghost Overlay, wyzwalacz gestem/głosem, suwak Przed/Po, timelapse i eksport **MP4**).
- Rozbudowano Treningi (10 dyscyplin, plany siłowe, tryb aktywnego treningu ze stoperem, analityka 1RM/PR), podpięto **Health Connect**, **WorkManager** oraz backup **JSON** (Room v7).

### Tydzień 4 (Pakiety 1–4, Redesign UI/UX Bento Grid, Onboarding, Karty PNG i Release APK)
- **Płynność i Wykresy 2.0:** usunięto opóźnienia i skalowanie przejść w `NavHost`, naprawiono kolejność zamykania arkuszy w Diecie, wyeliminowano ujemną oś Y i ucięte etykiety słupków, dodano rozwijany selektor zakresu (`7d / 30d / 90d / 6M / Rok / Całość`), realistyczną deltę wagi (`w X dni`) oraz 7-dniową linię trendu.
- **Nawyki 2.0 i Automatyzacja:** dodano elastyczne płyny (dowolne `ml`, korekta/odejmowanie, kawa/izotoniki wliczane równolegle do kalorii), ręczną edycję kroków, automatyczną synchronizację **Health Connect** (ON_RESUME + WorkManager co 6h + Pull-to-Refresh) oraz własne godziny powiadomień (7 dni tygodnia w jednym rzędzie + ostatni dzień miesiąca kalendarzowego).
- **Dieta 2.0 (Room v8):** przebudowano szablony posiłków na model `100 g/ml` lub gotowa porcja, dodano nazwę producenta (z wyszukiwaniem po marce), kalkulator miar domowych (opakowanie, łyżeczka, łyżka, garść, kromka, szklanka + mnożniki), wliczanie płynów, podsumowanie makro na każdy blok, kopiowanie z wczoraj oraz uproszczenie źródeł do **Mojej bazy** i **Online PL**.
- **Treningi 2.0, Motywacja i Sylwetka (Room v9):** dodano polską skalę boulderową (`1–10`) i linową (`4a–8b`) dla ścianki, zastąpiono etykiety `T1–T5`/`O1–O6` prawdziwymi datami, wdrożono personalizowane PR per dyscyplina, tryb kalisteniczny i wyszukiwalny selektor ćwiczeń, **podwójny Streak** + **12-tygodniową Heatmapę**, naprawiono zapis póz w sesji zdjęciowej (cooldown i świeży stan kroku) oraz zachowanie zakładki Sylwetka po powrocie z aparatu.
- **Redesign UI/UX, Onboarding, Social Share i Optymalizacja:** ujednolicono nagłówki (`ScreenTopHeader`), zastąpiono paski M3 gładkim `SmoothProgressBar`, przebudowano ekran **Dziś** w układ **Bento Grid** z pierścieniami kołowymi i kartą *Trening dnia*, poprawiono filtr dyscyplin (stały pasek `Wszystkie / Zastosuj`), wdrożono **4-slajdowy Onboarding** + **Empty States**, dodano pełnoekranowy kreator **kart podsumowania miesiąca PNG** (9:16 i 4:5, 4 motywy, zapis do Galerii) oraz odchudzono Release APK (R8 + `arm64-v8a` + Play Services Barcode).

### Kolejny etap (Finisz przed wydaniem v1.0)
- Wdrożenie uwag z otwartych testów beta (paczka APK).
- Interaktywny podgląd punktów na wykresach (tooltip dotykowy) i subtelny Haptic Feedback.
- Własna ikona aplikacji oraz ciemny Splash Screen.

---

## Uruchomienie projektu
1. Sklonuj repozytorium i otwórz w **Android Studio** (wersja wspierająca Kotlin DSL / Compose / AGP 9+).
2. Zsynchronizuj zależności Gradle (`Sync Project with Gradle Files`).
3. Uruchom konfigurację `app` na fizycznym urządzeniu (zalecane dla aparatu CameraX i Health Connect) lub emulatorze z systemem **Android 8.0 (API 26)** lub nowszym.