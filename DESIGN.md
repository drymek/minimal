# Minimal Launcher — szkic architektury

Status: szkic, przed implementacją. Zmiany akceptowane przez właściciela zapisujemy w sekcji "Dziennik zmian".

## Zakres

1. **Home** — siatka ikon (8 kolumn jak na screenie), ikony w skali szarości.
2. **Drawer** (swipe →) — pole wyszukiwania + lista aplikacji A–Z + pasek liter do przeciągania (fast scroll).
3. **Muzyka** (kolejny swipe →) — osobna karta playera dla każdej aplikacji z listy dozwolonych.
4. **Ustawienia** — wybór aplikacji, które mogą pojawiać się na ekranie muzyki (+ zawartość home).

## Stos

Kotlin, Jetpack Compose (Material3, ale styl monochromatyczny), jedna Activity, `HorizontalPager` z 3 stronami, DataStore (Preferences), minSdk 29, targetSdk 35. Bez DI-frameworka — ręczne obiekty w `Application`.

## Systemy Androida, których to dotyka

| Potrzeba | API | Uwagi |
|---|---|---|
| Bycie launcherem | `intent-filter` MAIN + HOME + DEFAULT, `launchMode=singleTask` | Przycisk Home wraca na stronę 0. |
| Lista aplikacji (w tym profil służbowy — teczki na screenie) | `LauncherApps.getActivityList(null, user)` dla każdego `UserManager.userProfiles` | Unika `QUERY_ALL_PACKAGES`, ale wymaga `<queries>` z intencją MAIN/LAUNCHER — inaczej Android 11+ zwraca tylko aplikacje systemowe. |
| Zmiany pakietów | `LauncherApps.Callback` | Jedno źródło odświeżania. |
| Uruchomienie | `LauncherApps.startMainActivity(component, user, ...)` | Działa też dla profilu służbowego. |
| Czarno-białe ikony | `ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })` przy rysowaniu | Filtr w czasie rysowania, nie przetwarzamy bitmap. |
| Sesje multimediów | `MediaSessionManager.getActiveSessions(listenerComponent)` + `OnActiveSessionsChangedListener` | Wymaga dostępu do powiadomień → pusty `NotificationListenerService` jako "klucz". |
| Kandydaci do listy muzyki | `queryIntentServices("android.media.browse.MediaBrowserService")` ∪ pakiety widziane w aktywnych sesjach | Spotify, YT Music, Pocket Casts itd. deklarują ten serwis. |

## Rozważone kształty

**A. Repozytoria w `Application` + jeden `StateFlow` na źródło prawdy (wybrany).**
`AppRepository` jest właścicielem listy aplikacji, `MediaRepository` — sesji, `SettingsStore` — preferencji. Strony UI tylko łączą przepływy (`combine`) i wywołują akcje. Każdy stan ma jednego właściciela.

**B. `NotificationListenerService` jako właściciel stanu muzyki, pushujący do singletona.**
Odrzucony: cykl życia serwisu kontroluje system (bywa odłączany), stan dublowałby się między serwisem a UI, a `MediaSessionManager` z listenerem działa z procesu aplikacji, gdy tylko dostęp jest przyznany. Serwis zostaje pusty — tylko jako token uprawnienia.

## Typy

```kotlin
// Tożsamość aplikacji: komponent + profil. Pakiet sam nie wystarcza (ta sama apka w profilu prywatnym i służbowym).
data class AppKey(val component: ComponentName, val user: UserHandle)

data class AppEntry(
    val key: AppKey,
    val label: String,
    val sortKey: String,       // label znormalizowany: Collator(pl), bez diakrytyków dla indeksu liter
    val isWorkProfile: Boolean,
)

// Ikony ładowane leniwie, cache po AppKey; nie siedzą w AppEntry, żeby lista była tania do porównań.
interface IconCache { suspend fun icon(key: AppKey): ImageBitmap }

data class Settings(
    val homeApps: List<AppKey>,          // kolejność = kolejność w siatce
    val musicApps: List<String>,         // packageName w kolejności wyświetlania — sesja należy do pakietu
)

sealed interface PlayerState {
    val packageName: String
    data class Active(
        override val packageName: String,
        val title: String?, val artist: String?, val art: ImageBitmap?,
        val playback: Playback,          // Playing | Paused | Buffering | Stopped
        val positionMs: Long?, val durationMs: Long?,
        val actions: Set<Action>,        // z PlaybackState.actions — przycisk pokazujemy tylko gdy dostępny
    ) : PlayerState
    data class Idle(override val packageName: String) : PlayerState // dozwolona, brak sesji → karta "Otwórz"
}

enum class Action { PlayPause, Next, Previous, Seek }

sealed interface MediaAccess { data object Granted : MediaAccess; data object Missing : MediaAccess }
```

