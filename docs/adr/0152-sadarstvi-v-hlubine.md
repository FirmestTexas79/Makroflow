# 0152 – Sadařství v Hlubině a Set nočního sadaře

## Kontext
Sadařství končilo ve Ztichlém sadu na 120 (Banánovník), Hlubinný česák (ADR 0148) má sílu 280. Samuel vybral
(4. 12. 2026) Sadařství jako další povolání pro stejný balík jako ADR 0149–0151.

## Rozhodnutí
Tři ovocné stromy (kódy 54–56, 300 / 380 / 460, 1 440 / 1 620 / 1 800 s, 200 / 240 / 285 XP):

| strom | ovoce | lokace |
|---|---|---|
| Mlžný švestkovník | Mlžná švestka | Tábor na svahu – za lávkou přes kořen, pod kuchyní |
| Výhon Spící | Kořenová hruška | Kořenový most – strom roste z okraje kořene nad propastí |
| Lucernovník | Lucernka | Les pod korunou – u Luceren („lucerny nikdo nevěšel, jen dozrály“), měřítko 2,5 |

V Hlubině stromy nejsou v mapě – kreslí je aplikace (`Gather3Art.orchardTree`, 32 × 40 jako stromy v sadu přes
`GearArt.spot`), ovoce na nich dál kreslí `OrchardFruitView` a cedulka `OrchardSignView`. `FruitArt.tiny` bere
ovoce z Hlubiny z `Gather3Art.tiny` (6 × 7, květ → malé zelené → nalévá se → zralé).

**Set nočního sadaře** (kódy 117–120, bonusy jako ostatní sady Hlubiny): Slaměný klobouk (chomáčky mlhy na krempě),
Zástěra s kapsou na švestky, Kalhoty s kořenovými záplatami, Boty se svítícími tkaničkami. Recepty: ovoce z Hlubiny +
suroviny ostatních povolání v Hlubině + kořeny, do bot banány.

Testy: `Region3GatherTest` (místa 42–56, sady 101–120), `WalkGridTest` (Kořenový most), `OrchardTest` hlídá jen sad.
