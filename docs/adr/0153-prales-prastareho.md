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

## 2. etapa – archeologie v Pralese
Tři varianty: A) vlastní systém nalezišť jen pro prales (duplikace), **B) rozšířit systém hrobky** (stejná mechanika,
nejmenší diff), C) běžná sběrná místa bez nálezů (ztrácí smysl archeologie). Zvolena **B**.
- Naleziště navazují na Srdce hrobky (`DigSites.ALL` podle kódu → odkrývají se stopou a sondou jako v hrobce):
  57 **Břeh řeky** (`dig_9`, 300, Hliněná tabulka), 58 **Obětní jáma u chrámu** (`dig_10`, 380, Pečetní váleček),
  59 **Pod bokem Prastarého** (`dig_11`, 460, Hvězdné sklo). Tempo 960 / 1080 / 1200 s, XP 140 / 170 / 205,
  prospektorování 700 / 850 / 1000 Střepů. Sonda nad uzlem jako v hrobce (`SandTomb.PIT_DY`).
- Aktivita: `AncientJungle.DIG_NODES` → `onDigSite`, dig ticker a obnova sond běží v hrobce i v Pralese,
  `ArchMenus.where` říká „v hrobce …“ / „v Pralese za portálem …“.
- 15 nálezů (41–55) – věci z doby, kdy byly nové: malovaný oblázek, čerstvá destička, nová měděná mince, vrš,
  šupina; kadidlo, obětní miska, pečeť kronikáře, lapisové oko, hvězda z dlaně; obroušený dráp, vajíčko z hřbetu,
  ztracený zub (ten, co chybí v Čelisti), sklo z výdechu, kronika nádechů. Kostra Prastarého (vzkříšení) se nemění.
- Stopa z Srdce hrobky do Pralese se dá až od Archeologie lv 60 (dřív by vedla k neexistujícímu portálu);
  hráči, kteří už mají v Srdci 3 vykopávky, ji dostanou dodatečně (`ArchStore.backfillClues`). Deník: sekce „Z Pralesa“.
- Sady nálezů: **Tehdy a teď** (stará + nová mince, stará + čerstvá destička) a **Živý Prastarý**.
- **Set poutníka časem** (121–124, kresba `tools/skillart/dig_art.py`): +35 / 35 / 35 / 40 % XP za archeologii
  a +100 efektivity / +12 % dvojitý kus / +5 h AFK / +300 efektivity, celý set +15 % XP, +8 %, +3 h.
  Recepty: suroviny z Pralese + hrobka + Hlubina. Výroba 520 / 600 / 700 / 860 XP.

## Zvuk
ElevenLabs (Sound Effects v2): smyčka `amb_jungle` (hmyz, ptáci, vzdálený vodopád, řeka; 30 s, loop), `sfx_time_vortex`
(vír písku → listí, při průchodu portálem oběma směry) a `sfx_ancient_breath` (hluboký nádech a spokojený výdech
po klepnutí na Prastarého). Ze dvou verzí vybrána ta s vyrovnanější hlasitostí (smyčka) a s náběhem z ticha (nádech).

Testy: `AncientJungleTest`, `JungleDigTest`, `ArchaeologyTest`, `WalkGridTest`, `LocationTransitionsTest`.
