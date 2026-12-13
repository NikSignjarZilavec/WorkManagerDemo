# Android WorkManager (Jetpack) — Demonstration & Project Documentation

> **Predmet:** Platformno odvisen razvoj (PORA)  
> **Fakulteta:** Fakulteta za računalništvo, informatiko in telekomunikacije (FERI), Univerza v Mariboru  
> **Tehnologija:** Android Jetpack WorkManager (`androidx.work:work-runtime-ktx`)  
> **Uradna dokumentacija:** [Android WorkManager Reference](https://developer.android.com/reference/androidx/work/WorkManager)

---

## 📸 Prikaz demonstracijske aplikacije (Demo App Screenshot)

Tukaj je grafični prikaz vmesnika demonstracijske aplikacije `WorkManagerDemo`:

![WorkManager Demo Screenshot](docs/screenshot.svg)

---

## 1. ⚙️ Primernost izbrane tehnologije (5%)

### 1.1 Utemeljitev izbire
Pri razvoju mobilnih aplikacij za operacijski sistem Android se pogosto srečamo s potrebo po izvajanju dolgotrajnih ali periodičnih opravil v ozadju (npr. sinhronizacija podatkov, pošiljanje dnevnikov, obdelava slik). 

**Android WorkManager** je del uradne zbirke **Android Jetpack** in predstavlja uradno priporočeno knjižnico za odložljiva (deferrable) in zagotovljena (guaranteed) opravila v ozadju. Nadomešča starejše in razdrobljene pristope, kot so `JobScheduler`, `FirebaseJobDispatcher`, `AlarmManager` ter `IntentService`.

Glavni razlog za izbiro WorkManagerja je **zanesljivost**: opravilo se bo izvedlo celo v primeru, ko uporabnik zapre aplikacijo ali se naprava ponovno zagoni (persistenca stanj v bazi SQLite).

---

### 1.2 Prednosti in slabosti

#### ✅ Prednosti:
1. **Zagotovljeno izvajanje (Guaranteed Execution):** Opravila se shranijo v lokalno podatkovno bazo SQLite. Če se naprava ugasne ali aplikacija zapre, WorkManager nadaljuje z izvajanjem takoj, ko so izpolnjeni pogoji.
2. **Podpora za pogoje (Constraints):** Izvajanje je mogoče pogojiti z internetno povezavo (`NetworkType.CONNECTED`), polnjenjem baterije (`requiresCharging`), zadostnim prostorom na pomnilniku itd.
3. **Združljivost s starejšimi različicami:** Samodejno izbere najboljši sistemski API glede na različico Androida (z uporabo `JobScheduler` na API 23+ ali kombinacije `BroadcastReceiver` + `AlarmManager` na starejših sistemih).
4. **Verižere opravil (Work Chaining):** Omogoča enostavno zaporedno ali vzporedno verigo opravil (`beginWith().then().enqueue()`).
5. **Spremljanje stanja v realnem času:** Podpora za `LiveData` in Kotlin `Flow` za opazovanje stanja opravila (`ENQUEUED`, `RUNNING`, `SUCCEEDED`, `FAILED`, `CANCELLED`) ter sprotnega napredka (Progress).
6. **Prilagodljiva politika ponovnega poskusa (Backoff Policy):** Samodejno ponavljanje neuspešnih opravil z eksponentnim ali linearnim zamikom (`Result.retry()`).

#### ❌ Slabosti:
1. **Ni namenjen takojšnjemu/natančnemu časovnemu sprožanju:** Za točne alarme ob natančni milisekundi je še vedno potreben `AlarmManager`. Za takojšnja opravila v ospredju, ki ne smejo biti prekinjena, se uporablja `Foreground Service`.
2. **Omejitev periodičnih opravil:** Minimalni interval za periodična opravila (`PeriodicWorkRequest`) je sistemsko omejen na **15 minut** zaradi varčevanja z baterijo (Doze mode).
3. **Overhead persistenci:** Vsako opravilo se zapiše v SQLite bazo, kar prinaša minimalen sistemski odtis.

---

### 1.3 Licenca
* **Licenca:** [Apache License 2.0](https://www.apache.org/licenses/LICENSE-2.0)
* **Tip:** Prosta in odprtokodna knjižnica (Open Source), vzdrževana v sklopu projekta Android Open Source Project (AOSP) in Android Jetpack.

---

### 1.4 Število uporabnikov in industrijska uporaba
WorkManager je industrijski standard za razvoj aplikacij v Android ekosistemu. Uporabljajo ga milijoni aplikacij po vsem svetu, vključno z vodilnimi globalnimi aplikacijami, kot so Google Drive, Gmail, Spotify, WhatsApp in Twitter/X za sinhronizacijo podatkov in nalaganje medijev v ozadju.

---

### 1.5 Ocena časovne in prostorske zahtevnosti

#### ⏱️ Časovna zahtevnost:
* **Razvrščanje v čakalno vrsto (Enqueueing):** $\mathcal{O}(1)$ — Vpis osnovnih parametrov in pogojev opravila v lokalno podatkovno bazo SQLite (`workdb.db`).
* **Izvajanje opravila (Execution):** Odvisno od logike v razredu `Worker` ($\mathcal{O}(N)$ glede na obseg podatkov). WorkManager sam po sebi ne dodaja opaznega časovnega kosa nad izvajanjem vaše kode na ločeni niti (Background Thread Pool / Coroutines).

#### 💾 Prostorska zahtevnost:
* **Pomnilniški odtis (Memory Footprint):** Izjemno nizek ($< 1\text{ MB}$ za SQLite bazo `workdb.db`, ki hrani zapise o stanjih opravil).
* **Poraba baterije in procesorja:** Nizek odtis, saj se opravila izvajajo le, ko so izpolnjeni pogoji, sistem pa jih združuje (batching) z ostalimi sistemskimi opravili v sklopu Android OS JobSchedulerja.

---

### 1.6 Vzdrževanje izbrane tehnologije
* **Skrbnik:** Google Android Jetpack Team.
* **Število razvijalcev:** Na desetine uradnih Googlovih inženirjev ter stotine zunanjih odprtokodnih kontributorjev.
* **Zadnja sprememba / Stabilna različica:** Aktivno vzdrževanje z rednimi mesečnimi/četrtletnimi posodobitvami (trenutna stabilna različica: `2.10.0` / `2.12.0`).

---

### 1.7 💡 5-10 scenarijev možne uporabe (Use Cases)

1. **Sinhronizacija lokalne podatkovne baze z oddaljenim strežnikom:** Redno ali ob spremembi podatkov shranjevanje lokalnih podatkov (Room DB) na REST API strežnik.
2. **Nalaganje dnevnikov (Logs) in analitičnih podatkov:** Zbiranje analitike uporabe aplikacije in nalaganje na strežnik v ozadju le ob povezavi na Wi-Fi.
3. **Kompresija in obdelava slik/videoposnetkov:** Krčenje velikosti fotografij ali generiranje sličic (thumbnails) pred pošiljanjem na strežnik.
4. **Periodično čiščenje predpomnilnika (Cache Cleanup):** Brisanje poteklih ali začasnih datotek iz pomnilnika naprave enkrat na teden.
5. **Prenašanje vsebine za delo brez povezave (Offline Downloads):** Prenašanje pdf dokumentov, avdio posnetkov ali novic za poznejši ogled brez internetne povezave.
6. **Pošiljanje v čakalnico postavljenih sporočil (Queued Messaging):** Če uporabnik pošlje sporočilo brez internetne povezave, ga WorkManager pošlje takoj, ko se naprava znova poveže na omrežje.
7. **Periodično varnostno kopiranje (Scheduled Data Backup):** Izdelava varnostne kopije uporabniških nastavitev in podatkov ponoči, ko se naprava polni.
8. **Osveževanje podatkov o vremenu in tečajnih listah:** Periodično pridobivanje najnovejših podatkov v ozadju vsakih nekaj ur.

---

## 2. 📱 Lastna uporaba in navodila (10%)

### 2.1 Opis funkcionalnosti demonstracijske aplikacije
Aplikacija **WorkManagerDemo** nazorno prikazuje ključne gradnike knjižnice WorkManager:

1. **`DataProcessingWorker` (`CoroutineWorker`):**
   * Izvaja simulirano obdelavo v ozadju.
   * Oddaja sprotni napredek v odstotkih (`setProgress()`).
   * Vrača podatke o rezultatu (`Result.success()`).
2. **`ChainedWorker` (`CoroutineWorker`):**
   * Predstavlja drugi korak v verigi opravil. Sprejme izhod prvega opravila in ga nadgradi.
3. **`PeriodicCleanupWorker` (`Worker`):**
   * Predstavlja periodično opravilo, ki se izvede vsakih 15 minut.
4. **Obravnava izjem in napak (Exception & Failure Handling):**
   * Podpora za simulacijo kritične napake (`Result.failure()`).
   * Podpora za ponovni poskus z politiko zamika (`Result.retry()` z `BackoffPolicy.LINEAR`).
5. **Nadzorni vmesnik (UI):**
   * Checkboxi za dinamično nastavljanje pogojev (`Constraints`: omrežje, polnjenje).
   * Gumbi za sprožitev enkratnih, verižnih, periodičnih ter neuspešnih opravil.
   * `ProgressBar` in konzolni dnevnik za sprotno spremljanje stanja opravil (`ENQUEUED` $\rightarrow$ `RUNNING` $\rightarrow$ `SUCCEEDED` / `FAILED`).

---

### 2.2 Navodila za uporabo in zagon

1. **Kloniranje repozitorija:**
   ```bash
   git clone https://github.com/uporabnik/WorkManagerDemo.git
   cd WorkManagerDemo
   ```
2. **Odpiranje v Android Studio:**
   * Odprite projekt v **Android Studio (Ladybug / Jellyfish ali novejši)**.
   * Počakajte, da Gradle dokonča sinhronizacijo (`Gradle Sync`).
3. **Zagon aplikacije:**
   * Povežite fizično Android napravo ali zaženite Android Emulator (API 24+).
   * Kliknite gumb **Run 'app'** (`Shift + F10`).
4. **Preizkus funkcionalnosti v aplikaciji:**
   * Obkljukajte pogoj *"Zahtevaj internetno povezavo"*.
   * Kliknite **1. Zaženi Enkratno Opravilo** in opazujte napredek na vrstici ter v dnevniku.
   * Kliknite **2. Zaženi Verigo Opravil** za preizkus verige dveh zaporednih delavcev.
   * Kliknite **3. Napaka** za prikaz obravnave neuspešnega opravila (`Result.failure`).
   * Kliknite **4. Ponovitev** za prikaz samodejnega ponovnega poskusa ob napaki (`Result.retry`).
   * Kliknite **6. Prekliči Vsa Opravila** za prekinitev izvajanja.

---

### 2.3 Demonstracija izjem in obravnave napak

V razredu `DataProcessingWorker` je demonstrirana obravnava napak in neveljavnih vhodov:

```kotlin
// Prikaz obravnave izjem in neveljavnih vhodnih podatkov
if (inputText.equals("FAIL", ignoreCase = true)) {
    Log.e(TAG, "Napaka: Vsiljena napaka s strani uporabnika.")
    val errorData = workDataOf(KEY_RESULT_MSG to "Napaka: Vsiljena neuspešna obdelava (Result.failure)!")
    return Result.failure(errorData)
}

// Prikaz ponovnega poskusa z Retry politiko
if (inputText.equals("RETRY", ignoreCase = true) && runAttemptCount < 2) {
    Log.w(TAG, "Opozorilo: Zahtevan ponovni poskus. (Poskus št. $runAttemptCount)")
    return Result.retry()
}
```

V UI se stanje napake ulovi preko opazovanja `WorkInfo.State.FAILED` ali `WorkInfo.State.CANCELLED`, pri čemer uporabnik prejme jasen opis napake v dnevniku delovanja.

---

## 3. 🛠️ Uporaba v lastnem projektu (5%)

Koda projekta je organizirana v sledečo strukturo:

```text
app/src/main/java/com/example/workmanagerdemo/
├── MainActivity.kt               # Glavno okno z uporabniškim vmesnikom in opazovanjem stanja
└── workers/
    ├── DataProcessingWorker.kt   # Enkratno opravilo z napredkom in obravnavo napak
    ├── ChainedWorker.kt          # Verižno opravilo (Korak 2)
    └── PeriodicCleanupWorker.kt  # Periodično opravilo (15 min)
```

---

## 4. 🎤 Predstavitev (10%) — Vodnik za 5-minutno predstavitev

Če nalogo predstavljate pred profesorjem ali asistentom (trajanje do 5 minut):

1. **Uvod (30 sek):** Predstavitev teme Android WorkManager — zakaj je ključen za zanesljivo obdelavo v ozadju ter kakšne so prednosti pred starejšimi pristopi.
2. **Arhitektura in teorija (1 min):** Kratka razlaga delovanja (`Worker`, `WorkRequest`, `WorkManager`, `Constraints`, SQLite persistenca).
3. **Demonstracija v živo (2.5 min):**
   * Zagon enkratnega opravila z opazovanjem `ProgressBar` napredka.
   * Zagon verižnega opravila (Korak 1 $\rightarrow$ Korak 2).
   * Prikaz simulacije napake (`Result.failure`) ter ponovnega poskusa (`Result.retry`).
   * Prikaz delovanja pogojev (npr. izklop internetne povezave ustavitev/čakanje opravila).
4. **Zaključek (1 min):** Pregled prednosti, slabosti in primernih scenarijev uporabe v produkcijskih aplikacijah.