## Moduły / pliki

```
app/src/main/java/.../
  LauncherApp.kt              // Application: tworzy repozytoria
  MainActivity.kt             // HOME activity, pager, onNewIntent → strona 0
  apps/AppRepository.kt       // StateFlow<List<AppEntry>>, launch(key), LauncherApps.Callback
  apps/IconCache.kt           // LruCache<AppKey, ImageBitmap>
  media/MediaRepository.kt    // StateFlow<MediaAccess>, StateFlow<Map<String, MediaController>>, transport(pkg, Action)
  media/MediaKeyService.kt    // pusty NotificationListenerService
  settings/SettingsStore.kt   // DataStore → Flow<Settings>, edycje
  ui/HomePage.kt              // LazyVerticalGrid(8), long-press → menu: usuń z home / info
  ui/DrawerPage.kt            // TextField + LazyColumn z nagłówkami liter + AlphabetRail
  ui/AlphabetRail.kt          // pointerInput drag → litera → scrollToItem(indeks pierwszej pozycji)
  ui/MusicPage.kt             // karta na pakiet z Settings.musicApps
  ui/SettingsScreen.kt        // wybór aplikacji muzycznych + prośba o dostęp do powiadomień
  ui/GrayIcon.kt              // Image(colorFilter = grayscale)
```

## Kluczowe sygnatury

```kotlin
class AppRepository(context: Context, scope: CoroutineScope) {
    val apps: StateFlow<List<AppEntry>>           // posortowane Collatorem
    fun launch(key: AppKey, bounds: Rect?)
}

class MediaRepository(context: Context, scope: CoroutineScope) {
    val access: StateFlow<MediaAccess>
    val players: StateFlow<Map<String, PlayerState.Active>> // klucz: packageName
    fun send(packageName: String, action: Action, seekToMs: Long? = null)
    fun refreshAccess()                            // wołane w onResume (użytkownik mógł wrócić z ustawień)
}

// Czysta funkcja — testowalna bez Androida.
fun musicCards(allowed: Set<String>, players: Map<String, PlayerState.Active>): List<PlayerState>

// Czysta funkcja — filtr wyszukiwania + sekcje liter.
fun drawerModel(apps: List<AppEntry>, query: String): DrawerModel
data class DrawerModel(val rows: List<DrawerRow>, val letterIndex: Map<Char, Int>)
```

Pozycja odtwarzania: `PlaybackState.position` + `(elapsedRealtime − lastPositionUpdateTime) × speed`, liczone w UI co ~500 ms tylko gdy strona muzyki jest widoczna i stan = Playing.

## Decyzje (zaakceptowane przez właściciela, 2026-12-05)

1. Home = wybrane aplikacje: long-press w drawerze → "dodaj do home"; kolejność zmieniana na home. Pusty home pokazuje podpowiedź "przesuń →".
2. Dozwolona aplikacja bez aktywnej sesji → karta `Idle` z przyciskiem "Otwórz".
3. Toolchain: Homebrew (`openjdk@17`, `android-commandlinetools`), build z CLI (`./gradlew assembleDebug`).

## Dziennik zmian

- 2026-12-05 — właściciel rozstrzygnął otwarte decyzje 1–3 (patrz wyżej).
- 2026-12-05 — właściciel: kolejność na home zmieniana przeciąganiem. Long-press podnosi ikonę; ruch = przeciąganie, puszczenie bez ruchu = menu. `SettingsStore.moveOnHome` zastąpione `setHome(keys)`, zapis raz po puszczeniu.

## Odstępstwa w implementacji (czekają na akceptację właściciela)

