# Předávka pro další chat (stav k 29. 12. 2026, ADR 0209)

> **Pro nový chat:** přečti tenhle soubor celý, pak poslední ADR (0188–0209). Samuelovi odpovídej **vždy česky**
> (i mezi kroky, nikdy nepřepínej do angličtiny), texty v aplikaci a ADR piš česky. Stav odpovídá commitu, který
> tenhle soubor naposledy změnil (`git log -1 -- docs/PREDAVKA.md`).

## 0. Kde to teď stojí (17. 12.)
- **Vše je na `master`, sestavené a ověřené v emulátoru** (1110 testů bez chyby). PC i kontejner jsou srovnané
  s originem. Rozdělané nic není.
- Vše včetně 0201 je i v telefonu. Ladění: `--es debug_screen summary` (shrnutí posledního tréninku), `--es debug_open arena`.
- Poslední hotové věci (podrobnosti v ADR):

| ADR | co | stav |
|---|---|---|
| 0209 | **Jedno odhlášení, které nic neztratí** (`data/LocalState.kt`): záloha stavu, který žil jen v telefonu, odhlášení jen v Profilu. **Od 29. 12. 21:00 jdou větší úpravy na větev `zjednoduseni`**, 0207 a 0208 jsou i na masteru | větev `zjednoduseni`, v telefonu, odhlášení nevyzkoušeno |
| 0208 | **Jedna cesta na jednu věc**: dlaždice Trénink podle skutečnosti a vede do Plánu (`WorkoutTile`), „Do špajzky“ ve Snacích, kratší boční menu | v telefonu, vzhled ověřen |
| 0207 | **Trénink: jedna otázka na krok** – otevřený jen cvik na řadě (`log/SessionFocus.kt`), tmavá hlavička s postupem, „Vývoj“, zjednodušený zápis série, jeden výběr „Jiný trénink“, jména Push/Pull/Nohy/Celé tělo. Strom celé aplikace a neudělané nálezy: `docs/STROM.md` | v telefonu, vzhled ověřen |
| 0188 | zápis série na jednu obrazovku (Uložit dole, štítky jako dlaždice, kg ⇄ lb) | v telefonu |
| 0189 | Louka a Město kreslí vlastní generátory (`gen_meadow.py`, `gen_town.py`) – pryč obrázek s vodoznakem Gemini a kopie známé hry | v telefonu |
| 0190 | souboj ve stylu Makrosvěta a česky: dřevěné panely, ÚTOK/TÝM/KAPSA/ÚTĚK, pixelové písmo s diakritikou, `MoveNames.kt` (české názvy 190 útoků), útěk 60–100 % (`BattleEngine.escapeChance`), u bosse nemožný | v telefonu |
| 0191 | první spuštění: oprávnění a dialog úspěchů až po úvodu, offline režim se pamatuje (`UserPrefs.guest_mode`), karta „Nastav si profil“, Přehled dne se obnoví po zápisu jídla, zpět → Přehled dne, Gudwinova prohlídka po úvodním letu | v telefonu |
| 0192 | hledání jídel: základní suroviny první (`FoodCatalog.STAPLES` / `PROCESSED`) – „kure“ → Kuřecí prsa, ne párky | v telefonu |
| 0193 | krátká videa do sítí: `tools/trailer/shorts.py` (souboj, jídlo, Výheň, Makrodex), naplánované v Metricoolu | hotovo |
| 0194 | mapa zón: záložky zón vodorovně nad mapou, jména míst nad ikonami, popisek Pozorovatelny B posunutý | v telefonu |
| 0195 | **Domov s trofejemi za osobní rekordy** – viz níže | v telefonu |
| 0197 | **Oznámení = dřevěná karta `GameToast` v celé aplikaci** (vlastní okno nad sheety, `GameToast.say(ctx, text, kind?, action?, bottom)`, žádný `Toast.makeText`/Snackbar už nepoužívat); **rekord = nová nejvyšší váha** (`Progression.recordWeight`/`isRecord`, krok 0,2 kg) všude včetně trofejí; po rekordu vyskočí `RecordPopup` | v telefonu |
| 0198 | **Oznámení mají vzhled podle kategorie** (`GameToast.Skin` + `ToastSkins.kt`): Makrosvět dřevo, rekord/úspěch zlato s odleskem, jídlo papírový lístek, trénink ocelový plát, chyba červená výstražná, zbytek aplikace tmavě zelená karta. Nové volání `GameToast.say(…, skin = …)` podle části aplikace; ukázky `--es debug_toasts WOOD…` | v telefonu |
| 0202 | **„Jak jsem to spočítal“**: klepnutí na kalorie v přehledu dne → rozpad cíle (složky výdeje, korekce podle dat, cíl, úprava podle formy), `energy/CalorieExplain.kt` + `CalorieExplainSheet`; nástroj `tools/energy_check/check_energy.py` na ověření výdeje na datech z telefonu | **v telefonu** (1116 testů OK; výsledek C2 v ADR) |
| 0203 | **Výdej podle hodinek v „Jak jsem to spočítal“** – jen s připojenými hodinkami, průměr z dní s nasazenými hodinkami za 4 týdny vs. rovnice pro ty samé dny, do cíle se nepočítá (`energy/WatchReference.kt`) | **v telefonu** (1123 testů OK; ověřeno v emulátoru s hodinkami i bez) |
| 0204 | **Graf síly u cviku v tréninku** (B2): „1RM ≈ … · graf ▾“ rozbalí graf odhadu 1RM za 12 týdnů (body = nejlepší série tréninku, čára, pásmo nejistoty), `training/log/StrengthChart.kt` + `StrengthChartView`; ladění `--es debug_screen session` | **v telefonu** (1129 testů OK; ověřeno v emulátoru) |
| 0205 | **Další dnešní odměny** (D1): karta na stránce Denní v deníku – hodnocené souboje, duchové, sparing, nájezd, XP za denní cíle, „Dnes získáno“; klepnutí otevře danou věc; zpráva o minulém dni při prvním otevření Makrosvěta (`daily/DailyRewards.kt`, `DailyTallyStore`) | **v telefonu** (ověřeno na telefonu; XP za cíle doplněno v 0206) |
| 0206 | **XP za všech šest denních cílů** (makra 90 % / kcal 90–110 %, check-in, voda, trénink, 3 jídla, kroky) – kontrola při obnovení přehledu dne, `pokemon/DailyGoals.kt`; přes půlnoc se včerejšek nepřipíše | **v telefonu** (testy OK, 18. 12. 18:10) |
| 0201 | **Progrese podle typu cviku**: izolované cviky 10–15 (přidat při 15), dřep/mrtvý tah/legpress/hack dřep po 5 kg od 50 kg, přidání váhy zaokrouhlené dolů na kotouče, ve shrnutí tréninku „Příště 82,5 kg × 6 ↑“ | v telefonu |
| 0200 | **Ekonomika Makrosvěta** (audit D2): mince za hodnocené jen 5× denně, za duchy 3× denně; mouka 1 🪙; stanice 5–8 za 2 000–8 000; úkoly za jídlo a pohyb dražší + bonus 30 za všechny tři; semínka 3 / 12 / 40 | v telefonu |
| 0199 | **Sjednocený vzhled** (blok A ze Samuelova plánu): hlavička stránek = styly `PageBadge`(.Training/.Food) + `PageTitle`, všechny dialogy přes `MaterialAlertDialogBuilder` v krémovém tématu, české Úspěchy, **Makrodex a Obchod ze dřeva** (`CollectionHost.renderDex`, Obchod v kódu), odezva na stisk `PressFeedback`, přechody stránek; ladění `--es debug_screen …` | v telefonu |
| 0196 | **Kapsa a Batoh ve stylu Makrosvěta** (prkna, dřevěné záložky, stejný obsah jako v deníku přes `bag/CollectionHost.kt`); trofeje mají tvar podle partie, přehled police je po partiích s mřížkou a detailem, váhy z liber na půl kila | v telefonu |

