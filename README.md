# Android WorkManager

**WorkManager** je Googlova knjižnica (Android Jetpack) za opravila v ozadju, ki se morajo zanesljivo izvesti, tudi če uporabnik zapre aplikacijo ali znova zažene telefon.

Demo aplikacija v ozadju prenese trenutno temperaturo v Mariboru.

| Veriga opravil | Brez interneta | Napaka |
|:---:|:---:|:---:|
| <img src="docs/chain.png" width="230" alt="Uspešna veriga opravil"> | <img src="docs/offline.png" width="230" alt="Opravilo čaka na internet"> | <img src="docs/error.png" width="230" alt="Izjema po dveh poskusih"> |

## Zakaj WorkManager?

Izbral sem ga, ker sem v svoji aplikaciji DayTracker potreboval dnevno obvestilo, ki pride tudi, ko je aplikacija zaprta. Pri študiju ga še nismo obravnavali.

Navadna koda in korutine tečejo le, dokler teče proces aplikacije. WorkManager opravilo shrani v bazo SQLite in ga preda sistemu, ta pa ga zažene, ko so izpolnjeni pogoji.

| Prednosti | Slabosti |
|---|---|
| Opravilo preživi zaprtje aplikacije in ponovni zagon | Čas izvedbe ni natančen (za to je `AlarmManager`) |
| Pogoji: internet, polnjenje, baterija … | Periodično največ na 15 minut |
| Ponovni poskusi in veriženje opravil | Opravilo ima običajno na voljo največ 10 minut |
| Stanje lahko spremljamo v živo | Prisilna ustavitev aplikacije zadrži opravila |

## Osnovni podatki

| | |
|---|---|
| **Licenca** | [Apache 2.0](https://www.apache.org/licenses/LICENSE-2.0) |
| **Uporabniki** | približno 90.000 aplikacij, med najbolj priljubljenimi 82 % ([AppBrain](https://appbrain.com/stats/libraries/details/android.work/android-workmanager)) |
| **Vzdrževanje** | Google, zadnja stabilna različica [2.12.0](https://developer.android.com/jetpack/androidx/releases/work) (23. 9. 2026) |
| **Zadnja sprememba kode** | 21. 12. 2026 ([zgodovina](https://github.com/androidx/androidx/commits/androidx-main/work)) |
| **Razvijalci** | približno 2.150 za celoten repozitorij [AndroidX](https://github.com/androidx/androidx), katerega del je WorkManager |
| **Časovna zahtevnost** | dodajanje opravila je nekaj vpisov v indeksirano bazo, ocena O(log n) za n shranjenih opravil; trajanje je odvisno od opravila |
| **Prostorska zahtevnost** | O(n) za n opravil; knjižnica (AAR) 1,3 MB, baza v tem demu približno 0,5 MB |

*Podatki so bili preverjeni 27. 12. 2026.*

## Primeri uporabe

1. sinhronizacija podatkov s strežnikom
2. nalaganje slik, ko je na voljo Wi-Fi
3. varnostna kopija med polnjenjem
4. pošiljanje sporočil, napisanih brez povezave
5. redno čiščenje starih podatkov
6. dnevno obvestilo s povzetkom
7. pošiljanje dnevnikov napak in analitike

## Kako deluje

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

**Stanja:** `ENQUEUED` (čaka) → `RUNNING` → `SUCCEEDED` / `FAILED` / `CANCELLED`. Drugo opravilo v verigi je do konca prvega `BLOCKED`.

## Navodila za uporabo

1. Kloniraj repozitorij, ga odpri v Android Studiu in zaženi (Android 7.0 ali novejši).

   ```
   git clone https://github.com/NikSignjarZilavec/WorkManagerDemo.git
   ```

2. Preizkusi gumbe:

| Gumb | Kaj pokaže |
|---|---|
| **1. Enkratno opravilo** | prenos temperature v ozadju |
| **2. Veriga opravil** | `WeatherWorker` preda temperaturo opravilu `AdviceWorker`, ta pripravi nasvet |
| **3. Napaka in ponovni poskus** | napačen naslov sproži izjemo |
| **4. Periodično (15 min)** | opravilo, ki se ponavlja |
| **Prekliči vse** | preklic vseh opravil |

**Dokaz zanesljivosti:** vklopi način letala, pritisni gumb 1 in zapri aplikacijo. Izklopi način letala in jo po nekaj sekundah znova odpri: opravilo se je medtem izvedlo.

## Izjeme

| Primer | Obravnava |
|---|---|
| Ni povezave | ni napaka, opravilo počaka na internet |
| Napaka omrežja (`IOException`, npr. `UnknownHostException`) | `Result.retry()`, po drugem poskusu `Result.failure()` z opisom |
| Neujeta izjema v opravilu | aplikacija se ne sesuje, WorkManager opravilo označi kot `FAILED` |
| Neuspeh v verigi | naslednja opravila se ne izvedejo |

## Uporaba v lastnem projektu

V svoji aplikaciji **DayTracker**, ki beleži obiskane kraje, WorkManager uporabljam za **dnevni povzetek**. Vsak dan okoli 21. ure opravilo prebere današnje obiske iz baze in prikaže obvestilo, tudi če je aplikacija zaprta.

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