- `AppEntry.sortKey` → `searchKey` (bez diakrytyków, lowercase) + `letter` + komparator `appOrder` ('#' najpierw, potem litera, potem Collator pl). Powód: sekcje liter muszą być ciągłe; sam Collator rozrzucał sekcję '#'.
- `IconCache` wchłonięty przez `AppRepository.icon(key)` — jedyny konsument i jedyne źródło unieważnień (callback pakietów).
- `PlayerState.Active` ma dodatkowo `positionUpdatedAt` i `speed`, a `positionNow()` ekstrapoluje pozycję — bez tego pasek postępu stałby w miejscu.
- `AppRepository.launchPackage(pkg)` — karty muzyki znają tylko pakiet.
- Siatka home: 8 kolumn, bez podpisów (jak na screenie) — stała `HOME_COLUMNS`.
- 2026-12-05 — błąd zgłoszony przez właściciela: drawer pokazywał tylko część aplikacji. Przyczyna: brak deklaracji widoczności pakietów; dodano `<queries>` MAIN/LAUNCHER.
- 2026-12-05 — przeciąganie nie działało na telefonie (zgłoszenie właściciela). Przyczyna: dwa detektory gestów na siatce ścigały się po long-pressie, a scroll siatki przechwytywał ruch. Teraz jeden detektor na kafelku (najgłębszy węzeł, konsumuje ruch po long-pressie), pozycje liczone z LayoutCoordinates. Zweryfikowane na Galaxy A36 przez adb: zmiana kolejności zapisuje się, ikona jest pod palcem, long-press bez ruchu otwiera menu.
- 2026-12-05 — właściciel: ikony w dowolnym miejscu siatki + placeholdery podczas przeciągania. Model home: lista → `Map<Int, AppKey>` (indeks komórki), upuszczenie na zajętą komórkę = zamiana, dodanie = pierwsza wolna komórka. Stary zapis migrowany (pozycja na liście → komórka). Siatka: zwykły layout zamiast LazyVerticalGrid. Zweryfikowane na telefonie przez adb.
- 2026-12-05 — właściciel: kolejność aplikacji muzycznych. `musicApps` Set → List (klucz `music_order`, stary zbiór migrowany). Zmiana kolejności uchwytem ≡ w „Edytuj”.
- 2026-12-05 — właściciel: 4. ekran „Użycie” (ikona, czas na ekranie, czas w tle; Dziś / 7 dni). Wymaga PACKAGE_USAGE_STATS (dostęp przyznaje użytkownik). Czasy liczone ze zdarzeń UsageEvents czystą funkcją `usageFrom` (testy), nie z dziennych agregatów. „W tle” = czas usługi pierwszoplanowej — pełny czas pracy w tle wymaga uprawnień systemowych (BatteryStats), niedostępny.
- 2026-12-05 — właściciel: monochromatyczne ikony (warstwa `AdaptiveIconDrawable.monochrome`, biały glif na kafelku #262626; fallback: odbarwiona ikona), hamulec (pakiety w `brakedApps`; wszystkie uruchomienia z UI przez `LocalLaunch`, ekran z 5-s odliczaniem i dzisiejszym czasem), gesty na home (ruch w dół → `StatusBarManager.expandNotificationsPanel` przez refleksję, fallback usługa dostępności; podwójne stuknięcie → `GLOBAL_ACTION_LOCK_SCREEN`, wymaga włączenia `GestureService`), ukrywanie aplikacji (`hiddenApps` po AppKey; znikają z listy i wyszukiwania, widok „Ukryte (N)”). Niezweryfikowane na telefonie — adb rozłączony.
- 2026-12-05 — właściciel: publiczne repo, strona (GitHub Pages) i release z GitHub Actions. UI zależy teraz od interfejsu `Launcher` (`AppsApi`, `MediaApi`, `SettingsApi`, `UsageApi`) zamiast `LauncherApp`, żeby screenshoty renderować prawdziwymi ekranami z fikcyjnymi danymi (Roborazzi + Robolectric, `FakeLauncher`) — bez danych z prawdziwego telefonu. Release podpisywany kluczem z sekretów CI; wersja z taga, versionCode = numer uruchomienia workflow.