### Domov s trofejemi (ADR 0195) – nejnovější
- Uzel `domov` ve Městě už neotevírá Kapsu, ale vede do interiéru `BiomeType.HOME` (176 × 352, art
  `tools/mapgen/gen_home.py` + `tools/mapgen/home/home_parts.py`, uzly v `pokemon/cave/Home.kt`, maska `assets/walk/home.txt`).
- Vstup i odchod jsou zdarma (`enterBiomeAtNode`, ne `walkInto`).
- **Truhla** otevře Kapsu.
- **Police** má 6 slotů, trofeje jsou překryvy `home_trophy_bronze/silver/gold.png`. Klepnutí otevře přehled všech trofejí.
- **Parťák** (Makromon z lišty) stojí na koberci; klepnutí = hláška.
- Logika je v `pokemon/home/Trophies.kt` (čistý Kotlin, `TrophiesTest`). Rekord se počítá stejně jako toast
  v deníku: nejlepší série dne podle 1RM proti všem předchozím dnům, první zápis rekord není.
  Kov podle počtu překonání: 1–2× bronz, 3–5× stříbro, 6×+ zlato.
- **Oslava** při příchodu domů: rekordy z posledních 14 dní, které se ještě neslavily (GamePrefs `home_trophies_seen`).
  Parťák dostane 15 XP za rekord, nejvýš 45 XP najednou.
- Debug: `--es debug_biome HOME --es debug_home reset|shelf|seed`. `seed` vkládá ukázkové série, **jen na emulátor**.
- Od ADR 0196: tvar trofeje podle partie (`Trophies.bodyPart` z hlavních svalů cviku, obrázky
  `home_trophy_<tvar>_<kov>`), přehled = záložky partií + mřížka + detail (`showTrophyShelf` / `showTrophyDetail`).
- Samuel chce **grafiku dál sjednocovat do stylu Makrosvěta** (dřevo, pergamen, pixelové písmo `jersey_15`,
  `WoodUi`, `WoodPanelDrawable`, `BevelDrawable`, `PlankDrawable`). Hotové: Kapsa a Batoh (0196), Makrodex
  a Obchod (0199). Fitness část má vlastní pravidla (krémová + tmavě zelená, hlavičky `PageBadge`/`PageTitle`,
  dialogy v tématu) – viz ADR 0199. Otevřené z auditu: návnady Spooky Plate / Black Belt v Obchodě (jména
  a obrázky ze známé hry) – rozhodne Samuel.
- **Otevřené:** horní HUD (energie vlevo, tlačítka vpravo) v pokoji zakrývá postel a truhlu. Nabídnuto Samuelovi,
  zatím bez odpovědi.

### Web, testeři, marketing
- **Web** `macroflow-web` (Vercel, repo `FirmestTexas79/Macroflow.web`, větev `main`, push = nasazení; v kontejneru
  klon `/home/claude/macroflow.web`). Hotové:
  - „Chci testovat“ jako hlavní tlačítko + vysvětlení ve 3 krocích;
  - sekce s trailerem (`a/trailer.mp4`);
  - 6 karet funkcí, Makrodex doplněný o 49–51;
  - mobilní opravy.
