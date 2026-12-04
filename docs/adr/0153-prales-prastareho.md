# 0153 – Prales Prastarého: portál z Písečné hrobky 2000 let zpátky

## Kontext
Archeologie má zatím jen Písečnou hrobku (region 2). Samuel (4. 12. 2026) chtěl pro ni novou lokaci v regionu 2:
po určitém levelu se v písku otevře portál a hráč se ocitne na stejném místě před 2000 lety – ne poušť, ale džungle.
Spící tvor (Prastarý, jehož lebka leží v hrobce) s lehkou animací jako Bůh.

## Rozhodnutí – 1. etapa (lokace, portál, Prastarý)
- **Portál**: v hrobce nový uzel `portal` u lebky Prastarého (hrana z `dig_8`). Pod Archeologií lv 60 jen text,
  od lv 60 se tu točí písečný vír (`SandVortexView`) a klepnutím se projde (`TimeVortexScene` – vír písku → listí).
- **Prales** (`AncientJungle`, `BiomeType.ANCIENT_JUNGLE`, zóna 2, bez setkání): stejný půdorys jako hrobka –
  vodopád místo štěrbiny, chýše s obětinami a doutnajícím ohništěm, obří kapok s čárkami v kůře, celý chrám
  s modrými glyfy, stojící stéla, řeka s kamenným mostem místo Prašné rokle, otevřené dveře do skály.
  Lidé tu jsou, ale nikdy je nevidíme – jen stopy. Zpátky kruhem menhirů s pískem (`pr_portal`).
- **Prastarý** spí vlevo dole tam, kde v budoucnu leží lebka: 228 × 146, 24 snímků (`prastary_sheet.png`,
  `tools/mapgen/gen_prastary.py`, SDF raymarching jako Trpitel) – pomalý dech (hrudník, pára z nozder při výdechu),
  cuknutí ocasu, jednou za cyklus pootevře jantarové oko (snímek 19 drží 900 ms). Baculatý (klenutý hřbet, bříško přetéká po zemi), spokojeně zvednutý koutek tlamy se zuby jako na lebce a na
  rohu sedí ptáček, který pokyvuje hlavou a při otevření oka se přikrčí. Klepnutí = náhodná věta.
- `JungleFxView`: proudící vodopád, odlesky na řece, dým z ohniště, padající listí, motýli, pyl.

## 2. etapa (další commit)
Naleziště `dig_9`–`dig_11` (300 / 380 / 460), tři suroviny, 15 nálezů a set poutníka časem.

Testy: `AncientJungleTest`, `WalkGridTest`, `LocationTransitionsTest`.
