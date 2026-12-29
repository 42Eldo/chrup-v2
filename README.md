# CHRUP! v2.1

Kompletna, w 100% offline aplikacja Android do szybkiego logowania zjedzonych chipsów i przeglądania statystyk (baza: v2.0).

## Zmiany w v2.1 (na bazie v2.0)
- `Dodaj`: usunięte białe kółka z licznikami na kafelkach smaków
- `Dodaj`: kafelki marek z grafiką bez dolnego podpisu — logo wypełnia cały kafelek (wyjątek: `Bez marki`, gdzie zostaje podpis dla czytelności)
- `Dodaj`: po wyborze marki (krok 3) aplikacja automatycznie przenosi do **Statystyk** i zeruje ścieżkę dodawania
- `Nawigacja`: obsługa systemowego przycisku **wstecz** na krokach dodawania (3→2→1) oraz we wszystkich podekranach **Statystyk** (ze stosem powrotu)
- `Statystyki`: edycja **daty i godziny** historycznych wpisów (ikona ołówka → DatePicker + TimePicker 24h)
- `Statystyki` / `Ustawienia`: przełącznik przeliczania wag ≥ 1000 g na `kg` (zaokrąglenie do 1 miejsca po przecinku, np. `1,2 kg`)
- Wersja APK: `versionCode = 3`, `versionName = "2.1"` (aktualizacja nad v2.0 zachowuje bazę `chrup.db`)

## Budowa APK przez GitHub Actions
1. Wrzuć **zawartość** tej paczki do głównego katalogu repozytorium GitHub (pamiętaj o ukrytym folderze `.github/`).
2. Wejdź w **Actions** → uruchom **Build CHRUP APK**.
3. Pobierz artefakt **chrup-debug-apk** i zainstaluj `app-debug.apk`.