- Počítadlo testerů `TESTERS` v `index.html` („8 / 12“) se mění ručně.
- Formulář jde přes Formspree `https://formspree.io/f/mkopgnvn`. Testovací odeslání vrátilo `ok`, doručení do
  mailu Samuel ještě neověřil.
- **Google skupina pro testery – Samuel ji chce řešit 17. 12.** Chce jednodušší přidávání testerů:
  1. Samuel založí Google Group s volbou „Kdokoli se může připojit“.
  2. Přidá ji v Play Console → Closed testing → Testers.
  3. Pošle adresu skupiny.

  Pak předělat web na 3 tlačítka:
  1. Přidej se do skupiny.
  2. Staň se testerem (`https://play.google.com/apps/testing/cz.uhk.macroflow`).
  3. Stáhni z Google Play.

  Přidat upozornění „stejný Google účet“ a formulář nechat jen jako „Nejde ti to? Napiš mi“.
- **Metricool** (značka `7441160`, Europe/Prague): **teď vůbec neřešit** (Samuel 17. 12.: „na Metricool prdíme“),
  limit 20 příspěvků měsíčně. Naplánováno (jen přehled, nic neměnit):
  - nový trailer Reel 15. 12.;
  - denní příspěvky 15.–20. 12. z jiného chatu – Reely 16. a 18. 12. možná ještě se starým soubojem;
  - shorts 21., 23., 27. a 29. 12.: v 10:00 Reel (IG + TikTok + YouTube), v 18:00 IG Story.
- Média pro Metricool jdou přes Google Disk, složka „Makro“ (id `1n5wJ7cTVbxpP0VZPwglkUi24RO9aKgLR`), sdílené
  „kdokoli s odkazem“. Konektor Disku bere soubory jen do ~7 MB, videa přeenkódovat na 2 průchody kolem 800 kb/s.
- **Zamítnuto Samuelem:** vánoční akce („není dostatek uživatelů“), předělávání existujících Makromonů včetně
  startérů Ignar, Aqulin a Flori („je to můj design“).

### Úkoly pro Samuela (připomenout jen, když se to hodí)
- Znovu publikovat `firestore.rules` (`d.power <= 180` → `480`).
- Smazat starý trailer na IG.
- Zkontrolovat testovací mail z Formspree.
- Poslat adresu Google skupiny.

## 1. Projekt
- **Makroflow**: Android aplikace (Kotlin, balíček `cz.uhk.macroflow`), repo `FirmestTexas79/Makroflow`, větev `master`.
- Dvě části: **fitness** (trénink, plán, makra, katalog jídel) a **hra Makrosvět** (Makromoni, mapa, povolání
  v Idleon stylu, minihry, souboje).
- Každé rozhodnutí má ADR v `docs/adr/` (číslované, česky). **Poslední je 0206, další bude 0207.**

## 2. Samuelova pravidla (dodržovat vždy)
1. Na jeho PC **nikdy `git reset` (hlavně `--hard`)**, žádné přepisování historie. Aktualizace jen
   `git fetch origin master; git merge --ff-only origin/master`. Chyby se opravují **novým commitem**.
2. **Nikdy necommitovat** `.idea/misc.xml`, `.idea/vcs.xml` a jeho rozdělanou změnu `app/build.gradle.kts`
   (verze). Na PC jsou trvale „M“, to je v pořádku. **Nepřidávat závislosti do Gradle.**
3. **Nesahat na keystore, hesla ani Garmin klíč.** Hesla nikdy nepsat, přihlášení jen přes kartu formuláře v prohlížeči.
4. **Nové funkce jen s jeho výslovným souhlasem.** Nejdřív návrh, pak práce. **Jednu věc dotáhnout celou.**
5. **Pixel art:** objemový, světlo zleva shora, jednotné měřítko (interiéry 176 × 352, ikony předmětů 12 × 12,
   dovedností 16 × 16), **nekreslit známé postavy**. Napoprvé má být dobrý. **Zvuky z ElevenLabs.**
6. **Existující Makromony nepředělávat** (jeho design).
7. Hotové věci vyzkoušet: relevantní testy + `assembleDebug`, **nainstalovat do telefonu a UI zkoušet rovnou na něm**
   (od 18. 12.: „testuj to klidně rovnou na telefonu, potřebuji aby jsi žral co nejmíň paměti a RAM“). Emulátor
   nespouštět; po buildu `gradlew.bat --stop`, ať Gradle nedrží RAM. Když telefon adb nevidí, říct mu to.

## 3. Pracovní postup
### Dvě prostředí
- **Cloudový kontejner chatu**: repo v `/home/claude/makroflow`, tady se píše kód a generuje art (Python, PIL).
  Android SDK tu není. Čisté Kotlin třídy jde ale zkompilovat a otestovat samostatným kotlinc:
  `curl -sSL -o k.zip https://github.com/JetBrains/kotlin/releases/download/v2.1.0/kotlin-compiler-2.1.0.zip`.
  JUnit leží v `/opt/gradle-*/lib/junit-4.13.2.jar` a `hamcrest-core-1.3.jar`. Třídy s Androidem nahradit malým stubem.
- Pomocník pro úpravy: `/home/claude/tools/edit.py`, `edit(path, [(staré, nové)])`; staré musí být jedinečné.
  Pokud chybí, napsat znovu.
- **Samuelovo PC (Windows)** přes propojení s počítačem, nástroj `Windows-MCP__PowerShell`. Složka je
  `C:\Users\matas\AndroidStudioProjects\Makroflow1`. Tady build, testy, emulátor a telefon.

