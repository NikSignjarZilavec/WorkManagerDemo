# Android WorkManager

**WorkManager** je Googlova knjižnica iz zbirke Android Jetpack. Namenjena je opravilom v ozadju, ki se morajo zanesljivo izvesti, tudi če uporabnik zapre aplikacijo ali znova zažene napravo.

Repozitorij vsebuje predstavitev knjižnice in demonstracijsko aplikacijo, ki v ozadju prenese trenutno temperaturo v Mariboru.

| Veriga opravil | Brez interneta | Napaka |
|:---:|:---:|:---:|
| <img src="docs/chain.png" width="230" alt="Uspešna veriga opravil"> | <img src="docs/offline.png" width="230" alt="Opravilo čaka na internet"> | <img src="docs/error.png" width="230" alt="Izjema po dveh poskusih"> |

## Utemeljitev izbire

Knjižnica je bila izbrana zaradi potrebe v lastni aplikaciji DayTracker, ki mora dnevno obvestilo prikazati tudi, ko je zaprta. Pri študiju še ni bila obravnavana.

Običajna koda in korutine se izvajajo le, dokler teče proces aplikacije. WorkManager opravilo shrani v podatkovno bazo SQLite in ga preda sistemu, ki ga zažene, ko so izpolnjeni zahtevani pogoji.

## Prednosti in slabosti

| Prednosti | Slabosti |
|---|---|
| Opravilo se ohrani po zaprtju aplikacije in ponovnem zagonu naprave | Čas izvedbe ni natančen (za natančen čas je namenjen `AlarmManager`) |
| Podpora pogojem, kot so internetna povezava, polnjenje in stanje baterije | Najkrajši interval periodičnega opravila je 15 minut |
| Ponovni poskusi in veriženje opravil | Posamezno opravilo ima običajno na voljo največ 10 minut |
| Sprotno spremljanje stanja opravil | Po prisilni ustavitvi aplikacije se opravila do njenega naslednjega zagona ne izvajajo |

## Osnovni podatki

| | |
|---|---|
| **Licenca** | [Apache 2.0](https://www.apache.org/licenses/LICENSE-2.0) |
| **Uporabniki** | več kot 200.000 aplikacij, med najbolj priljubljenimi 86 % ([AppBrain](https://appbrain.com/stats/libraries/details/android.work/android-workmanager)) |
| **Vzdrževanje** | Google, zadnja stabilna različica [2.12.0](https://developer.android.com/jetpack/androidx/releases/work) (23. 9. 2026) |
| **Zadnja sprememba kode** | 21. 12. 2026 ([zgodovina](https://github.com/androidx/androidx/commits/androidx-main/work)) |
| **Razvijalci** | približno 2.150 za celoten repozitorij [AndroidX](https://github.com/androidx/androidx), katerega del je WorkManager |
| **Časovna zahtevnost** | dodajanje opravila obsega nekaj vpisov v indeksirano bazo, ocena je O(log n) za n shranjenih opravil; trajanje izvedbe je odvisno od opravila |
| **Prostorska zahtevnost** | O(n) za n opravil; velikost knjižnice (AAR) je 1,3 MB, baze v demonstracijski aplikaciji pa približno 0,5 MB |

*Podatki so bili preverjeni 27. 12. 2026.*

## Primeri uporabe

1. sinhronizacija podatkov s strežnikom
2. nalaganje slik, ko je na voljo Wi-Fi
3. varnostna kopija med polnjenjem
4. pošiljanje sporočil, napisanih brez povezave
5. redno čiščenje starih podatkov
6. dnevno obvestilo s povzetkom
7. pošiljanje dnevnikov napak in analitike

## Delovanje

**1. Opravilo** ([WeatherWorker.kt](app/src/main/java/com/example/workmanagerdemo/WeatherWorker.kt), poenostavljeno)

```kotlin
class WeatherWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = try {
        Result.success(workDataOf("temperature" to fetchTemperature()))
    } catch (e: IOException) {
        if (runAttemptCount < 1) Result.retry() else Result.failure()
    }
}
```

**2. Zahteva s pogojem in zagon** ([MainActivity.kt](app/src/main/java/com/example/workmanagerdemo/MainActivity.kt), poenostavljeno)

```kotlin
val request = OneTimeWorkRequestBuilder<WeatherWorker>()
    .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
    .setBackoffCriteria(BackoffPolicy.LINEAR, 10, TimeUnit.SECONDS)
    .build()

WorkManager.getInstance(context).enqueue(request)
```

**Stanja opravila:** `ENQUEUED` (čaka) → `RUNNING` (se izvaja) → `SUCCEEDED` (uspešno) / `FAILED` (neuspešno) / `CANCELLED` (preklicano). Drugo opravilo v verigi je do zaključka prvega v stanju `BLOCKED`.

## Navodila za uporabo

1. Klonirajte repozitorij, ga odprite v okolju Android Studio in zaženite aplikacijo (Android 7.0 ali novejši).

   ```
   git clone https://github.com/NikSignjarZilavec/WorkManagerDemo.git
   ```

2. Preizkusite posamezne funkcionalnosti:

| Gumb | Prikazana funkcionalnost |
|---|---|
| **1. Enkratno opravilo** | prenos temperature v ozadju |
| **2. Veriga opravil** | `WeatherWorker` preda temperaturo opravilu `AdviceWorker`, ta pripravi nasvet |
| **3. Napaka in ponovni poskus** | neveljaven naslov sproži izjemo, sledi ponovni poskus |
| **4. Periodično (15 min)** | opravilo, ki se samodejno ponavlja |
| **Prekliči vse** | preklic vseh opravil |

**Preizkus zanesljivosti:** vklopite način letala, pritisnite prvi gumb in zaprite aplikacijo. Nato izklopite način letala in aplikacijo po nekaj sekundah znova odprite. Opravilo se je medtem izvedlo v ozadju.

## Obravnava izjem

| Primer | Obravnava |
|---|---|
| Ni internetne povezave | ne velja za napako, opravilo počaka na povezavo |
| Napaka omrežja (`IOException`, npr. `UnknownHostException`) | `Result.retry()`, po drugem poskusu `Result.failure()` z opisom |
| Neujeta izjema v opravilu | aplikacija se ne sesuje, WorkManager opravilo označi kot `FAILED` |
| Neuspeh v verigi | naslednja opravila se ne izvedejo |

## Uporaba v lastnem projektu

V aplikaciji **DayTracker**, ki beleži obiskane kraje, WorkManager skrbi za **dnevni povzetek**. Ko je ta možnost v nastavitvah vklopljena, opravilo vsak dan okoli 21. ure iz baze prebere obiske tekočega dne. Če obiski obstajajo, prikaže obvestilo, tudi ko je aplikacija zaprta.

```kotlin
val request = PeriodicWorkRequestBuilder<DailySummaryWorker>(1, TimeUnit.DAYS)
    .setInitialDelay(millisUntilNextSummary(), TimeUnit.MILLISECONDS)
    .build()

workManager.enqueueUniquePeriodicWork("dailySummary", ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE, request)
```

## Viri

- [WorkManager](https://developer.android.com/reference/androidx/work/WorkManager) in [delo v ozadju](https://developer.android.com/develop/background-work/background-tasks/persistent) (uradna dokumentacija)
- [Open-Meteo](https://open-meteo.com/) (podatki o vremenu)

**Avtor:** Nik Šignjar Žilavec, FERI, Platformno odvisen razvoj aplikacij
