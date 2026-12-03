# Předávka pro další chat (stav k 3. 12. 2026)

> **Pro nový chat:** přečti tenhle soubor celý a pak `docs/adr/0145-vareni-hostinec.md`. Samuelovi odpovídej
> česky, texty v aplikaci a ADR piš česky. Poslední commit při psaní: `b961653`.

## 1. Projekt
- **Makroflow**: Android aplikace (Kotlin, balíček `cz.uhk.macroflow`), repo `FirmestTexas79/Makroflow`, větev `master`.
- Dvě části: **fitness** (trénink, plán, makra) a **hra** (Makromoni, mapa, povolání v Idleon stylu, minihry).
- Každé větší rozhodnutí má ADR v `docs/adr/` (číslované, česky). Nové = další číslo (teď poslední **0145**).

## 2. Samuelova pravidla (dodržovat vždy)
1. Na jeho PC **nikdy `git reset` (hlavně `--hard`)**, žádné přepisování historie. Aktualizace jen
   `git fetch origin master; git merge --ff-only origin/master`.
2. **Jednu věc dotáhnout celou**, než se začne další.
3. **Pixel art vždy objemový a detailní** (světlo zleva shora, rampy s posunem odstínu, odlesky, tmavý obrys).
   Plochý art odmítá. Napoprvé má být dobrý.
4. **Měřítko pixelů jednotné**: interiéry 176 × 352 jako kovárna a Věž, ikony předmětů 12 × 12, ikony dovedností 16 × 16.
5. **Žádná nová povolání ani funkce bez jeho výslovného souhlasu.** Odsouhlasil Bylinkářství a Vaření. O dalších
   (např. Kořenářství) se jen mluvilo, **není schválené**. Nejdřív návrh a diskuse, pak práce.
6. Hotové věci vyzkoušet (testy + emulátor) a **nahrát do telefonu**, když je připojený.

## 3. Pracovní postup
### Dvě prostředí
- **Cloudový kontejner chatu**: repo v `/home/claude/makroflow`, tady se píše kód a generuje art (Python).
  Android SDK tu není, build ani testy tu neběží.
- **Samuelovo PC (Windows)**, přes propojení s počítačem (nástroj PowerShell na zařízení): složka
  `C:\Users\matas\AndroidStudioProjects\Makroflow1`. Tady build, testy, emulátor a telefon.

### Commit a push (kontejner)
```bash
cd /home/claude/makroflow && git add -A && git commit -m "zpráva" && git push origin HEAD:master
```

### Build a testy (PC, PowerShell)
```powershell
cd C:\Users\matas\AndroidStudioProjects\Makroflow1
git fetch -q origin master; git merge --ff-only origin/master
$env:JAVA_HOME='C:\Program Files\Android\Android Studio\jbr'
# build trvá 1–2 min: spouštět na pozadí, ať nástroj nevyprší
Start-Process cmd -ArgumentList '/c gradlew.bat testDebugUnitTest assembleDebug --console=plain > build_test.log 2>&1' -WindowStyle Hidden
# pak: Get-Content build_test.log -Tail 3  a  Select-String build_test.log -Pattern "^e: |FAILED"
```
Počet testů: sečíst `tests` / `failures` / `errors` v `app\build\test-results\testDebugUnitTest\*.xml`.
**Naposledy: 899 testů, 0 chyb.**

### Zařízení
- adb: `$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe`, **vždy s `-s`**:
  - emulátor `emulator-5554`
  - telefon `58181FDCH000ZH`
- Emulátor: `emulator.exe -avd Makroflow_Test -no-window -no-audio -no-boot-anim -no-snapshot-save`.
  Vypnout: `adb -s emulator-5554 emu kill`.
- Instalace: `adb -s <zařízení> install -r app\build\outputs\apk\debug\app-debug.apk`.
- Screenshot:
  1. `adb shell screencap -p /sdcard/s.png` a pull do `build\shots\NAZEV.png`.
  2. Přenést do kontejneru (staging souborů z PC, objeví se v `/mnt/user-data/uploads/Makroflow1/build/shots/`).
  3. V kontejneru zmenšit (PIL) a prohlédnout.
- Souřadnice ťuknutí měřit ze screenshotu (displej 1280 × 2856; na mapě ~12 px na art px, kamera se posouvá).

### Debug extra (jen debug build)
- `MakromonMapActivity` (`am start -n cz.uhk.macroflow/.pokemon.MakromonMapActivity --es …`):
  - `debug_biome SWAMP|SAND_TOMB|OZVENA|TAVERN|…`
  - `debug_journal AWARDS|tree|SKILLS`
  - `debug_dig DIG_*`, `debug_saria FINDS|SELL|CRATES|RESTORE`, `debug_arch_seed 1`
  - **Vaření:** `debug_cook seed|station|finish|book|innkeeper|table` (`table` dá všem jídlům ranky 1–30 – jen emulátor!). `seed` dá 12× každé koření a otevře stanici 1;
    `finish` dokončí objevování na stanici 1.
- `MainActivity`: `debug_tester_intro`, `debug_exercise`.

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

