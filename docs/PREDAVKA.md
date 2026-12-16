# Předávka pro další chat (stav k 3. 12. 2026; novější stav je v posledních ADR 0155–0169)

> **Pro nový chat:** přečti tenhle soubor celý a pak `docs/adr/0145-vareni-hostinec.md`. Samuelovi odpovídej
> česky, texty v aplikaci a ADR piš česky. Stav odpovídá commitu, který tenhle soubor naposledy změnil (`git log -1 -- docs/PREDAVKA.md`).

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
5. **Žádná nová povolání ani funkce bez jeho výslovného souhlasu.** Odsouhlasil Bylinkářství, Vaření a Kořenářství.
   O dalších se jen mluvilo, **nejsou schválená**. Nejdřív návrh a diskuse, pak práce.
6. Hotové věci vyzkoušet (testy + emulátor) a **nahrát do telefonu**, když je připojený.

## 3. Pracovní postup
### Dvě prostředí
- **Cloudový kontejner chatu**: repo v `/home/claude/makroflow`, tady se píše kód a generuje art (Python).
  Android SDK tu není, build ani testy tu neběží.
- **Samuelovo PC (Windows)**, přes propojení s počítačem (nástroj PowerShell na zařízení): složka
  `C:\Users\matas\AndroidStudioProjects\Makroflow1`. Tady build, testy, emulátor a telefon.

### Commit a push (kontejner → PC)
Push z kontejneru končí 403, proto se změny posílají jako patch přes PC:
```bash
cd <repo v kontejneru> && git add -A && git commit -m "zpráva" && git format-patch -1 --stdout > /mnt/user-data/outputs/<NOVÉ_JMÉNO>.patch
```
- Patch přenést na PC (zápis souboru přes propojení) do `build\<NOVÉ_JMÉNO>.patch` – **jméno vždy nové**, jinak se může
  použít starý patch se stejným jménem (pak `git am --abort`).
- Na PC: `git am build\<jméno>.patch`, build + testy, a když projde: `git push origin HEAD:master`.
- Kontejner pak srovnat s originem (`git fetch` + reset jen v kontejneru, nikdy na PC).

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
**Naposledy: 978 testů, 0 chyb.**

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
- `MainActivity`: `debug_tester_intro`, `debug_exercise`, `debug_peek`, `debug_portal`,
  `--ei debug_rest_left N` (pauza, ze které zbývá N s – i v `MakromonMapActivity`).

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

## 5. Co je hotové (vše v telefonu)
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

## 6c. Otevřené
- Doladit čísla Vaření a kruhů bonusů podle Samuelova hraní.
- Zóna 3: ikony a popisky na emulátoru ověřené jen u kompasu (emulátor tam nebyl) – ověřit ve hře.
- Další povolání **nejsou schválená** (Kořenářství je hotové, ADR 0147).
- **16. 12. – čeká na PC (Samuelův souhlas s variantou a):** ADR 0195 Domov s trofejemi za osobní rekordy. Commit
  v kontejneru, testy `TrophiesTest` prošly samostatným kotlinc, celý build ne. Hotové jsou:
  - pokoj `HOME` (`gen_home.py`, `cave/Home.kt`);
  - trofeje z deníku (`pokemon/home/Trophies.kt`);
  - oslava s XP pro parťáka, truhla → Kapsa.
  Na PC: build + `HomeTest`, `TrophiesTest`, `ExitMarkersTest`, `WildRulesTest`. Pak emulátor:
  `--es debug_biome HOME --es debug_home reset`, s pár sériemi v deníku, aby byl rekord. Nakonec push a telefon.
- **14. 12. – čeká na PC:** ADR 0188 (zápis série na jednu obrazovku, štítky jako dlaždice) je jen commit
  v kontejneru, nesestavené – build, emulátor (i s běžící pauzou), pak push a telefon.
- **14. 12. – HOTOVO (ADR 0189, viz tam):** Louka i Město kreslí vlastní generátory (`gen_meadow.py`,
  `gen_town.py`), Město je `town.png` v poměru telefonu. Původní zadání:
