# 4000 Words: XML → Jetpack Compose ko'chirish rejasi

Eski loyiha: `android-old/` (v5.3.0, versionCode 31, XML + ViewBinding, 12 Activity).
Yangi loyiha: `android/` (Compose, single-activity).

**Asosiy qoida:** foydalanuvchi uchun hech narsa o'zgarmaydi. UI, animatsiyalar, splash, saqlangan progress
va deep linklar avvalgidek ishlaydi. Ichki kod esa noldan, toza yoziladi. Eski koddan **faqat xatti-harakat**
ko'chiriladi, kod copy-paste qilinmaydi.

---

## 1. Ish tartibi

- Har bosqich alohida commit (yoki commitlar to'plami) bo'ladi. Keyingisiga faqat oldingisi tasdiqlangandan
  keyin o'tiladi.
- Har bir ekran tugagach, eski va yangi ilova bir qurilmada yonma-yon solishtiriladi: light va dark rejim,
  kichik va katta ekran.
- `android-old/` faqat o'qish uchun manba. Unga hech qanday o'zgartirish kiritilmaydi.
- Har bir ekran uchun `@Preview` (light va dark) yoziladi. Logika (progress, quiz, sync, parser) uchun
  unit test bo'ladi.
- Har bosqich oxirida build va testlar o'tishi shart.

---

## 2. O'zgarmasligi SHART bo'lgan narsalar

Bu bo'lim yangilanishda (eski 5.3.0 dan yangi versiyaga) foydalanuvchi ma'lumoti va ko'rinishini saqlash uchun.

### 2.1 Ilova identifikatori va build
| Narsa | Qiymat |
|---|---|
| applicationId | `uz.alien.dictup` (staging: `.staging`, debug: `.debug`, perf: `.perf` suffiksi) |
| versionCode | 31 dan katta (32 dan boshlanadi) |
| Imzo (signing key) | eskisi bilan bir xil, aks holda Play Store yangilanishni qabul qilmaydi |
| Build type'lar | `debug`, `release`, `staging` (release nusxasi) |
| `allowBackup` | `false` (yangi shablonda `true`, tuzatiladi) |
| Ikonkalar | `ic_words`, `ic_words_round`, `ic_words_notification` |

### 2.2 Ma'lumotlar bazasi (eng muhimi)
- **Room DB:** `app_database`, **version 1**. Jadval va ustunlar aynan shunday qolishi kerak:
  - `words`: id (PK, autoGenerate), word, transcription, type, definition, sentence, collectionId, partId, unitId
  - `native_words`: `words` ustunlari + nativeLanguage
  - `stories`: id, title, content, collectionId, partId, unitId
  - `native_stories`: `stories` ustunlari + nativeLanguage
  - `scores`: id, collectionId, partId, unitId, nativeWordId, correctCount, incorrectCount (bu foydalanuvchi progressi)
- Yangi Room entity'lari eski sxemani **aynan** hosil qilishi kerak. Room `identity_hash` ni tekshiradi,
  shuning uchun mos kelmasa ilova crash bo'ladi. Shu sababli birinchi qadam: eski sxemani eksport qilib,
  yangisi bilan solishtirish.
- **Legacy DB:** `app_db` v3, `word_table`. Juda eski versiyadan kelganlar uchun bir martalik ko'chirish:
  score id = legacy id + 1601; `level > 0` bo'lsa correctCount, `level < 0` bo'lsa incorrectCount.
  Belgi: `is_legacy_db_migrated`.
- **ID sxemasi:** word, native_word va score bir xil ID'ga ega. Beginner 1..1600, Essential 1601..5200.
  Asset hikoyalari: Beginner 1.., Essential 241... Dist hikoyalari: 100000 + server id.

### 2.3 Sozlamalar fayllari
- **DataStore** `data_store`:
  - `tts_pitch`, `tts_speed`
  - `is_sfx_available`, `is_bg_music_available`
  - `local_*_version_*` kalitlari
  - `is_legacy_db_migrated`
  - `dist_v1_part_hashes`
- **SharedPreferences** `SHARED_PREFS`:
  - `IS_FIRST_TIME`, `WELCOME_SEEN_VERSION`
  - `LAST_COLLECTION`, `LAST_PART`, `LAST_COLLECTION_ID`
  - `news_last_seen`, `news_last_full_sync`, `news_vote_{id}`
  - `last_shown_ad_time`, `daily_shown_add_count`
- Yangi ilovada bitta DataStore qoladi. SharedPreferences qiymatlari `SharedPreferencesMigration` orqali bir
  marta, kalit nomlari o'zgarmagan holda ko'chiriladi.

### 2.4 Tashqi kontraktlar
- **Asset fayllari:** `b-words`, `b-u-words`, `e-words`, `e-u-words`, `b-stories`, `b-u-stories`, `e-stories`,
  `e-u-stories` (`.json`). Formati o'zgarmaydi, `null_of_...` qiymati "yo'q" degani.
- **Dist sync:** `https://pub-6e47b1773dc442dc969c5d51b2cfe125.r2.dev/dist/v1/` (`manifest.json`, `schema.json`,
  `common.data.gz`, qismlar: sha256 → gzip → CSV). Rasmlar: `/pictures/{wordId}.jpg`.
- **Firestore:** `news/{id}` va `news/{id}/votes/{uid}`, anonim auth. App Check: debug'da Debug provider,
  release va staging'da Play Integrity.
- **Remote Config:** eskisida faqat `fetchAndActivate` chaqirilgan, birorta qiymat o'qilmagan. Yangisiga
  o'tkazilmaydi (qarang: qaror 6).
- **Deep linklar:**
  - Sxemalar `app`, `http`, `https`, host `4000.uz` (http va https uchun `autoVerify`).
  - Yo'llar: `/lesson?c&p&u&sn`, `/next`, `/test`, `/settings`, `/share`, `/rate`, `/statistics`,
    `/more_apps`, `/donate`, `/about`.
  - Parametrlarni tekshirish qoidalari eskisidagidek qoladi (collection 0..1; Beginner: part 0..3, unit 0..19;
    Essential: part 0..5, unit 0..29; sn 0..2).
- **AdMob:**
  - App ID: `ca-app-pub-7031957988362944~6054415021`
  - Interstitial: `/5271395557`
  - Rewarded: `/4534925817`
  - debug va staging'da test ID'lar ishlatiladi.
- **FCM:** default notification icon. Topic'lar yo'q.
- **WorkManager:** eski `internet_sync_work` ishi bekor qilinadi (bu qadam saqlanadi).

### 2.5 Ko'rinish va animatsiyalar
| Element | Eskisi | Yangisida |
|---|---|---|
| Splash | `core-splashscreen`, `Theme.App.SplashScreen`: animatsiyali vektor `ic_words_splashscreen`, fon `#29C258` | Xuddi shu tema va AVD, `installSplashScreen()` faqat `MainActivity` da |
| Welcome | Har versiyada 1 marta (`WELCOME_SEEN_VERSION`). Kubning 3 qirrasi navbat bilan "moddiylashadi" (400ms, 70ms oraliq, rotation −20/12/20 → 0, scale 0.5 → 1), ko'tariladi (450ms, ekranning 1/6 qismi), harfma-harf "4000 Words" (600ms, linear) va tagline (900ms), pastda "matrix decode" (14 kadr × 45ms), yakuniy pauzadan keyin fade bilan yopiladi | Compose `Animatable` + coroutine bilan **aynan shu vaqt va easing** (FastOutSlowIn) bilan. Keyin bildirishnoma ruxsati so'raladi |
| Ekran o'tishlari | Hammasi fade in/out, 274ms, accelerate_decelerate | Navigatsiyadagi `transitionSpec` da xuddi shunday |
| Dialoglar | Standart `AlertDialog` oynasi, kenglik ekranning 85% (Memorize: 92%), oyna foni shaffof, fon va burchaklar kontentda. (`dialog_enter/exit` faqat hech qayerda chaqirilmaydigan `base_dialog` da edi.) | Umumiy `AppDialog` komponenti |
| Drawer | Ochila boshlaganda progress barlari 0 dan foizgacha to'ladi, yopilganda 0 ga qaytadi. Chap chetda gesture exclusion 100px. Faqat bosh ekranda | `ModalNavigationDrawer` + `drawerState` kuzatuvi |
| Boshqalar | Quiz: yulduzlar, ball sanog'i animatsiyasi, delta "+1" pop, cross-fade, fon musiqasi (6s fade-in, 1s fade-out), SFX. Confetti. SpoilerTextView (zarrachalar). TypeWriter matn. Word tooltip. Fon patternlari (Icon/Dot). News so'rovnoma bar animatsiyasi (600ms) | Har biri Compose komponenti sifatida qayta yoziladi |
| Shriftlar / ranglar | `golos.ttf`, `shuttle_x.otf`, `colors.xml` (light va night) | `ui/theme` ga aynan ko'chiriladi |
| Edge-to-edge | Shaffof status va navigation bar, inset'lar qo'lda hisoblanadi | `enableEdgeToEdge()` + `WindowInsets` / `Scaffold` |

---

## 3. Yangisiga o'tmasligi kerak bo'lgan xato uslublar

Har bir punkt eski kodda topilgan. O'ng ustunda yangi loyihadagi qoida.

### 3.1 Ma'lumotlar xavfsizligi (birinchi navbatda)
| Eskisida | Yangisida |
|---|---|
| `fallbackToDestructiveMigration` va `exportSchema=false`: versiya oshsa butun progress o'chadi | `exportSchema=true`, sxema JSON'lari git'da. Destructive fallback **yo'q**. Har bir versiya uchun yozilgan migration va `MigrationTestHelper` testi |
| Legacy ko'chirish `forEach` ichida: flag va `clear()` har so'zda chaqiriladi; jadval bo'sh bo'lsa flag hech qachon qo'yilmaydi; DB yopilmaydi | Bitta tranzaksiya, flag oxirida bir marta qo'yiladi, DB `close()` qilinadi, test bilan tekshiriladi |
| Score yozish read-modify-write, tranzaksiyasiz | Atomik `UPDATE scores SET correctCount = correctCount + 1 ...` |
| Sync har `onResume` da ishga tushadi, mutex yo'q; ikki sync aralashib ketadi | Bitta `SyncManager` (single-flight `Mutex`), ilova ochilganda va `STARTED` holatida, throttle bilan |
| Dist yozuvlari tranzaksiyasiz; xato bo'lsa ham hash saqlanadi | `withTransaction { ... }`, hash faqat muvaffaqiyatdan keyin saqlanadi |
| Ro'yxatlar indeks bo'yicha juftlanadi, `ORDER BY` yo'q, `chunked(20)` | Juftlash ID bo'yicha. Har bir so'rovda aniq `ORDER BY` |
| `WordDto` mapper'larida `t`/`tp` ikki joyda teskari | Bitta mapper va unit test (avval eski xatti-harakat aniqlanadi, keyin qaror qilinadi) |

### 3.2 Arxitektura
| Eskisida | Yangisida |
|---|---|
| `BaseActivity` "god class": splash, drawer, inset, back, news badge, tooltip hammasi bitta joyda, meros orqali | Single-activity. Umumiy narsalar composable komponentlar va `AppState` orqali, meros yo'q |
| `installSplashScreen()` har bir Activity'da chaqiriladi | Faqat `MainActivity` da, `setKeepOnScreenCondition` bilan |
| Back callback har `onResume` da qaytadan qo'shiladi (callback'lar yig'ilib boradi) | `BackHandler` composable va navigatsiyaning o'zi |
| ViewModel ichida `Intent` va `R.color`/`R.drawable` saqlanadi | ViewModel faqat `UiState` (immutable `data class`) va bir martalik event'lar beradi, Android resurslari UI qatlamida |
| Katta Parcelable ro'yxatlar intent orqali uzatiladi, `SavedStateGuard` hack | Route'da faqat ID'lar (collection/part/unit), ma'lumot repository'dan olinadi |
| Domain qatlami `Context`, Gson, HTTP va legacy DB'ga bog'liq; modellar `@Parcelize` | Domain sof Kotlin. Parsing, network va DB faqat `data` qatlamida |
| Repository'lar DAO'ni shunchaki uzatadi, use case'lar ham bo'sh uzatuvchi | Repository haqiqiy manba (offline-first, Flow). Use case faqat bir nechta repo'ni birlashtiradigan joyda |
| DI qo'lda (`@Provides` bilan hamma narsa), dublikat provider, har safar yangi `OkHttpClient` | `@Inject constructor` + `@Binds`. Bitta `OkHttpClient` singleton |
| SharedPreferences va DataStore aralash; `edit{}` ichida `apply()` | Faqat DataStore, `SharedPreferencesMigration` orqali |
| `postDelayed(DURATION)` bilan deep link ochish | Navigatsiya tayyor bo'lgach deep link route'ga o'giriladi, `delay` yo'q |
| `onActivityResult` / `requestPermissions(code)` (deprecated) | `rememberLauncherForActivityResult` |
| Update: `IMMEDIATE` tekshiriladi, `FLEXIBLE` boshlanadi | Bitta aniq oqim (FLEXIBLE) va `InstallStateUpdatedListener` |
| Reklama obyektlari `Application` dagi global `var`, `WordTooltip` global singleton | `AdsManager` (Hilt singleton, StateFlow). Tooltip composable holatida |
| `MediaPlayer` + `Handler` bilan qo'lda fade | `SoundPool` (SFX) va lifecycle'ga bog'langan `AudioController` |
| TTS singleton'da bitta umumiy callback, default qiymat 0f | Har bir chaqiruvga alohida callback (`suspend fun speak()`), default 1.0f |

### 3.3 Kod sifati
| Eskisida | Yangisida |
|---|---|
| Xatolar yutiladi (`catch {}`), UI xatoni bilmaydi | `Result`/sealed xato turlari, UI'da xato holati |
| `!!`, `delay(5)` bilan animatsiya sikli, `null` signal sifatida ishlatiladi | `!!` yo'q. Animatsiya faqat UI'da (Compose animation API) |
| Magic sonlar (0..3, 0..5, 20, 5200, 7 variant) bir necha faylda takrorlanadi | `CourseStructure` konstantalari bitta joyda |
| `GetScoreOfBeginner` va `GetScoreOfEssential` nusxa; matnni bo'lish funksiyasi 2 joyda | Bitta umumiy funksiya |
| Matnlar kod ichida ("Versiya", Toast'lar va h.k.) | `strings.xml` |
| Release'da logging yoqilgan, FCM token log qilinadi | Faqat debug'da log (Timber yoki `if (DEBUG)`), maxfiy ma'lumot log qilinmaydi |
| Foydalanuvchiga mock hikoyalar ko'rsatiladi | Bo'sh holat (empty state) ko'rsatiladi |
| Ishlatilmagan kod: Retrofit API'lar, cache yo'li, keraksiz kalitlar | Ko'chirilmaydi |
| `SelectViewModel` kaliti `"${LAST_PART_ID}_$currentCollection"`: StateFlow obyektining `toString()` qo'yiladi, kalit buzuq | `.value` ishlatiladi (eski buzuq kalitni ko'chirish shart emas) |
| `MutableStateFlow` va `var` lar public | Faqat `private val _state` va public `StateFlow` |

---

## 4. Yangi arxitektura

- **UI:** Jetpack Compose + Material3 (eski ranglar bilan moslangan theme), single `MainActivity`.
- **Navigatsiya:** type-safe route'lar (`@Serializable`). Fade transition global. Deep linklar route'larga
  map qilinadi.
- **Holat:** `ViewModel` → `StateFlow<UiState>` → `collectAsStateWithLifecycle()`. Composable'lar stateless,
  `Screen(state, onAction)` ko'rinishida.
- **DI:** Hilt (`hilt-navigation-compose`).
- **Ma'lumot:** Room, DataStore, OkHttp, kotlinx.serialization (Gson o'rniga), Coroutines/Flow.
- **Boshqa:** Coil 3 (Glide o'rniga), Firebase (Firestore, Auth, App Check, FCM, Analytics),
  AdMob, Play In-App Update.
- **Paketlar** (avval bitta `:app` moduli, qatlamlar paket bo'yicha qat'iy ajratiladi; build sekinlashsa
  `core`/`feature` modullarga bo'linadi):
  ```
  uz.alien.dictup
  ├─ core/
  │  ├─ model/        # sof Kotlin modellar, CourseStructure
  │  ├─ database/     # Room (eski sxema), DAO, migrations, legacy
  │  ├─ datastore/    # Preferences + SharedPrefs migration
  │  ├─ network/      # OkHttp, dist manifest/CSV parser
  │  ├─ data/         # repository'lar, SyncManager
  │  ├─ designsystem/ # theme, AppBar, AppDialog, pattern'lar, Confetti, Spoiler, TypeWriter...
  │  ├─ ads/  audio/  tts/  analytics/
  ├─ feature/
  │  ├─ welcome/ home/ select/ pick/ lesson/ memorize/ story/ quiz/ result/
  │  ├─ news/ settings/ about/
  ├─ navigation/      # route'lar, NavHost, deep link
  └─ MainActivity, App
  ```
- **Gradle:** version catalog, KSP, `buildConfig`, R8 (`isMinifyEnabled`, `isShrinkResources`).

---

## 5. Bosqichlar

Har bosqich oxirida "Tayyor" mezoni tekshiriladi va sizning tasdig'ingiz bilan keyingisiga o'tiladi.

### Bosqich 0: Loyiha asosi ✅ (2026-11-21)
- Gradle: version catalog yangilanadi; Hilt, KSP, Room, Serialization, Firebase va AdMob plaginlari qo'shiladi.
- `debug`/`release`/`staging` build type'lari va `BuildConfig` maydonlari.
- `applicationId` va versiya. `allowBackup=false`. `google-services.json`.
- Resurslar ko'chiriladi: shriftlar, `raw/` ovozlar, ikonkalar, kerakli vektorlar, splash AVD, `colors.xml`,
  `strings.xml`, `assets/*.json`.
- **Tayyor:** bo'sh ilova ochiladi, `assembleDebug`/`assembleStaging` o'tadi.

### Bosqich 1: Ma'lumot qatlami ✅ (2026-11-21)
- Room: eski sxema aynan qayta yaratildi, `exportSchema=true` (`app/schemas/`). Identity hash eski ilova
  bilan bir xil: `87ff9022dfc86c1203d8112deb1fc752` (`AppDatabaseSchemaTest`).
- DataStore: yagona `data_store`. `SHARED_PREFS` bir marta ko'chiriladi, ishlatilmaydigan kalitlar o'chiriladi.
- Asset seed: har to'plam o'z versiyasi bilan, bitta tranzaksiyada. O'zbekcha so'zlar versiyasi `2.0`:
  eski `t`/`tp` almashuvi mavjud foydalanuvchilarda ham tuzatiladi, `scores` ga tegilmaydi.
- Faqat `null_of_...` belgilaridan iborat `b-stories`, `b-u-stories`, `e-u-stories` olib tashlandi.
  `native_stories` jadvali faqat sxema uchun qoldi.
- Legacy `app_db`: SQLite orqali o'qiladi, bitta tranzaksiyada ko'chiriladi, fayl o'chiriladi.
  Fayl yo'q bo'lsa yaratilmaydi.
- Dist sync: sof `DistChapterMapper` + `DistSynchronizer`. Har qism tranzaksiyada yoziladi,
  hash faqat muvaffaqiyatdan keyin saqlanadi.
- `ContentSyncManager`: yagona kirish nuqtasi, `Mutex`. Mahalliy tayyorlash har jarayonda bir marta,
  server sinxroni 15 daqiqada bir martadan ko'p emas.
- Repository'lar: `CourseRepository` (so'zlar ID bo'yicha JOIN, hikoyalar), `ProgressRepository`
  (SQL agregatlar, Flow, atomik javob yozish). `QuizGenerator` sof funksiya.
- News (Firestore) repository'si o'z ekrani bilan birga 10-bosqichda yoziladi.
- Testlar: 26 ta JVM va 7 ta instrumented test.
- **Haqiqiy yangilanish tekshirildi:** eski 5.3.0 (debug) ga progress qo'shilib, ustidan yangi build
  o'rnatildi. Progress aynan saqlandi, `t`/`tp` tuzatildi, sozlamalar ko'chdi, ilova yiqilmadi.

### Bosqich 2: Dizayn tizimi ✅ (2026-11-21)
- `AppTheme`: eski `colors.xml` va `values-night` dagi ishlatiladigan ranglar (`AppColors`), Material3
  sxemasi eski `Theme.Words` dagidek, ripple `background_ripple` rangida. Matn uslubi `TextView` ga
  moslangan (`includeFontPadding`, qo'shimcha qator balandligi va harf oralig'i yo'q). Shrift berilmagan
  joyda tizim shrifti ishlatiladi (eskisidagidek).
- Komponentlar:
  - `AppBar` (+ `AppBarIconAction`, `AppBarTextAction`, news badge)
  - `AppDialog`
  - `animatedPercent` (900ms, `DecelerateInterpolator(1.5)`)
  - `iconPatternBackground` (o'sha algoritm va seed)
  - `ConfettiOverlay` (`salute`)
  - `SpoilerText`
  - `SpeechRateControl`
  - `TranslationBubble`
- Ko'chirilmadi, chunki eskisida ishlatilmagan: `TypeWriterTextView`, `DotPatternDrawable`,
  `ConfettiView.celebrate`, `base_dialog` va undagi animatsiyalar, `shuttle_x` shrifti.
- Tekshiruv: debug'dagi galereya (`adb shell am start -n uz.alien.dictup.debug/uz.alien.dictup.debug.DesignSystemCatalogActivity`).
  AppBar eski ilova skrinshoti bilan bir xil koordinatalarda chiqdi.
- **Solishtirish usuli (keyingi bosqichlar uchun):** `android-old` nusxasi scratchpad'da debug
  `applicationIdSuffix = ".staging"` bilan build qilinadi va yangi ilova bilan yonma-yon o'rnatiladi.

### Bosqich 3: Ilova qobig'i ✅ (2026-11-21)
- `MainActivity`: splash birinchi ochilishda mahalliy ma'lumot tayyor bo'lguncha turadi. Edge-to-edge.
  Deep link `onCreate`/`onNewIntent` da `MainViewModel` ga beriladi, navigatsiya tayyor bo'lgach bajariladi
  (eskisidagi `postDelayed(274)` yo'q).
- Navigatsiya: type-safe route'lar (`navigation/Routes.kt`). Barcha o'tishlar 274 ms fade,
  `AccelerateDecelerate` easing.
- `DeepLink.parse`: eski yo'llar va parametr qoidalari, unit testlar bilan. `adb` orqali tekshirildi
  (sovuq va iliq ishga tushirish, noto'g'ri havolalar e'tiborsiz). `/next` 5-bosqichda ulanadi.
- Drawer (faqat Home):
  - kenglik `min(ekran − 64dp, 360dp)`, scrim qora 60%, fon `#EFF1E3` (eskisidagi tonal qatlam);
  - sarlavha bezak doiralari bilan, kamida 200dp;
  - o'zlashtirish chiziqlari drawer ko'rina boshlaganda 0 dan to'ladi, yopilganda 0 ga qaytadi;
  - yangiliklar soni (10-bosqichda ulanadi), versiya yozuvi va Telegram havolalari;
  - faqat chap chetdan (20dp) tortib ochiladi, orqaga tugmasi yopadi.
- Eski drawer skrinshoti bilan piksel taqqoslandi: ranglar aynan, matnlar 0–1px farq bilan.
  Golos shrifti variable bo'lsa ham, eski `TextView` qalin matnni sun'iy qalinlashtirish bilan
  chizgani aniqlandi (glif o'rinlari o'lchandi). Compose ham shunday chizadi.
- Hali ko'chirilmagan ekranlar o'rnida vaqtinchalik `PendingScreen` turadi.

### Bosqich 4: Welcome ✅ (2026-11-21)
- `WelcomeScreen`: eski vaqtlar va easing aynan (kub qirralari 400ms / 70ms oraliq, ko'tarilish 450ms,
  harflar 600ms va 900ms, "matrix decode" 14×45ms, yakuniy pauza 2700ms). Fon splash rangida, Welcome
  ochilish animatsiyasisiz (splash'dan sezilmay o'tadi), yopilishi 274ms fade.
- Har versiyada bir marta (`WELCOME_SEEN_VERSION`, belgi darhol qo'yiladi). Splash Welcome qarori
  chiqquncha turadi. Burilishda Welcome qayta ochilmaydi.
- Welcome yopilgach (oxirigacha yoki orqaga bilan), 274ms o'tib bildirishnoma ruxsati so'raladi (Android 13+).
- Welcome ochiq paytda kelgan deep link u yopilgach bajariladi.
- Eski ilova bilan bir xil vaqt nuqtalarida skrinshot olindi: kub va matnlar joylashuvi aynan mos.
- Topilgan umumiy xato tuzatildi: `TextStyle(...)` temadagi `includeFontPadding` ni o'chirib qo'yardi.
  Endi barcha matn uslublari `AppTextStyle(...)` orqali yaratiladi.

### Bosqich 5: Home ✅ (2026-11-21)
- Beginner (4 ustun) va Essential (3 ustun) kitoblari, skrolsiz to'r. Muqova ostida rang, tungi rejimda
  xiralashtiruvchi qatlam.
- Progress chiziqlari natija kelguncha 100% da turadi, so'ng 900ms da haqiqiy qiymatga tushadi.
  Foizlar `ProgressRepository` Flow'idan keladi: test natijasi o'zgarsa Home o'zi yangilanadi
  (eskisidagi `onResume` dagi qayta hisoblash shart emas).
- Kitob bosilganda `LAST_COLLECTION` saqlanadi. "Test Bajarish" Select'ni ochadi.
- `/next`: `NextLesson.resolve` (sof funksiya, testli) + `ResolveNextLessonUseCase`. Pick'ni
  `autoOpen` bilan ochadi, hammasi 100% bo'lsa toast va Select.
- In-app update: izchil FLEXIBLE oqim, yuklangan yangilanish ekranga qaytganda o'rnatiladi.
- Eski ilova bilan solishtirildi: kartalar, muqovalar va chiziqlar chegaralari bir xil.
- **Kelishuv (foydalanuvchi bilan):** 100% piksel mosligi shart emas. O'lchamlar, ranglar va
  xatti-harakat eskisidagidek bo'lsa yetarli, kichik siljishlar zarar qilmaydi.

### Bosqich 6: Select va Pick ✅ (2026-11-21)
- **Pick:**
  - bo'lim tablari, bo'limlar `HorizontalPager` da, unit foizlari 0 dan to'ladi;
  - sahifa almashganda `LAST_PART` saqlanadi;
  - "Davom Etish" joriy bo'limdan boshlab birinchi tugallanmagan unitni ochadi
    (`NextLesson.firstIncompleteUnit`, testli);
  - `autoOpen` (`/next`) qidiruvni 0-bo'limdan boshlaydi;
  - deep link'dagi unit to'g'ridan-to'g'ri ochiladi. Bir martalik ishlar burilishda takrorlanmaydi.
- **Select:**
  - to'plam va bo'lim uchun ichma-ich `HorizontalPager`;
  - tanlov bitta `Set` da, sanoqlar undan hisoblanadi (eskisida uch joyda alohida ushlab turilardi);
  - Clear All / Invert / Random / Select All;
  - bosib tanlash, uzoq bosib sudrab tanlash va chetda avto-skroll. Gest `Initial` bosqichda ushlanadi,
    shuning uchun skroll uni "yutib" qo'ymaydi;
  - test soni slayderi: qadam 5, eng ko'pi = tanlangan unitlar × 20 (1..6 unit uchun);
  - bo'sh tanlovda snackbar.
  - Oxirgi bo'lim endi haqiqatan eslab qolinadi (yangi `SELECT_LAST_PART_n` kaliti; eskisida kalit
    xatosi sababli doim 1-bo'lim ochilardi).
  - Eskisidagi `delay(5)` bilan ketma-ket tanlash animatsiyasi yo'q: hamma ramkalar birdaniga 137ms da o'zgaradi.
- Umumiy: `BottomActionButton`, `ProgressLine`. `textSize` berilmagan eski matnlar 14sp ekani o'lchab
  aniqlandi (`DEFAULT_TEXT_SIZE`).
- Lesson va Quiz route'lari (`LessonRoute`, `QuizRoute`) qo'shildi, ekranlari 7- va 9-bosqichlarda.

### Bosqich 7: Lesson va Memorize ✅ (2026-11-21)
- **Lesson:**
  - so'z chiplari (2 ustun, holat nuqtasi), "So'zlarni yodlash";
  - hikoya kartasi ekranning qolgan qismini to'ldiradi; navigatsiya paneli ostida gradient, naushnik FAB;
  - "Keyingi unit": joriy unit stack'dan chiqadi, orqaga Pick'ga qaytaradi;
  - sarlavhani uzoq bosish yoki FAB o'qish rejimini ochadi (`StoryRoute`, 8-bosqich).
- **Hikoya:** eskisidagidek faqat birinchi haqiqiy hikoya (`STORY_COUNT = 1`, tablar hech qachon
  ko'rinmasdi). Dars so'zlari yashil va qalin, bosilsa so'z ustida tarjima chiqadi. Har qanday teginishda
  tarjima yopiladi.
- **Kartochkalar karuseli:**
  - qo'shni kartochkalar yonda (48dp), 8% kichik va 35% xira; sahifa nuqtalari;
  - ochilish fade + 0.96 dan kattalashish (274ms);
  - tashqarini bosish yoki orqaga yopadi, qo'shnini bosish unga o'tkazadi;
  - rasm (Coil), rasm bo'lmasa so'z avto-o'lchamda;
  - ma'no va misol bosilsa inglizcha/o'zbekcha almashadi, TTS tugmalari;
  - oxirgi kartochka: "Boshiga qaytish" va "Test bajarish" (20 savol).
- **Memorize:** ekranning 92%, tarjimalar o'ngga tekislangan, spoiler, bitta tarjimani bosgan nuqtadan
  ochish.
- **TTS:** `SpeechPlayer` (yagona, har o'qishning o'z identifikatori). Sozlanmagan tezlik endi 1.0
  (eskisida 0 qo'llanardi).
- **Qaror o'zgardi:** hikoyalarda markdown amalda yo'q (180 ta hikoyani tekshirdim: faqat paragraflar va
  7 tasida `*kursiv*`). Shuning uchun kutubxona o'rniga kichik `StoryText` formatlovchi yozildi; Markwon ham,
  boshqa markdown kutubxona ham qo'shilmadi.
- **Keyinga qoldirildi (11-bosqich):** o'qish rejimiga rewarded reklama va kunlik limit. Hozircha
  eskisidagi "reklama yuklanmagan" holatidek to'g'ridan-to'g'ri ochiladi.

### Bosqich 8: Story ✅ (2026-11-21)
- **"Reading mode":**
  - hikoya kartasi va pastki boshqaruv paneli (oldingi gap, o'qish/pauza, keyingi gap);
  - fon navigatsiya paneli ostigacha boradi;
  - app bar'da tezlik tugmasi.
- **O'qish:**
  - gaplar eskisidagi qoida bilan ajratiladi va TTS'da ketma-ket o'qiladi;
  - joriy gap `text_selected` fonida;
  - o'qilayotgan gap ko'rinmay qolsa karta o'sha qatorga aylanadi (pastdan 92dp), oxirida boshiga qaytadi;
  - gapni bosish shu gapdan davom ettiradi, so'zni bosish tarjimani ko'rsatadi.
  - Har gap tugashi `SpeechPlayer.speakAndAwait` orqali kutiladi; eskisidagi umumiy callback va
    `SharedFlow` ishlatilmaydi.
- **Tezlik dialogi:** `SpeechRateControl`, "Sinab ko'rish", OK. Qiymat darhol `tts_speed` ga saqlanadi va
  qo'llanadi (emulyatorda tekshirildi).
- **Umumiy komponent:** `StoryTextView` (Lesson va Story uchun).
- Eski ilovada debug'da test reklamasi yuklangani uchun o'qish rejimi oldidan reklama dialogi chiqdi
  (11-bosqich uchun namuna).

### Bosqich 9: Quiz va Result ✅ (2026-11-21)
- **Test:**
  - `QuizGenerator` orqali 7 variantli savollar, yo'nalishi tasodifiy;
  - sarlavhada savol raqami, animatsiyali ball deltasi ("+1"/"−1") va "Ball: x";
  - 6dp progress chizig'i (`ProgressLine` ga `thickness` qo'shildi);
  - variantlar pastga yopishgan, "Keyingi" / "Natijani ko'rish" tugmasi.
- **Ball qoidasi** sof funksiyada (`core/domain/QuizScore`, unit testlar bilan):
  - birinchi urinishda to'g'ri javob +1, har xato −1, xatodan keyingi to'g'ri javob 0;
  - ball 0 dan pastga tushmaydi; yulduzlar: 90%+ 3, 60%+ 2, 30%+ 1.
- **Saqlash:** javoblar test tugaganda `ProgressRepository.recordAnswers` bilan bitta tranzaksiyada
  yoziladi. Yozuv `@ApplicationScope` da ishlaydi, shuning uchun ekran yopilsa ham natija yo'qolmaydi.
- **Ovoz** (`QuizAudio`):
  - SFX `SoundPool` da, fon musiqasi `MediaPlayer` da;
  - musiqa fade-in/fade-out bilan, ekran pauza/resume va natijaga o'tishda sekin to'xtaydi;
  - SFX va musiqa sozlamalarga bog'liq (`soundEffectsEnabled`, `musicEnabled`, standart: yoqilgan).
- **Natija:** 220 ms crossfade, yulduzlar overshoot animatsiyasi bilan (3-yulduzdan keyin salyut), ball
  sanog'i, baho matni, statistika kartalari, "Qayta boshlash" va "Chiqish".
- Natijadan oldingi interstitial reklama 11-bosqichga qoldirildi.
- Keyin qo'shildi: har yulduz chiqqanda kalimba ovozi (`res/raw/result_star_*.wav`, generatori
  `android/tools/sounds/render-star-sounds.js`). Konfetti va natija ochilishi ovozsiz (tanlov bo'yicha).
- **Emulyatorda tekshirildi:**
  - 5 savollik test oxirigacha ishladi; bazada `correctCount`/`incorrectCount` 5/15 ga o'zgardi;
  - qayta boshlash ishlaydi; orqaga tugmasi Select'ga qaytaradi.

### Bosqich 10: News, Settings, About ✅ (2026-11-21)
- **Firebase:** Firestore va Auth (BOM 35.2.0). App Check shu bosqichda ulandi, chunki Firestore'da u
  majburiy: debug'da debug provayder, release/staging'da Play Integrity (`src/playIntegrity`).
- **Ma'lumot:**
  - `NewsRepository`: avval Firestore keshi, keyin server. Odatda faqat yangi postlar, kuniga bir marta
    to'liq yangilash; bosh ekran 10 daqiqada bir martadan ko'p so'ramaydi.
  - Kalitlar eskisidagidek (`news_last_seen`, `news_last_full_sync`, `news_vote_<id>`), SharedPreferences'dan
    ko'chiriladi. Sof qoidalar `NewsReadState` va `NewsDocumentParser` da, unit testlar bilan.
  - So'rovnoma: anonim kirish, bitta ovoz, natija ovozdan keyin (yopilganida hammaga). Variantlar soni
    parallel so'raladi. Oflayn ovoz 15 soniyadan keyin xato deb ko'rsatiladi (cheksiz "yuklanmoqda" emas).
- **Ekran:**
  - Telegram kanal kabi lenta: pastga yopishadi, birinchi o'qilmagan xabarga aylanadi;
  - sana va "Yangi xabarlar" belgilari, pufakcha, rasm o'z nisbatida, "Izoh qoldirish";
  - so'rovnoma natijasi 600 ms animatsiya bilan to'ladi.
- **Markdown:** Markwon o'rniga `NewsMarkdown` (AnnotatedString): sarlavha, qalin, kursiv, o'chirilgan,
  kod, havolalar, oddiy URL, ro'yxat, iqtibos. Har qator saqlanadi, paragraf oralig'i yarim balandlikda.
- **O'qilmaganlar:** drawer'da son, bosh ekrandagi menyu tugmasida nuqta.
- **Settings:** tezlik (`SpeechRateControl`, "Sinab ko'rish"), ovoz effektlari va musiqa. Butun qator
  bosiladi va ekran o'quvchilari uchun `toggleable`. Pitch eskisida ham UI'da yo'q edi, qo'shilmadi.
- **About:** jamoa, Telegram va Play Market havolalari. Umumiy qismlar `SettingsList.kt` da.
- `PendingScreen` o'chirildi.
- **Emulyatorda tekshirildi:**
  - Settings va About deep link orqali ochildi, switch holati saqlanadi;
  - News vaqtinchalik namuna ma'lumot bilan tekshirildi: badge, lenta, Markdown, rasm, ovoz berish, yopilgan
    so'rovnoma;
  - haqiqiy Firestore emulyatorda `PERMISSION_DENIED`: debug App Check tokeni konsolda ro'yxatdan o'tmagan.

### Bosqich 11: Integratsiyalar va release ✅ (2026-11-21)
- **FCM:** eskisidagi servis faqat log yozardi, shuning uchun olib tashlandi. Fonda kelgan xabarlarni
  SDK o'zi ko'rsatadi (ikonka `ic_words_notification`).
- **Analytics:** eskisida `logEvent` yo'q edi; faqat avtomatik statistika (sessiyalar, faol foydalanuvchilar).
- **Remote Config:** olib tashlandi (qaror 6).
- **AdMob** (`core/ads`):
  - `AdsManager` reklamalarni oldindan yuklaydi; reklama tayyor bo'lmasa foydalanuvchi kutdirilmaydi;
  - interstitial "Natijani ko'rish" bosilganda, natijadan oldin;
  - rewarded o'qish rejimi uchun: dialog "Bugun: x / 3"; ko'rilgan hikoya shu kun reklamasiz ochiladi,
    oxirigacha ko'rilmasa ochilmaydi;
  - kunlik limit (3) sof `AdQuotaState` da (unit testlar bilan), kalitlar eskisidek (`ad_quota_*`);
  - debug va staging'da test reklamalar, haqiqiylari faqat release'da (`BuildConfig.AD_*_ID`);
  - reklama Activity bilan ko'rsatiladi, shuning uchun ekran boshqaradi (ViewModel'ga Activity berilmaydi).
- **R8:** qo'shimcha qoidalar kerak bo'lmadi (kutubxonalar o'z qoidalari bilan keladi, Gson/Retrofit yo'q).
  Staging build emulyatorda barcha ekranlar bo'yicha tekshirildi, xato yo'q.
- **Baseline Profile:**
  - `:baselineprofile` moduli: ishga tushish → bosh ekran → kitob → dars yo'li;
  - `benchmark` build turida R8 o'chirilgan (profil asl nomlar bilan);
  - natija `app/src/main/baselineProfiles/baseline-prof.txt` da, release APK'ga kiradi
    (`assets/dexopt/baseline.prof`);
  - qayta yaratish buyrug'i `baselineprofile/build.gradle.kts` da.
- **Yakuniy test (emulyator, API 36):**
  - eski 5.3.0 debug → yangi debug: ilova ochildi, SharedPreferences ko'chirildi (o'qish tezligi,
    bugungi reklama hisobi, `news_last_seen`);
  - reklamalar test rejimida oxirigacha ishladi; tungi rejimda yangi ekranlar to'g'ri;
  - JVM va instrumented testlar o'tdi.
- **Qolgan (qo'lda, Play orqali):**
  - release kaliti bilan imzolangan build'ni eski release ustiga o'rnatib tekshirish;
  - staging'ni ichki test trekida sinash (Play Integrity faqat Play'dan o'rnatilganda ishlaydi);
  - debug App Check tokenini konsolga qo'shib, News'ni haqiqiy ma'lumot bilan tekshirish;
  - eski Android (API 24–27) va ekran burilishi.

---

## 6. Qabul qilingan qarorlar

1. **Markdown (Story va News):** Compose markdown kutubxonasi ishlatiladi, Markwon olib tashlanadi.
2. **Statistics va More:** ekranlar olib tashlanadi. `/statistics` va `/more_apps` deep linklari endi
   noma'lum yo'l sifatida qaraladi (ilova bosh ekranda ochiladi).
3. **`text/x-dsrc` intent-filter:** olib tashlanadi.
4. **Modullar:** bitta `:app` moduli, qatlamlar paketlar orqali ajratiladi.
5. **`t`/`tp` mapper farqi:** tuzatiladi. Mavjud foydalanuvchilarda noto'g'ri yozilgan `native_words`
   ma'lumotlari qayta seed qilinadi (seed versiyasi oshiriladi). `scores` jadvaliga tegilmaydi.
6. **Remote Config:** olib tashlanadi. Eskisida qiymatlari hech qayerda o'qilmagan (faqat yuklab olingan),
   ya'ni ilovaga ta'siri yo'q edi. Kerak bo'lsa (masalan, reklamani masofadan o'chirish) o'sha paytda
   aniq kalit bilan qo'shiladi.