## 5. Co je hotové (posledních pár dní, vše v telefonu)
| ADR | obsah |
|---|---|
| 0141 | šablony B se střídáním cviků; MACHINE_BOTH ukládá celkovou váhu (migrace DB 43→44); rychlejší historie |
| 0142 | archeologie: rarita „? ? ?“ až do vykopání, 8 scén vykopávek podle naleziště, Saria má záložky a platbu Střepy/🪙 |
| — | kompas Zóny 3 posunut na [980,1000] |
| 0143 | stránka Plán přepracovaná (PowerWeekView + DayPlanSheet) |
| 0144 | Bylinkářství v Bludné bažině (srp, 4 trsy bylin, Bylinkářův set, strom, ocenění, byliny v Alchymii) |
| 0145 | **Vaření – fáze 1** (níže) |

## 6. Vaření (ADR 0145) – aktuální práce
### Hotovo: fáze 1 (commity `e75bba9`, `b961653`)
- **Hostinec U Plného kotle v Ozvěně:** okrový dům vedle brány, uzel `hostinec`.
  - Exteriér: `tools/mapgen/city/city_parts.py` → `tavern()`, `tavern_sign()`.
  - Interiér: `tools/mapgen/gen_tavern.py` + `tavern/tavern_parts.py` → `tavern.png` a překryvy
    `tavern_fire_0..3`, `tavern_pot_0..1`, `tavern_cover`.
  - Kotlin: `pokemon/cave/Tavern.kt`.
  - Obsah: 8 kamen ve 2 řadách, hostinský **Mazánek** (Makromon Gudwin), dlouhý stůl u pravé zdi.
- **Koření** = `Resource.SPICE_*` (`spice_*`), ikony v `tools/skillart/cook_art.py` → `gen_cook_art.py` → `CookArt.kt`.
  Padá v `SkillStore.claimActivity` (za kus, v Archeologii za nález) a při sklizni (kmín; `rollSpice`).
- **Pravidla:** `pokemon/cooking/Cooking.kt` (enum `Spice`, enum `Dish` – 24 jídel, kandidáti, váhy, ceny, časy).
  Test: `CookingTest`.
- **Stav:** `pokemon/cooking/CookStore.kt`, klíče:
  - `cook_stations`
  - `cook_st{i}_mode|mask|dish|since|sec`
  - `cook_rank_{kód}` (0 = neobjeveno)
- **UI:** `pokemon/cooking/TavernMenus.kt`:
  - stanice (výběr 1–4 koření, šance na nový recept, průběh, „Zvednout pokličku“, zrušení vrátí koření)
  - odkrytí receptu
  - Kuchařka
- **V aktivitě:** `placeStations()`, `openStation()`, `onInnkeeper()`, `openCookbook()`.
- **Dovednost:** `Skill.COOKING` se stromem I i II; efekty `DiscoverSpeed`, `CookSpeed`, `SpiceFind`, `RecipeLuck`.
- **Ověřeno na emulátoru:** Sůl → Chléb, +25 XP Vaření.

### Rozhodnuto 3. 12. (Samuel)
- Kombinace koření nechal na nás; první jsou ze soli, pepře a kmínu, později „spešl“ koření → 8 vzácných koření
  (od levelu 10 Vaření) a 10 nových jídel (34 celkem), tabulky v ADR 0145.
- Každé povolání má vlastní skupinu koření (běžné + vzácné), jinde nepadá. Pepř přešel na Kácení, skořice do sadu.
- Vylepšení stanic za přebytečné koření: Oheň a Štěstí hotové (`Cooking.Upgrade`, klíče `cook_st{i}_fire|luck`),
  Rychlost až s vařením porcí.
- Fáze 2 hotová s výchozími čísly (ADR 0145, „Fáze 2“) – Samuel je doladí při testování.
- Fáze 3 hotová: ikony jídel, podtácky, stůl na mapě i zblízka, bonusy zapojené do hry, ocenění (ADR 0145, „Fáze 3“).
- Vaření je tím celé; další povolání / funkce jen po Samuelově souhlasu.

### Další postup (až Samuel potvrdí)
- **Fáze 2:**
  - vaření porcí na stanici (`Mode.COOK`, AFK se stropem hodin)
  - ranky 1–30 (porce na rank `⌈10·rank^1.35⌉` + suroviny)
  - nákup stanic 2–8 u Mazánka (mince + suroviny + level 3/6/10/15/20/25/30)
  - „Vařit na všech“
  - mouka
- **Fáze 3:**
  - dlouhý stůl s jídly na podtáccích (6 barev × 5 stupňů zdobení: hliněný → měděný → stříbrný → zlatý →
    nefritový → ametystový), ikony 24 jídel
  - bonusy jídel zapojené do hry
  - ocenění, kontrola cloudu
- Jeden detail: v hostinci překrývá levý HUD stanici 1 (kamera). Zatím se to neřešilo.

## 7. Kontakt se Samuelem
- Píše česky, často z telefonu nebo z posilovny. Když řekne „začni“, má se pracovat s výchozími hodnotami a hlásit stručně.
- Report na konci: co je hotové, co je potřeba od něj, jestli je to v telefonu. Bez dlouhých výčtů kroků.
