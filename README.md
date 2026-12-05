# Minimal

Czarno-biały launcher na Androida: mniej kolorów, mniej bodźców, mniej odruchowego scrollowania.

*A black-and-white Android launcher. The UI is in Polish.*

**[Strona projektu](https://drymek.github.io/minimal/) · [Pobierz APK](https://github.com/drymek/minimal/releases/latest/download/minimal.apk)**

| Ekran główny | Wszystkie aplikacje | Muzyka | Użycie | Hamulec |
|---|---|---|---|---|
| ![](docs/screenshots/home.png) | ![](docs/screenshots/drawer.png) | ![](docs/screenshots/music.png) | ![](docs/screenshots/usage.png) | ![](docs/screenshots/brake.png) |

## Funkcje

- **Monochromatyczne ikony.** Biały glif na ciemnym kafelku z warstwy „ikon motywu” Androida 13+; pozostałe ikony są odbarwiane.
- **Ekran główny z dowolnym układem.** Przytrzymaj i przeciągnij ikonę w dowolną komórkę siatki — z widocznymi miejscami docelowymi.
- **Wszystkie aplikacje A–Z.** Wyszukiwarka ignorująca polskie znaki i pasek liter do przeciągania palcem.
- **Ukrywanie aplikacji** z listy i wyszukiwarki.
- **Sterowanie muzyką.** Osobny odtwarzacz dla każdej wybranej aplikacji (Spotify, podcasty, audiobooki…), we własnej kolejności.
- **Użycie.** Czas na ekranie i czas działania w tle dla każdej aplikacji — dziś albo z 7 dni.
- **Hamulec.** Wybrane aplikacje otwierają się dopiero po 5 sekundach, z informacją, ile już dziś w nich spędzono.
- **Gesty.** Ruch w dół wysuwa powiadomienia, podwójne stuknięcie blokuje ekran.
- **Profil służbowy** — aplikacje z teczką są na liście jak pozostałe.
- **Bez internetu.** Aplikacja nie ma uprawnienia do sieci; nic nie wysyła.

## Instalacja

1. Pobierz [najnowszy APK](https://github.com/drymek/minimal/releases/latest) i zainstaluj (Android poprosi o zgodę na instalację z przeglądarki).
2. Otwórz ikonę **Minimal** i zgódź się na ustawienie go jako aplikacji ekranu głównego.

Wymaga Androida 10 lub nowszego.

### Uprawnienia, o które poprosi

| Funkcja | Uprawnienie | Gdzie włączyć |
|---|---|---|
| Sterowanie muzyką | Dostęp do powiadomień | ekran Muzyka → „Przyznaj dostęp” |
| Ekran Użycie, hamulec | Dostęp do danych o użyciu | ekran Użycie → „Przyznaj dostęp” |
| Blokada podwójnym stuknięciem | Ułatwienia dostępu („Minimal – gesty”) | pokaże się przy pierwszym podwójnym stuknięciu |

Na Androidzie 13+ przełączniki dla aplikacji spoza sklepu bywają wyszarzone: *Informacje o aplikacji → ⋮ → „Zezwól na ustawienia z ograniczeniami”*.

## Budowanie

```sh
./gradlew testDebugUnitTest assembleDebug      # testy + APK debug
./gradlew recordRoborazziDebug                 # odśwież screenshoty w docs/screenshots
```

Wymaga JDK 17 i Android SDK (platforma 35). Screenshoty renderują prawdziwe ekrany z fikcyjnymi danymi (`app/src/test/.../screenshots`).

Release: wypchnij tag `vX.Y.Z` — GitHub Actions zbuduje, podpisze i opublikuje APK.

Architektura i decyzje projektowe: [DESIGN.md](DESIGN.md).

## Licencja

[MIT](LICENSE)