### Commit a push (kontejner → PC)
Push z kontejneru nejde, změny jdou jako patch:
1. V kontejneru `git commit`. Autor a committer `Claude <noreply@anthropic.com>`, na konci zprávy
   `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>` a `Claude-Session: …`.
2. `git format-patch -1 --stdout > /mnt/user-data/outputs/<NOVÉ_JMÉNO>.patch`.
3. **Když je PC připojené, patche Samuelovi do chatu NEPOSÍLAT** (17. 12.: „nemusíš posílat ty patche“). Patch zapsat
   na PC rovnou: base64 v kontejneru (`base64 -w0`) → PowerShell
   `[IO.File]::WriteAllBytes("$PWD\build\<jméno>.patch", [Convert]::FromBase64String($b))`. U velkého patche po
   částech. **Jméno vždy nové.**
4. Na PC zkouška `git apply --check`, potom:
   ```powershell
   $env:GIT_COMMITTER_NAME='Claude'; $env:GIT_COMMITTER_EMAIL='noreply@anthropic.com'
   git am --committer-date-is-author-date build\<jméno>.patch
   ```
5. Build a testy. Když projdou: `cmd /c "git push -q origin HEAD:master 2>&1"`.
6. Kontejner srovnat: `git fetch` + `git reset --hard origin/master`. **Reset jen v kontejneru!**

### Build a testy (PC, PowerShell) – pomocník `build\cl.ps1`
```powershell
cd C:\Users\matas\AndroidStudioProjects\Makroflow1; iex (Get-Content build\cl.ps1 -Raw)
build 'testDebugUnitTest --tests *NecoTest assembleDebug'   # běží na pozadí (Start-Process, JAVA_HOME = Android Studio jbr)
Start-Sleep 25; buildres                                    # opakovat po kratších dávkách, dokud není BUILD SUCCESSFUL
testres                                                     # „N tests, M failures“
```
- Další funkce z `cl.ps1`: `install` (emulátor), `startapp`, `tapre 'regex'`, `shot jméno`, `texts`, `ui`,
  proměnné `$adb` a `$dev` (= `emulator-5554`).
- Před testy smazat staré výsledky: `Remove-Item app\build\test-results\testDebugUnitTest\*.xml`.
- Naposledy celá sada **1080 testů, 0 chyb** (14. 12.). Od té doby se pouštěly jen relevantní testy.

### Zařízení
- adb: `$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe`, **vždy s `-s`**: emulátor `emulator-5554`,
  telefon `58181FDCH000ZH`.
- Emulátor: `Start-Process "$env:LOCALAPPDATA\Android\Sdk\emulator\emulator.exe" -ArgumentList "-avd Makroflow_Test -no-snapshot-save"`.
  Boot trvá zhruba 60 s, kontrola `getprop sys.boot_completed`. Vypnout: `adb -s emulator-5554 emu kill`.
- Telefon: `adb -s 58181FDCH000ZH install -r app\build\outputs\apk\debug\app-debug.apk`.
- Screenshot:
  1. Na PC `shot jméno`, zmenšit na polovinu přes System.Drawing.
  2. `device_stage_files` → objeví se v `/mnt/user-data/uploads/Makroflow1/build/`.
  3. Prohlédnout přes Read.
- Displej má 1280 × 2856, kamera v interiérech se posouvá, takže souřadnice ťuknutí měřit z aktuálního screenshotu.
- `uiautomator` někdy nenajde text s diakritikou (`tapre` selže), pak ťuknout na souřadnice.

### Debug extra (jen debug build)
- `MakromonMapActivity` (`am start -n cz.uhk.macroflow/.pokemon.MakromonMapActivity --es …`).
  `debug_biome` funguje jen na čerstvé aktivitě (napřed `am force-stop`).
  - `debug_biome SWAMP|OZVENA|TAVERN|HOME|ROOT_*|…`
  - `debug_battle MEADOW` (souboj)
  - `debug_open forge|alchemy`
  - `debug_journal ZONE|AWARDS|tree|SKILLS`
  - `debug_give 001:12` (přidá chyceného Makromona)
  - `debug_home reset|shelf|seed`
  - `debug_dig DIG_*`, `debug_saria FINDS|SELL|CRATES|RESTORE`, `debug_arch_seed 1`
  - `debug_cook seed|station|finish|book|innkeeper|table` (`table` jen na emulátoru)
- `MainActivity`: `debug_tester_intro`, `debug_exercise`, `debug_peek`, `debug_portal`,
  `--ei debug_rest_left N` (pauza, ze které zbývá N s; funguje i v `MakromonMapActivity`).
- Natáčení: `screenrecord --size 720x1606`. Stáhnout až po uplynutí `--time-limit`.

## 4. Architektura hry – kde co je
### Mapy
- `pokemon/cave/*.kt`: `CaveMap` (uzly, hrany, `tapAreas` = `Triple(x, y, r)`), `ACTION_NODES`, `TEXTS`.
- `BiomeRegistry.kt`: `BiomeType` + `BiomeDefinition`.
- Obrázky map generují Python skripty `tools/mapgen/gen_*.py`. Jejich `NODES`/`EDGES` jsou **zdroj pravdy**
  a zrcadlí se ručně do Kotlinu.
- Maska chůze: `app/src/main/assets/walk/<biome>.txt`.
- Interiéry mají `parentBiome`, `isCave = false` a `mountainNode` (uzel dveří v rodičovské mapě).
  Vstup je v `MakromonMapActivity.triggerHotspotAction`: `walkInto(BiomeType.X, ENTRY_NODE, MapTransition.FADE)`.
