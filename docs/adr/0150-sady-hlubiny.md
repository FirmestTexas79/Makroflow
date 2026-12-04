# 0150 – Sady Hlubiny: Razič, Mlžný dřevař, Světluškář

## Kontext
ADR 0149 přidal devět surovin Těžby, Kácení a hmyzu v Hlubině, ale nešly do žádného receptu. Samuel schválil
(4. 12. 2026) navržené sady a recepty.

## Rozhodnutí
Tři sady o stupeň silnější než sady regionu 2 (ADR 0146), kódy 101–112:

| kus | bonus (region 2 → Hlubina) |
|---|---|
| hlava | +25 % XP, +60 efektivity → **+35 % XP, +100 efektivity** |
| hruď | +25 % XP, +8 % dvojitý kus → **+35 % XP, +12 %** |
| nohy | +25 % XP, +3 h AFK → **+35 % XP, +5 h** |
| boty | +30 % XP, +200 efektivity → **+40 % XP, +300 efektivity** |
| celá sada | +10 % XP, +5 %, +2 h → **+15 % XP, +8 %, +3 h** |

- **Razičův set** (Těžba): Razičská přilba (lumenitový výbrus místo lampy), Razičský kabátec (podšitý tichou rudou),
  Kalhoty s lumenitovými chrániči, Boty s mízovou podrážkou.
- **Set mlžného dřevaře** (Kácení): Kapuce z bledé plsti, Kabát z břízové kůry, Kalhoty z jedlové plsti, Boty z větve koruny.
- **Set světluškáře** (hmyz): Kukla s lucernou, Plášť s cvrččí kapsou, Kalhoty se světelnou stopou, Tiché boty.

Recepty: hlavní surovina vlastního povolání (hlava 300 → boty 460), k tomu suroviny ostatních dvou povolání z Hlubiny,
kořeny z Kořenářství a do bot to nejlepší z regionu 2 (Hvězdná ruda / Dračinec / Skarabeové). Všech devět nových surovin
má teď využití. XP Výroby 520 / 600 / 700 / 860.

Oprava: `GearSet.bonusText` u sad jednoho povolání (Horník, Dřevorubec, Lovec hmyzu) psal „za těžbu, kácení i chytání
hmyzu“ – teď jen „za těžbu“ / „za kácení“ / „za chytání hmyzu“.

Art: `tools/skillart/gather3_sets.py` (ručně po pixelech, 16 × 16) → `gen_gather3_art.py` → `Gather3Art.gear`.
Test: `Region3GatherTest.deepSetsUseTheNewResources`.