- **14. 12. – Louka a Město překreslit (Samuel):** `res/drawable/meadow.png` (688 × 1536) je obrázek z Gemini
  s vodoznakem (hvězdička vpravo dole) – v traileru na Instagramu to celé aplikaci dává nálepku „AI“.
  `res/drawable/poketown.webp` (384 × 624, Město) taky není z našich generátorů a připomíná známou hru.
  Obě překreslit generátorem ve stylu zbytku světa (`tools/mapgen`, vzor Ozvěna `city/gen_city.py`,
  hostinec `gen_tavern.py`), **stejné rozložení** – body `MEADOW_GRAPH` / `TOWN_GRAPH` v BiomeRegistry
  (normalizované souřadnice), vchod do Krypty (`town/crypt_entrance.py`), záhony, stůl, strom, most do hor.
  Navázané: miniatury `assets/zone/MEADOW.png`, `TOWN.png`, `head_*.png` (gen_zone.py), úvodní průlet
  `IntroFlyoverView` (meadow + poketown), cutscény a nástroje traileru.
- **14. 12. večer – HOTOVO, v telefonu (1080 testů):** ADR 0190 souboj ve stylu Makrosvěta a česky (dřevěné panely,
  kostky ÚTOK/TÝM/KAPSA/ÚTĚK, písmo s diakritikou, `MoveNames` = české názvy všech útoků, klíče v datech beze změny),
  útěk z divokého souboje 60–100 % (dřív GB vzorec s přetečením ~24 %), Gudwin bez „Town/Meadow“.
  ADR 0191 první spuštění: oprávnění po úvodu, offline volba se pamatuje, karta „Nastav si profil“, Přehled dne
  se obnoví po zápisu jídla, zpět → Přehled dne, Gudwinova prohlídka po úvodním letu.
  **Otevřené (Samuel rozhodne):** ohnivá ještěrka v úvodu pro testery (`TesterIntro`) silně připomíná známou postavu;
  řazení katalogu jídel („kure“ → nahoře párky).
- **14. 12. – HOTOVO (17:45):** nový trailer (Reel s popiskem, hledáme testery) a storka naplánované v Metricoolu
  (Instagram makroflow, Story 17:45, Reel 17:46). Soubory na Disku ve složce „Makro“:
  `Makroflow_trailer_2026-12-14.mp4` (zmenšený 2 průchody na 800 kb/s, 6,9 MB – **konektor Google Drive bere
  jen soubory do ~7 MB**, delší videa vždy přeenkódovat) a `Makroflow_story_2026-12-14.mp4`; oba „kdokoli s odkazem“.
  Samuel smaže starou storku/příspěvek s vodoznakem. Storka: `tools/trailer/story.py`.
- *(původní zadání)* **14. 12. – čeká na PC, pak marketing (Samuel):** po ověření nové Louky a Města v emulátoru natočit znovu
  klipy traileru se starými mapami (`m_TOWN`, `rec1`, `rec2`, `rec4` podle obsahu, screenshot `shots/meadow.jpg`),
  přerenderovat trailer (`tools/trailer`, README) a storku ve stylu té staré („NOVÝ TRAILER · Jídlo a trénink
  hýbou hrou · Podívej se na profil · telefon s trailerem · HLEDÁM TESTERY“), nahrát přes Metricool
  **jako Story i jako příspěvek (Reel) na účet makroflow**; Samuel pak sám smaže starou verzi s vodoznakem.
  Média (videa, fotky) se předávají přes **Google Disk, složka „Makro“** (Samuelovo pravidlo) – Metricool je
  odtud stáhne; konektor Google Drive v Claude musí být připojený.
- **Marketing (Samuel, 14. 12.):** Instagram „makroflow“ přes Metricool a Vercel. Vercel je v Claude připojený
  (účet firmesttexas79, tým `team_zNvTe3pVfMWyoKlMt9bM2OpI`, projekty `macroflow-web`, `the-last-sweep`,
  `emgt-nap`; web `macroflow-web-six.vercel.app`). Metricool připojený: značka `7441160` („mad.sam_“,
  časové pásmo Europe/Prague) s Instagramem a TikTokem `makroflow`, YouTube kanálem a Facebook stránkou.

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