- **Checklist pro nový interiér:**
  - `BiomeType` a registry
  - `ZoneOne.ZONE2_INTERIORS`, `MusicMap`, `WildRules`, `ExitMarkers`
  - `CAVE_ACTION_NODES`, `TEXTS`, množina `indoor`, větev decor v aktivitě
  - `WalkGridTest` (seznam map)
  - vstup bez energie jen u vlastního domu (`enterBiomeAtNode`), jinak `walkInto`
  - vlastní test

### Povolání a dovednosti
- `pokemon/skills/`:
  - `Skills.kt`: enum `Skill`, stromy `SkillTree` (strom I + `tierTwo()`), efekty `Effect`, `SkillState`.
  - `World1.kt`: enum `Resource`.
  - `Gathering.kt`: místa sběru, vybavení, recepty.
  - `SkillStore.kt`: předměty jako Int v Room `UserItem`, každá změna jde do Firestore.
    `isInternal` = předpony, které se neukazují v inventáři (`skill_`, `garden_`, …, `arch_`, `alch_`, `cook_`).
- Nová dovednost musí projít testy, které iterují `Skill.entries`:
  - `SkillTreeLayoutTest`, `SkillTreeTwoTest` (strom II: 6–10 uzlů, cena 80–110, právě jeden `Many`,
    kořen navazuje na `Many` stromu I)
  - `AwardsTest`, `SkillsTest`
- **Pixel art:**
  - `tools/skillart/iconkit.py` (`Icon`, rampy `R`, `part(mask, ramp, "dome"|"tube"|"flat")`).
  - Generátory `gen_*_art.py` zapisují Kotlin mřížky (`gen_fruit_art.kotlin_grid`), např. `HerbArt.kt`, `CookArt.kt`.
  - Mapové díly v `tools/mapgen/<místo>/*_parts.py` (`Spr`, `selout`, `light`).

## 5. Co je hotové – historie do 3. 12. (vše v telefonu)
| ADR | obsah |
|---|---|
| 0141–0144 | šablony B, archeologie (rarita, scény), stránka Plán, Bylinkářství |
| 0145 | **Vaření – celé** (fáze 1–3, viz níže) |
| 0118 / 0125 | **Kruhy pasivních bonusů** ve Výhni (+15) a Alchymii (+30, dvakrát silnější), viz dodatky ADR |
| 0115 | Signální lucerna zrušena, v TOOLS je místo ní česák, srp v TOOLS 2 (záložka TOOLS 3 zanikla) |
| 0128 | oživení Axlu u lebky Prastarého (hotové už dřív) |

Další drobnosti z 3. 12.:
- **Větší texty** po celé hře: `WoodUi.readable(size)` zvětší malé písmo, layouty mapy, deníku a kapsy mají větší sp.
- **Ikony na mapách zón** (`zone/ZoneMapView.kt`): jen dovednosti/povolání (seskupené podle biomu), hostinec, výheň,
  alchymie a srdce konce; v zóně 2 a 3 se odznaky, ikony, kompas i popisky škálují podle velikosti mapy
  (`zone3.json` labelSize 56).
- **Výheň a Alchymie:** karty vylepšení říkají „teď → další úroveň“ i zamčené; celé vysvětlení v bublině.
  `debug_open alchemy|forge` otevře minihru rovnou.
- **Debug přeskočení 24 h** (`debugSkipDay`) posune čas všem minihrám i AFK, ale ne den.
- **Hostinec – kamera:** `CaveMap.sideMargin` / `edgeColor` dovolí kameře vyjet 24 art px za boční zeď (tmavé pozadí),
  takže HUD nezakrývá stanice 1 a 4.

## 5b. Těžba, Kácení a hmyz v regionu 2 (ADR 0146)
- **Rudná štola** (`ORE_SHAFT`, `cave/OreShaft.kt`, art `tools/mapgen/gen_shaft.py`) za jeskyňkou v Ozvěnovém kaňonu:
  Kobaltová, Obsidiánová a Hvězdná žíla (efektivita 110 / 170 / 250).
- Kácení a hmyz ve stávajících lokacích: jasan (Popelavá pláň), cypřiš (Bludná bažina), dračinec (kaňon);
  můry (pláň), vážky (Mlžné jezero), skarabeové (Písečná hrobka). Hejna kreslí `cave/SwarmFxView.kt`.
- Nové nástroje síla 280: Obsidiánový krumpáč, Obsidiánová sekera, Kobaltová síťka.
- Art: `tools/skillart/gather2_art.py` → `gen_gather2_art.py` → `skills/Gather2Art.kt`.

## 5c. Kořenářství v Hlubině (ADR 0147)
- `Skill.ROOTCRAFT`, rýč v záložce TOOLS 3 (`GearSlot.SPADE`), 4 záhony ve stávajících mapách zóny 3: Stanice 8,
  Pozorovatelna B, Kořenový most, Kmen (`ROOT_NODE` / `ROOT_PATCH` v `cave/Root*.kt`, `GatherSpot.ROOT_NODES`).
- Kořenářův set, koření Křen a Světlý zázvor, 3 jídla, kořeny v Alchymii (kruh II a III), ocenění.
- Art: `tools/skillart/root_art.py` → `gen_root_art.py` → `skills/RootArt.kt`; záhony kreslí `HerbPatchView`.

