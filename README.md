# CHRUP! v2.3

Kompletna, w 100% offline aplikacja Android do szybkiego logowania zjedzonych chipsów i przeglądania statystyk.

## Zmiany w v2.3 (poprawki kompilacji v2.2 + 18 smaków .webp)
- `Grafiki`: 18 wbudowanych grafik smaków w formacie `.webp` (`res/drawable/flavor_*.webp`) z pełnym mapowaniem w `IconRegistry.kt` (w tym alias wsteczny `res_cebulka` → `flavor_zielona_cebulka`, brak odwołania do usuniętego `flavor_cebulka`)
- `Baza danych (Room v2)`: dodana brakująca migracja `MIGRATION_1_2` w `ChrupDatabase.kt` — zachowuje wszystkie historyczne wpisy, przemapowuje stare klucze (`res_cebulka` → `res_zielona_cebulka`, `Ser-cebula` `res_ser` → `res_ser_cebula`), aktualizuje domyślne kolory niezmienionych smaków i dogrywa brakujące z 18 domyślnych smaków
- `Statystyki`: naprawione odwołania w `StatsCalculator.kt` (`allFlavors`, `allBrands`, `effectiveGrams`, `packsCount`, `entriesByFlavor`, `entriesByBrand`), usunięty martwy blok `_unused_brand_marker`, udział procentowy liczony metodą największej reszty (`largestRemainderShares`) oraz poprawione zaokrąglenie `roundToInt()` w `formatPercent` (eliminacja błędu float32 dla 53% i 59%)
- `UI / Paczka chipsów`: naprawione `tokens.surfaceCard` → `tokens.surface` w `ChipBagCanvas.kt` (oraz linie podziału między warstwami smaków); na ekranie przeglądu w `StatsScreen.kt` przywrócono `ChipBagChart` obok klikalnej legendy pigułek `NeoPill` (bez duplikatu legendy i błędu brakującego importu `HybridChipBagCard`)
- Wersja APK: `versionCode = 4`, `versionName = "2.3"` (aktualizacja nad v2.1 zachowuje bazę `chrup.db`)

## Budowa APK przez GitHub Actions
1. Jeśli aktualizujesz istniejące repozytorium z v2.1, **usuń stare pliki `.jpg`** z `app/src/main/res/drawable/`, aby uniknąć błędu `Duplicate resources` (np. `flavor_papryka.jpg` i `flavor_papryka.webp`).
2. Wrzuć **zawartość** tej paczki do głównego katalogu repozytorium GitHub (pamiętaj o ukrytym folderze `.github/`).
3. Wejdź w **Actions** → uruchom **Build CHRUP APK**.
4. Pobierz artefakt **chrup-debug-apk** i zainstaluj `app-debug.apk`.
