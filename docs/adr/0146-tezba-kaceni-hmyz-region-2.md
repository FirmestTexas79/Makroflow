# 0146 – Těžba, Kácení a Chytání hmyzu v regionu 2

## Kontext
Region 1 má pro Těžbu, Kácení a Chytání hmyzu jen tři druhy (efektivita 10 / 30 / 70). Samuel chce v regionu 2
ke každému povolání tři nové druhy; nové lokace jen tam, kde to dává smysl, jinak do lokací, které už máme.

## Rozhodnutí – Těžba: Rudná štola
- **Nová lokace `ORE_SHAFT` (Rudná štola)** za jeskyňkou v pravé stěně Ozvěnového kaňonu (uzel `jeskynka`, dřív
  místo setkání – setkání zůstala na hnízdě, římse a korytu). Štola je jako interiér zóny 2 (na mapě zóny není,
  ikona Těžby je u jeskyňky v kaňonu). Art `tools/mapgen/gen_shaft.py` (rudý pískovec, `gen_caves.Cave`),
  data `cave/OreShaft.kt`. Tři patra: nakládka, obsidiánový sál, kráter po meteoritu; místa setkání `sut`
  a `hvezdny_prach`, divocí jako v kaňonu a Dolech (úroveň 14–20).
- **Rudy:** Kobaltová (efektivita 110, 900 s, 85 XP), Obsidián (170, 1080 s, 120 XP), Hvězdná ruda (250, 1260 s,
  160 XP). Kódy míst 29–31. Na Kobalt stačí zlatý krumpáč s levelem, na Hvězdnou rudu bonusy ze stromu a vybavení,
  nebo nový nástroj.
- **Obsidiánový krumpáč** (kód 69): síla 280, +30 % XP, +10 % dvojitá ruda, +6 h AFK. Recept: 25 obsidiánu,
  40 kobaltu, 25 javoru, 20 zlata, 4 černé bobule.
- Art (objemový, iconkit): `tools/skillart/gather2_art.py` → `skills/Gather2Art.kt` (rudy 12 × 12, žíly 24 × 20,
  krumpáč 16 × 16). Žíly kreslí aplikace na `GatherLayout.PLACES` (`OreShaft.VEINS`).
- Koření Těžby (sůl, žhnoucí sůl) padá i tady – bere se podle povolání.

## Další kroky
Kácení a Chytání hmyzu – tři druhy do stávajících lokací regionu 2 (dopíše se sem).