## 5d. Nástroje světa 3 a ladění Vaření (ADR 0148)
- Hlubinné nástroje (92–100) pro všechny řady, recepty s kořeny z Hlubiny; art v `root_art.py` (`DEEP_TOOLS`).
- Vaření: porce 2 / 3 / 4 / 6 min, +3 % za rank, ⌈8 · rank^1,25⌉ porcí na rank; vylepšení stanic přes všechna koření.

## 5e. Těžba, Kácení a hmyz v Hlubině (ADR 0149)
- 9 míst (42–50, efektivita 300 / 380 / 460): Ražba Řádu za dveřmi Pozorovatelny B (`cave/RootQuarry.kt`, nová lokace se
  třemi žílami), stromy v Táboře na svahu, na Signálním útesu a v Lese pod korunou, hmyz ve Stanici 8, v Lese a v Chrámu.
- Art `tools/skillart/gather3_art.py` → `skills/Gather3Art.kt`; hejna `MinesArt.Bug.CRICKET / GLOWFLY / BLINDBEETLE`.
- Suroviny jdou do sad Hlubiny (ADR 0150): Razičův set, Set mlžného dřevaře, Set světluškáře (kódy 101–112, art `gather3_sets.py`).
- Rybaření v Hlubině (ADR 0151): Inkoustová tůň v Lese, Mělčina u soch a Světlo pod trůnem na Prahu (místa 51–53) + Set tichého rybáře (113–116).
- Sadařství v Hlubině (ADR 0152): Mlžný švestkovník (Tábor na svahu), Výhon Spící (Kořenový most), Lucernovník (Les) – stromy kreslí aplikace (`Gather3Art.orchardTree`) + Set nočního sadaře (117–120).
- Prales Prastarého (ADR 0153): od Archeologie lv 60 portál u lebky v Písečné hrobce → stejné místo před 2000 lety (`cave/AncientJungle.kt`, art `gen_jungle.py`), spící animovaný Prastarý (`gen_prastary.py`, 24 snímků). Archeologie v Pralese: naleziště `dig_9`–`dig_11` (57–59), nálezy 41–55, sady Tehdy a teď / Živý Prastarý, Set poutníka časem 121–124 (kresba `dig_art.py`, `dig_finds.py` → `gen_dig_art.py`).
- README = prezentační stránka repozitáře (banner, nadpisy, karty z `tools/readme/gen_readme_art.py` → `docs/readme/`) a pod ní **celé Privacy Policy beze změny** (odkazuje na ni Google Play); kopie v `PRIVACY.md`. Po změně map stačí spustit generátor znovu.

## 6. Vaření (ADR 0145) – hotové, čeká na doladění čísel
- **Hostinec U Plného kotle v Ozvěně** (`cave/Tavern.kt`, art `tools/mapgen/gen_tavern.py` + `tavern/kitchen_parts.py`):
  8 kuchařských stolů s animacemi (hrnec s naběračkou a bublinkami, plotna, nůž), hostinský Mazánek, dlouhý stůl s jídly.
- **Koření:** 9 běžných + 9 vzácných (od Vaření lv 10; křen a zázvor z ADR 0147), každé povolání má vlastní skupinu. U časových povolání padá
  za hodinu (`Spice.perHour`), u sklizně a archeologie za kus. Padá až po první návštěvě hostince (`SkillStore.tavernKnown`).
- **Pravidla** `pokemon/cooking/Cooking.kt`: 37 jídel (kombinace 1–4 koření), objevování se šancemi, porce, ranky 1–30,
  mouka, stanice 2–8 u Mazánka, vylepšení stanic Oheň / Štěstí / Rychlost, bonusy jídel do soubojů i povolání.
- **UI** `pokemon/cooking/TavernMenus.kt` (stanice, objevovací stůl se siluetami, kuchařka s ranky, Mazánek, stůl),
  `StationTimerView` (odpočet a bar nad stanicí).
- **Debug:** `debug_cook seed|station|finish|book|innkeeper|table` (`table` jen na emulátoru – přepíše ranky).
- Čísla jsou výchozí, Samuel je doladí při hraní (šance koření, recepty, ceny ranků a stanic).

## 6b. Kruhy pasivních bonusů (ADR 0118 a 0125, dodatky)
- `Forge.Passive.ring` / `Alchemy.Passive.ring`: kruh N se odemkne N-tým přetavením / transmutací (`ringOpen`, kontroluje
  i `buyPassive` ve Store). Panel bonusů ukazuje zamčené kruhy s nadpisem „Kruh II · odemkne 2. přetavení“.
- Nové efekty v souboji (`BattleTurns.kt`): `perkMult` (první útok, první zásah, super účinné), `perkAfterHit`
  (krádež života, trny – nikdy nezabijí), `onHitPerk` (jed / popálení při zásahu), `regenPerk`, Nezlomný a Fénix
  v `hurt()` (hláška přes `perkThen`). Odraz stavu: `Alchemy.Bonuses.wardFor(kind)` + `Forge.Bonuses.ward(kind)`.
- Ikony: Výheň 24–38 (`tools/mapgen/forge_icons.py`), Alchymie 21–50 (`tools/skillart/alch_icons.py`, `glass20` + `stamp`).
  Atlasy: `forge_icons.atlas()` a smyčka z `gen_alchemy.py` (stačí přegenerovat jen ikony, staré zůstávají stejné).
- Ceny jsou odhad – doladit podle hraní.

