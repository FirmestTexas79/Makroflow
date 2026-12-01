# 0137 – Ocenění regionu 2 a 3 a nový vzhled medailí i okna

## Kontext
Ocenění (0037) končila u regionu 1 (chytání, výroba, pěstování, těžba, kácení, hmyz). Medaile byly ploché kolečko
16 × 16 se zmenšeným symbolem a okno jen mřížka stejných políček – „staré a fuj“.

## Rozhodnutí
### Nová ocenění (24)
- **Sadařství:** Jablíčkář (100 jablek), Hruškovník (50 hrušek), Pomerančový sad (25), Mistr sadař (Lv 20).
- **Rybaření:** Okounář (100 okounů), Pstruží potok (50), Lipan z Mlhy (25), Mistr rybář (Lv 20).
- **Archeologie:** První nález, Kurátor (15 různých nálezů), Bez škrábance (5 dokonalých), Dech života (oživení Axlu),
  Kostra Prastarého (všech 7 částí).
- **Výprava:** Za Branou světa (7 míst regionu 2), Pět Mistrů, Tajemství Věže (6 tajemství), Řetězy padly (Objekt 019),
  Do Hlubiny (11 míst), Práh (Drakirra), Střed kořenů (kterýkoli konec).
- **Všeobecné:** Za hranicí mistra (Lv 51 v dovednosti – Strom II), Velmistr (vrchol Stromu II).
- Fakta: `AwardFacts.flags` (příběhové příznaky – všechny jsou v `STORY_KEYS`, přežijí přeinstalaci), `finds`, `revived`,
  `grandMasters`. Seznamy příznaků jsou v čistém `AwardKeys`; počítadla surovin (ovoce, ryby) už se zapisovala.

### Medaile 32 × 32 (`AwardMedal`, čistý Kotlin s náhledem)
- Stuha ve dvou pruzích v barvě kategorie (každá kategorie jiná), kotouč s obrysem, zkoseným okrajem nasvíceným zleva
  shora (6 tónů kovu), rýhou a vypouklou plochou s ditherem, odlesk. Zlatá a platinová mají vroubkovaný okraj, platinová třpyt.
- Symbol 12 × 12 ražený se stínem – stejné měřítko pixelů jako medaile (nic se nezmenšuje). Nové glyfy: brána, maska,
  řetěz, strom s kořeny, drak, srdce, lebečka, kost, štětec, měsíc, věž; ovoce a ryby z jejich ikon.
- **Nezískaná** medaile není šedá kopie, ale **otisk v sametu** – vtlačený kotouč a silueta symbolu – a zlatý **oblouk postupu**
  po okraji (kolik už je hotovo).

### Okno
- Nahoře souhrn: odznaky bronz/stříbro/zlato/platina s počty a zlatý pixelový ukazatel celkového postupu.
- Každá kategorie je **vitrína** (`ShowcaseDrawable`): obrys, zkosený dřevěný rám, samet se šikmým vzorem, světlo shora,
  linka v barvě kategorie; v hlavičce stužka kategorie, název a počet (zlatě, když je vitrína plná).
- Medaile po čtyřech v řadě, pod každou název a stav (obtížnost v barvě kovu, nebo „x / y“). Klepnutí: drobné zhoupnutí
  a detail – velká medaile ve vitríně, u získané se zářícími paprsky, popis, ukazatel postupu, den získání.

## Důsledky
- `AwardArt.icon/framed` (16 a 24 px) nahradilo `AwardArt.medal` (32 px). Uložená ocenění (`award_<id>`) se nemění.
- Testy: `AwardsTest` (stuhy, otisky, Výprava, synchronizace klíčů).
