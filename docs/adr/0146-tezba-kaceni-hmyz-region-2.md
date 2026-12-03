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

## Rozhodnutí – Kácení a hmyz: do lokací, které už jsou
Samuel: „Nemusí každé dostat novou lokaci.“ Stromy a hejna jsou překryvy nad stávajícími mapami (mapy se
nepřegenerovávaly, jen přibyly uzly, hrany a oblasti klepnutí – i v generátorech `gen_*.py`).

| povolání | druh | efektivita | kde |
|---|---|---|---|
| Kácení | Popelavý jasan → Jasanové poleno | 110 | Popelavá pláň, trávník u lampy (`strom_jasan`) |
| Kácení | Bahenní cypřiš → Cypřišové poleno | 170 | Bludná bažina, vpravo od věže (`strom_cypris`) |
| Kácení | Dračinec → Dračí dřevo | 250 | Ozvěnový kaňon, římsa vpravo dole (`strom_dracinec`) |
| Hmyz | Popelová můra | 110 | Popelavá pláň, levá lampa (`hmyz_mury`) |
| Hmyz | Mlžná vážka | 170 | Mlžné jezero, nad vodou u rákosí (`hmyz_vazky`) |
| Hmyz | Hvězdný skarabeus | 250 | Písečná hrobka, u sloupu vpravo (`hmyz_skarabeove`) |

Časy a XP jako u rud (900 / 1080 / 1260 s, 85 / 120 / 160 XP), kódy míst 32–37.
- **Obsidiánová sekera** (kód 70) a **Kobaltová síťka** (kód 71): síla 280, +30 % XP, +10 % dvojitý kus, +6 h AFK.
  Sekera z obsidiánu, kobaltu, jasanu a cypřiše; síťka z kobaltu, cypřiše, můr a vážek.
- Stromy 24 × 32 a polena v `gather2_art.py`; hejna kreslí `cave/SwarmFxView.kt` (mušky z `MinesArt`, nové druhy
  MOTH, DRAGONFLY, SCARAB). Popelavá pláň teď volá `placeGatherSpots()`.

## Sady oblečení regionu 2
Horníkův set (kódy 72–75), Dřevorubcův set (76–79) a Set lovce hmyzu (80–83) – stejné bonusy jako ostatní sady
povolání (klobouk +25 % XP a +60 efektivity, hruď +25 % XP a +8 % dvojitý kus, nohy +25 % XP a +3 h AFK,
boty +30 % XP a +200 efektivity; celá sada navíc +10 % XP, +5 % dvojitý kus, +2 h AFK). Recepty z nových surovin
povolání + zbytek regionu 2 (ryby, ovoce, byliny, jantar) + zlato a suché listy z regionu 1.
Art kreslený po pixelech: `tools/skillart/gather2_sets.py` (přilba s karbidovou lampou, kazajka s kšandami,
kalhoty s chrániči, okované boty; kostkovaná čepice, flanelová košile, plátěnky, šněrovací boty; tropická helma
se síťkou, vesta s lahvičkami, pumpky, boty s návleky). Nástroje regionu 2 jsou taky kreslené po pixelech
(`gather2_art.py`, sekce NÁSTROJE).

