# 0120 – Rybaření: řeka v Ozvěnovém kaňonu (region 2, povolání 2/3)

**Stav:** přijato · **Datum:** 2026-11-28

## Kontext
Region 2 má Sadařství (ADR 0119), Rybaření, Archeologii a minihru Alchymie. Rybaření má mít aspoň tři místa, každé
s jinou šancí na tři druhy ryb, a vzdálenější místa mají chtít vyšší efektivitu.

## Rozhodnutí
- `Skill.FISHING` – sběrná AFK dovednost jako ostatní (efektivita prutu + level + strom), strom ze šablony
  (Rybář I–III, Pevné zápěstí, Plný vezírek, Noční nástraha, Mistr rybář; synergie „Červi z kompostu“ → Pěstování).
- **Řeka**: suché koryto pod visutým mostem je teď tekoucí řeka (`gen_canyon.py`) – vlevo mělčina s písčitým dnem,
  uprostřed peřeje s pěnou a kameny, vpravo hluboká tůň; pod mostem brod z plochých kamenů (cesta dál zůstává průchozí).
  Uzel `koryto` se přesunul na břeh.
- **Tři rybářská místa** (`GatherSpot` 14–16) s tabulkou úlovků `catchTable` (%):
  Mělčina (efektivita 10, 240 s, 12 XP): okoun 80 / pstruh 15 / lipan 5;
  Peřeje (40, 480 s, 30 XP): 55 / 35 / 10; Hluboká tůň (90, 840 s, 70 XP): 30 / 30 / 40.
  Hotové kusy se při výběru rozdělí podle šancí (`Gathering.split`); texty ukazují všechny ryby („3× okoun, 1× pstruh“).
  Ostatní sběrná místa mají `catchTable` = jen jejich surovina.
- **Ryby**: Kaňonový okoun, Ozvěnový pstruh, Duhový lipan (ikony 12 × 12 ručně po řádcích, `region2_gear.py`).
- **Prut** (`GearSlot.ROD`, záložka TOOLS 2): starý bambusový visí na zábradlí mostu (dostaneš ho u prvního místa),
  měděný / stříbrný / zlatý: kov + dřevo + ryby + ovoce na návnadu.
- **Rybářský set**: Rybářský klobouk, Rybářská vesta, Brodicí kalhoty, Brodicí boty – ryby + ovoce + suroviny regionu 1.
- Na vodě `FishingSpotView`: kroužky; při rybaření splávek, který se pohupuje a před úlovkem škube (záběr), vlasec ke břehu.
- **Grafika** nástrojů a vybavení regionu 2 (i česáků a Sadařova setu z ADR 0119) se kreslí sadou `tools/skillart/iconkit.py`:
  rampy 5–6 odstínů s posunem barvy, objemové stínování dílů, odlesky, tmavé linky mezi díly a obrys (styl referenčních
  RPG ikon vybavení).

## Dodatek (2026-11-29): každé místo v jiné lokaci
Místa nemají být tři vedle sebe v jedné řece, ale ve třech lokacích (a druhé místo na kamenech v peřejích navíc
spouštělo souboj – oblast klepnutí uzlu `koryto` překrývala peřeje i brod). Proto:
- **Mělčina** (`SHALLOWS`, 14) zůstává v Ozvěnovém kaňonu; řeka s peřejemi a tůní je dál jen kulisa.
  Oblast klepnutí `koryto` je teď malá a leží na suchém břehu pod řekou.
- **Rybník v parku** (`PARK_POND`, 15, dřív Peřeje): Ozvěna vlevo dole – rybník s dřevěnou lávkou od uličky, vrbou,
  lavičkou, rákosím a lekníny (dům, který tam stál, ustoupil). 55 / 35 / 10, efektivita 40.
- **Molo** (`LAKE_PIER`, 16, dřív Hluboká tůň): konec dlouhého mola na nové lokaci Mlžné jezero (ADR 0122).
  30 / 30 / 40, efektivita 90.
- Kódy 15 a 16 zůstaly, takže rozběhnuté rybaření se po aktualizaci jen přestěhuje.
- Starý prut dostaneš u prvního místa, kam dojdeš – text se liší podle místa (most, lavička, rybář Merrin).