## 6c. Otevřené (stará zadání z 3.–14. 12. jsou hotová, viz ADR 0188–0195 a sekce 0)
- Kruhy bonusů (Výheň, Alchymie) doladit podle Samuelova hraní. Mince a Vaření prošly auditem v ADR 0200.
- Další povolání **nejsou schválená** (Kořenářství je hotové, ADR 0147).
- Samuel rozhodne: ohnivá ještěrka v úvodu pro testery (`TesterIntro`) připomíná známou postavu.
- Marketing: postup traileru v `tools/trailer/README.md` (trailer, storka `story.py`, shorts `shorts.py`).
  Nový trailer `/home/claude/trailer/trailer_v2.mp4` existuje jen v kontejneru, který zanikne – na Disku je kopie
  (id `1_br8LfE-XeiL5w7lRFrzltfhB1EAEm_N`).

## 6d. Trénink „během dne“ (ADR 0154) – hotovo 8. 12.
- Plán dne: otázka „Kdy?“ s volbami 🌤 Během dne (výchozí = žádná hodina) / 🕐 V určitý čas (otevře výběr hodiny).
- Štítek „🌤 BĚHEM DNE“ v týdnu, kardio pilulka „🌤 Během dne“.
- Večerní připomínka `Reminder.NOT_TRAINED` „Ještě jsi necvičil“ (19:00, v Nastavení), `ReminderSchedule.notTrainedNudge`.
- Opraven i `SandTombTest` (naleziště Pralesa dig_9–11 patří do mapy Pralesa). Testy: 935, 0 chyb.

## 6e. Úkoly od Samuela (8. 12.) – zapisování jídla (Samuel si teď jídlo opravdu zapisuje)
1. **Sůl a ještě jedna hodnota** u jídla (např. cukry / nasycené tuky – vybrat se Samuelem). Připravit „gate“,
   aby šly později dát **za paywall**; zatím zdarma pro všechny.
2. **~10 000 potravin a surovin** (dnes ~188 v `nutrition/SnackSeed.kt`, entity `data/SnackEntity.kt`,
   `ConsumedSnackEntity.kt`; čárové kódy přes OpenFoodFacts v `BarcodeProductLookup.kt`). Nutno vybrat zdroj
   dat s licencí, která dovolí přibalit do aplikace (kandidáti: USDA FoodData Central – public domain, ale anglicky;
   OpenFoodFacts – ODbL, české produkty; česká NutriDatabáze – ověřit licenci), české názvy, hledání bez diakritiky.
3. **Rychlé přidání jídla odkudkoli** – dnes jde přidat jen na stránce jídelního plánu. Návrh: tlačítko na hlavní
   stránce nebo plovoucí overlay dostupný všude.
- Stav (ADR 0155): **1 hotovo** (sůl + cukry + nasycené tuky, brána `common/Premium.kt`, zatím zdarma),
  **2 hotovo** (katalog `assets/foods.db`, 16 599 potravin = USDA s ručními českými názvy + Open Food Facts ČR;
  hledání ve Snackách v oddílu „Z katalogu“, offline čárové kódy; postup v `tools/foods/README.md`),
  **3 hotovo** (tlačítko s miskou nahoře vpravo na všech hlavních obrazovkách → `QuickFoodSheet`; dialog porce
  sdílený v `PortionSheet`). Fáze 4 (mikroživiny, Premium) později – jen se Samuelovým souhlasem.
- **ADR 0156 (8. 12.)**: jednotná hlavička panelů (`include_sheet_header` + `common/SheetChrome`, křížek místo tahu),
  Složit jídlo nejde zavřít tahem, nová nabídka Přidat, Zopakovat jídlo s úpravou surovin a vah (`RepeatEditSheet`,
  DB v46: `consumed_snacks.grams/parts`), vlastní surovina ručně nebo z fotky nutriční tabulky (ML Kit + `LabelOcr`).
- **ADR 0157 (8. 12.)**: Historie předělaná (tečky dnů, karta dne, jídla po skupinách, trénink, projekce, rok, symetrie dole).
- **ADR 0158**: Profil – barevné dlaždice cíle s vysvětlením, tělo v panelu, ukládání hned (bez FAB Uložit).
- **ADR 0159**: Trénink – aktivní trénink, zápis série, editor šablony a „Jdu na trénink“ nejdou zavřít tahem;
  tip v Plánu počítá z modelu (`PlanTip`); 1RM na půl kila.
- **ADR 0160**: Snacky – formulář potraviny jen křížkem, „Co jsem snědl“ po jídlech; horní lišta se při scrollu schová.
- **ADR 0161**: „Co jsem snědl“ přepsané – 90 % výšky, scroll, souhrn, karty jídel, mazání se Zpět.
- **ADR 0162 (9. 12.)**: Snacky = mřížka velkých karet (Oblíbené, Nejčastěji, kategorie) místo nekonečného seznamu,
  klepnutí otevře oddíl, zpět vrací na karty; hledání zůstává seznam + katalog. Oblíbené = hvězdička
  (`snacks.isFavorite`, DB v47, Firebase), všude první (`getAllSnacksSmart`), přepnutí jen přes `Favorites.toggle`;
  hvězdička v řádcích (Snacky, rychlé přidání, Složit jídlo), v dialogu porce i v nabídce po podržení;
  katalogová položka se hvězdičkou uloží do špajzky.
- **9. 12. 19:30**: ADR 0167 – energie z etikety pod 50 % maker se ignoruje (`FoodEnergy.labelPlausible`), sken OFF
  vybírá kJ/kcal podle maker, `EnergyRepair` jednou opraví data (Samuelovo „Racio Cornies“ 20 → ~247 kcal). 989 testů.
