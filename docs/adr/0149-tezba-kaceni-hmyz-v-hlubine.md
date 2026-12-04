# 0149 – Těžba, Kácení a Chytání hmyzu v Hlubině (Ražba Řádu)

## Kontext
Samuel schválil (4. 12. 2026): „Těžba a Kácení, Lov hmyzu – u každého povolání musí být tři nové resources, plus
můžeš klidně vytvořit novou lokaci.“ Region 2 (ADR 0146) skončil na 250 (Hvězdná ruda, Dračinec, Skarabeové)
a Hlubinné nástroje (ADR 0148) mají sílu 380.

## Rozhodnutí
Devět nových míst (kódy 42–50), u každého povolání stejné stupně: potřebná efektivita 300 / 380 / 460,
1 440 / 1 620 / 1 800 s na kus, 200 / 240 / 285 XP (≈ 500 → 570 XP/h, plynule nad regionem 2).
Hlubinný nástroj (380) stačí na prostřední místo, na nejtěžší je potřeba ~lv 41 nebo bonusy stromu / sady.

| povolání | místo | surovina | lokace |
|---|---|---|---|
| Těžba | Tichá žíla | Tichá ruda | **Ražba Řádu** (nová) – výklenek u vozíku |
| Těžba | Lumenitová žíla | Lumenit | Ražba Řádu – svítící výklenek za výztuží |
| Těžba | Mízová žíla | Mízový krystal | Ražba Řádu – čelba, kudy prorazil kořen |
| Kácení | Bledá bříza | Poleno bledé břízy | Tábor na svahu |
| Kácení | Mlžná jedle | Poleno mlžné jedle | Signální útes (nad propastí) |
| Kácení | Větev koruny | Větev koruny | Les pod korunou (spadlá větev, měřítko 2,5) |
| Hmyz | Betonoví cvrčci | Betonový cvrček | Stanice 8 |
| Hmyz | Mlžné světlušky | Mlžná světluška | Les pod korunou (měřítko 2,5) |
| Hmyz | Slepí brouci | Slepý brouk | Chrám Lumenců |

**Ražba Řádu** (`ROOT_QUARRY`, `cave/RootQuarry.kt`, `tools/mapgen/gen_quarry.py`, 176 × 352): za zamčenými dveřmi
Pozorovatelny B (`pb_dvere`). Řád tu razil štolu, našel Lumenit („NEHLÁSIT NAHORU“) a ražbu zastavil, když na konci
prorazil kořen. Mízový krystal u jeho paty tepe jednou za hodinu – to je ťukání, které bylo slyšet přes dveře.
Pečeť dveří teď praskla (nový text `RootQuarry.DOOR_TEXT`), dveře vedou dovnitř. Setkání DUCH / ZEMĚ, levely 24–28
jako Pozorovatelna. Na mapě zóny není samostatně – ikona Těžby u dveří Pozorovatelny (jako Rudná štola v kaňonu).

## Technicky
- `GatherSpot.REGION3_NODES` → `openGatherSpot`; uzly v `ACTION_NODES` map, `tapAreas`, pata / střed v konstantách map
  a `GatherLayout.PLACES` (+ `imageSize` pro 5 lokací); `placeGatherSpots()` nově i v Táboře na svahu, Signálním útesu,
  Lese pod korunou a Chrámu.
- Hejna: `MinesArt.Bug.CRICKET` (poskakují, nesvítí), `GLOWFLY` (pomalu dýchají), `BLINDBEETLE` (slabě fialové).
- Art: `tools/skillart/gather3_art.py` → `gen_gather3_art.py` → `skills/Gather3Art.kt` (suroviny 12 × 12, žíly 24 × 20,
  stromy 24 × 32); `GearArt.spot` / `resourceIcon` zkouší Gather3Art před Gather2Art.
- Nové uzly jsou zapsané i v gen_*.py (station8, slope_camp, signal, temple, crown_forest), mapy se nepřegenerovaly.
- Testy: `Region3GatherTest`, `WalkGridTest` (uzly Hlubiny na průchozí ploše).

## Otevřené
Nové suroviny zatím nemají využití v receptech (sady / nástroje pro Hlubinu) – navrhnout Samuelovi.
