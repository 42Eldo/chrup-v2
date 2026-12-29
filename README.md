# CHRUP! v2.0

Kompletna, w 100% offline aplikacja Android do szybkiego logowania zjedzonych chipsów i przeglądania statystyk.

## Co znajduje się w paczce
- `gradle.properties`, `build.gradle.kts`, `settings.gradle.kts` i workflow GitHub Actions (`.github/workflows/build-apk.yml`)
- Zdjęcia 9 smaków w `app/src/main/res/drawable/` (8 startowych + Ketchup gotowy jako preset w modalu dodawania)
- Logotypy 7 marek (`Lay's`, `Crunchips`, `Wiejskie Ziemniaczki`, `Przysnacki`, `Top Chips`, `Big Snack`, `Bez marki`)
- Ikona aplikacji (`ic_launcher` + `ic_launcher_round`) we wszystkich rozdzielczościach
- Pełny ekran dodawania (3 kroki + suwak ½ + udostępnianie obrazków z Google Grafiki)
- Interaktywny ekran **Statystyki** (filtr okresu, paczka chipsów z przełącznikiem `g / szt.`, klikalne kafelki Bento i 7 pod-ekranów szczegółowych, w tym historia z edycją/usuwaniem i heatmapa 12 tygodni)
- Pełny ekran **Ustawienia** (zarządzanie smakami/gramaturami/markami, eksport CSV/JSON + Share Sheet, import JSON, 3 warianty motywu, czyszczenie i reset)

## Budowa APK przez GitHub Actions
1. Wrzuć **zawartość** tego folderu do głównego katalogu repozytorium GitHub (pamiętaj o ukrytym folderze `.github/`).
2. Wejdź w zakładkę **Actions** → uruchom **Build CHRUP APK** (lub poczekaj na automatyczny build po pushu).
3. Pobierz artefakt **chrup-debug-apk** i zainstaluj plik `app-debug.apk` na telefonie.

Instalacja v2.0 nad starszą wersją v1.0 zachowuje istniejącą bazę wpisów `chrup.db`.