- **13. 12. večer (v telefonu, 1063 testů)**: ADR 0183 vstup do Makrosvěta (podržení portálu, vykukující Makromon,
  parťák jako brána, přepínač „Herní část“). **ADR 0186 robustní pauza**: jediný stav `training/rest/RestTimer`
  (logika `RestCore` + testy), spouští ho každý `WorkoutRepository.log`, maže konec tréninku; okno tréninku, zápis série
  i mapa jen čtou; notifikace s odpočtem a tlačítky Zopakovat předešlou sérii / +30 s / Upravit, přesný budík na konec
  (bez oprávnění nepřesný), vibruje jednou (`claimAlert`). Ověřeno na emulátoru (+30 s, Zopakovat, Upravit, mapa).
  **ADR 0187 Q6 hotovo celé (1071 testů, ověřeno na emulátoru, v telefonu)**: widgety Voda 1×1 (`WaterWidget`,
  klepnutí = sklenice z Nastavení → Data → Sklenice vody), Rychlé přidání 1×1, Trénink 2×1 (`TrainingWidget` čte
  `RestTimer`: odpočet Chronometer, +30 s, ↻ Znovu, Další série, jinak dnešní trénink), Parťák 2×2 (`PartnerWidget`,
  jen s Herní částí); dlaždice `tiles/WaterTileService` (+1 voda) a `tiles/WorkoutTileService` (Začít / Zpět na
  trénink → `PlanFragment.autoStart()` nebo rozdělaný trénink). Veškerá voda přes `water/WaterLog` (cloud se stejným
  časem). Pozn.: `cmd statusbar click-tile` funguje jen u navázané dlaždice – zkoušet klepnutím v otevřeném panelu.
  **Z předávky 13. 12. tím hotové body 1–6.** Další práce jen se Samuelovým souhlasem.
- **9. 12. noc**: ADR 0166 – v rychlém přidání „＋ Nové“ (`IngredientFormSheet.forLog`: ručně / fotka tabulky, do deníku
  i do špajzky s balením), Moje jídla i s uloženými jídly (šablony MEAL, `MealRepeatRepository.mine`), v editoru
  „Kolik sníš: Celé/½/⅓/¼“ (`MealRepeat.scaleGroups`). 985 testů, ověřeno na emulátoru, v telefonu.
- **9. 12. pozdě večer**: ADR 0165 katalog v5 (`package_g`, `liquid`), výchozí množství `Amounts.default`
  (tekutina 100 ml, balení ≤ 300 g celé, jinak porce/100 g), pilulky množství ve Složit jídlo (`Amounts.presets`);
  rychlé přidání má Moje jídla (`QuickFood.Row.Meal`) a tlačítka Složit jídlo / Zopakovat jídlo. 983 testů.
- **9. 12. večer – vše výše ověřeno buildem (978 testů) i na emulátoru a nahráno do telefonu.** Navíc: pád při otevření
  Trenéra s kamerou (findViewById bral `topBar` z fragment_trainer) opraven – `MainActivity.mainTopBar`;
  ADR 0163 pauza v „Zapsat sérii“ (+ čas na tlačítku Uložit); ADR 0164 **Moje jídla** (karta ve Snackách →
  `MealRepeatSheet(mineOnly = true)`, složená jídla se surovinami, úprava vah a zápis); okraje karet Snacků přes ItemDecoration.
- **9. 12. (bez PC, NEOVĚŘENO buildem)**: katalog v4 bez polských/islandských/maďarských názvů (`POLISH` v build_catalog);
  spodní lišta vždy ukazuje aktuální obrazovku (`syncBottomNav` – dřív po startu svítil PLÁN a klepnutí na něj nic
  nedělalo, totéž po otevření Nastavení/Úspěchů z menu); zpět znovu zavírá boční menu i po prvním „zpět“;
  časy připomínek mají zase rozmezí (ranní 4–12, večerní 16–23:30); smazán mrtvý duplikát `settings/AppSettings` + starých připomínek.
  Trénink (taky bez buildu): křížek u série v tréninku jde vrátit (Snackbar ZPĚT); série s osou/strojem bez váhy
  nejde uložit; „OTHER“ se v deníku/reportu ukazuje jako „Jiný trénink“; konec tréninku nejvýš 10 min po poslední
  sérii (`QuickWorkout.endOf` – pozdní „Hotovo“ natahovalo délku i výdej v energetickém modelu, `WorkoutDao.lastSetAt`);
  editor cviků se při zavření se změnami zeptá; karta „Dnešní trénink“ v Plánu ukazuje, co se dnes opravdu cvičilo.
  Na PC: build + testy, projít Snacky/Složit jídlo (hvězdička), spodní lištu, Nastavení → čas připomínky, trénink
  (smazat sérii + ZPĚT, uložit bez váhy, editor → křížek, Plán s jinou šablonou než v plánu), Makrosvět.
- Zásada panelů: rozdělaná práce = bez madla, `isDraggable=false`, křížek; výběr/prohlížení = tah smí zůstat.

## 7. Kontakt se Samuelem
- Píše česky, často z telefonu nebo z posilovny. Když řekne „začni“, má se pracovat s výchozími hodnotami a hlásit stručně.
- Report na konci: co je hotové, co je potřeba od něj, jestli je to v telefonu. Bez dlouhých výčtů kroků.
- Pracuje paralelně i z jiných chatů – před prací `git fetch` a podívat se na nové commity a tenhle soubor.
- Když se ptá „co dál“, chce návrhy hlavně k obsahu a funkcím aplikace (ne marketing), stručně a očíslované.
