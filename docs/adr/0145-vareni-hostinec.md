# 0145 – Vaření: hostinec v Ozvěně, koření, objevování receptů a ranky jídel

Stav: **hotovo (fáze 1–3), čísla se ladí při testování** · prosinec 2026 · inspirace: Legends of Idleon – Cooking

## Kontext
Druhé nové povolání po Bylinkářství (0144). Samuel ho navrhl takto: vlastní hostinec, stanice na vaření
(1 → 8), koření padá při sběru v ostatních povoláních, z kombinací koření se objevují recepty, jídla se vaří
i bez hráče a za suroviny se vylepšují až na rank 30. Bonusy fungují jako pasivky v Alchymii a ve Výhni.
Objevená jídla stojí na dlouhém stole v hostinci, na podtácích podle ranku.

## Rozhodnutí

### Hostinec (Ozvěna)
- Nová budova v Ozvěně (interiér jako věž Charmirry nebo kovárna): hostinský (Makromon), 8 stanic u ohně
  (první svítí, ostatní zakryté), dlouhý podélný stůl u zdi.
- Hostinský prodává další stanice (mince + suroviny) a **mouku** – jediný základ, který žádné povolání nedává.

### Koření (objevování) – skupiny podle povolání (rozhodnuto 3. 12. 2026)
Každé povolání má **vlastní skupinu** koření a nikde jinde nepadá: jedno běžné a jedno vzácné. Vzácné („spešl“)
padá až od **levelu 10 Vaření**. **Koření začne padat až po první návštěvě hostince** (`hostinec_visited`), ať hráče
nezahltí od začátku. U sběru se počítá **podle odpracovaného času** (kusů za hodinu sběru – dřív šance za kus, a na
pomalých místech po 12–16 min za kus koření skoro nepadalo); u Pěstování za bobuli a u Archeologie za nález zůstává
šance za kus.
První kombinace jsou ze soli, pepře a kmínu – všechny tři jsou z regionu 1 (proto pepř přešel na Kácení a skořice do sadu).

| povolání | běžné | šance | vzácné | šance |
|---|---|---|---|---|
| Těžba | Sůl | 2 / h | Žhnoucí sůl | 0,25 / h |
| Pěstování | Kmín | 15 % za bobuli | Měsíční kmín | 2,5 % za bobuli |
| Kácení | Pepř | 2 / h | Dračí pepř | 0,25 / h |
| Chytání hmyzu | Med | 2 / h | Světluščí med | 0,25 / h |
| Sadařství | Skořice | 1,5 / h | Zlatá skořice | 0,2 / h |
| Rybaření | Kopr | 1,5 / h | Mlžná řasa | 0,2 / h |
| Bylinkářství | Tymián | 1,5 / h | Bludičkový lístek | 0,2 / h |
| Archeologie | Šafrán | 12 % za nález | Kadidlo | 2 % za nález |

### Stanice
- 1 stanice zdarma, další u hostinského: 2.–8. stanice za rostoucí mince + suroviny a od levelu Vaření
  3 / 6 / 10 / 15 / 20 / 25 / 30.
- Každá stanice je buď v režimu **Objevování**, nebo **Vaření**, a běží i bez hráče (strop hodin jako u sběru).
- „Vařit na všech“ přepne všechny stanice na stejné jídlo – rychlost se násobí počtem stanic.
- **Vylepšení stanice za přebytečné koření** (každá stanice zvlášť, level 0–10): **Oheň** +15 % rychlosti
  objevování za level, **Štěstí** +10 % štěstí na vzácné recepty za level. Cena levelu L = 2 běžná koření po
  `⌈5 · 1,45^L⌉` ks (dokola přes všech 8 běžných, takže se spotřebuje každé), od levelu 5 navíc L − 4 ks
  jednoho vzácného. **Rychlost** (vaření porcí) přibude ve fázi 2.

### Objevování
- Do stanice se dají 1–4 různá koření (stačí jedno). Při startu se spotřebuje koření:
  1 druh = 1 ks, 2 druhy = 2 ks od každého, 3 = 4 ks, 4 = 8 ks.
- Doba: 1 koření 10 min, 2 → 30 min, 3 → 1,5 h, 4 → 4 h (Oheň a strom zkracují).
- **Kandidáti**: jídla, jejichž koření je podmnožinou vloženého a mají aspoň o jedno koření méně
  (4 koření → trojice + čtveřice = **nejvýš 5 jídel**, 1 koření → právě jedno jídlo).
  Šance podle vzácnosti: 1 koření 100, 2 → 60, 3 → 35, 4 → 15, přesná shoda ×2; Štěstí zvedá vzácné.
- Už objevené jídlo může padnout znovu (jako v Idleonu) – dá jen XP. Špatná kombinace (žádný kandidát)
  koření **nespotřebuje** a řekne „Nic nového“.
- Ve stole jsou prázdná místa pro neobjevená jídla s počtem koření jako nápovědou.
- První recept: **Sůl → Chléb**.

### Vaření a ranky
- Objevené jídlo má rank 1. Stanice ho vaří po porcích; porce stojí suroviny z povolání (Chléb = mouka).
- Doba porce: 1 koření 2 min, 2 → 4 min, 3 → 8 min, 4 → 15 min; každý rank +4,2 % (rank 30 ≈ 3,3×).
- Na další rank je potřeba uvařit `⌈10 · rank^1,35⌉` porcí (rank 1 → 10, rank 29 → ~940) a zaplatit suroviny.
- Bonus = hodnota za rank × rank, nejvýš rank 30.

### Stůl a podtácky
- Objevená jídla se objeví na stole u zdi; podtácek podle ranku: **6 barev × 5 stupňů zdobení**
  (hliněný → měděný → stříbrný → zlatý → nefritový → ametystový; uvnitř barvy čím vyšší rank, tím zdobenější).

### Jídla (koření → bonus za rank)
Každé běžné koření má jídlo samo za sebe, vzácné jde jen v kombinaci. Kódy jídel jsou uložené – nová jen na konec.

| # | jídlo | koření | bonus |
|---|---|---|---|
| 1 | Chléb | Sůl | XP Makromonů |
| 2 | Medová kaše | Med | XP Chytání hmyzu |
| 3 | Kmínová polévka | Kmín | XP Pěstování |
| 4 | Pečené jablko | Skořice | XP Sadařství |
| 5 | Koprová omáčka | Kopr | XP Rybaření |
| 6 | Tymiánový čaj | Tymián | XP Bylinkářství |
| 7 | Slaný preclík | Sůl + Kmín | XP Těžby |
| 8 | Medovník | Med + Skořice | rychlost vaření |
| 9 | Pečený pstruh | Sůl + Kopr | dvojitý úlovek (Rybaření) |
| 10 | Pepřený guláš | Sůl + Pepř | útok Makromonů |
| 11 | Bylinková omeleta | Tymián + Kmín | XP Vaření |
| 12 | Rybí polévka | Kopr + Tymián | HP Makromonů |
| 13 | Okoun na pepři | Kopr + Pepř | obrana Makromonů |
| 14 | Šafránová rýže | Šafrán | XP Archeologie |
| 15 | Hornický guláš | Sůl + Kmín + Pepř | efektivita všech nástrojů |
| 16 | Medové pečivo | Med + Skořice + Kmín | mince z bojů |
| 17 | Rybářský kotlík | Kopr + Tymián + Pepř | AFK hodiny sběru |
| 18 | Bylinkový chléb | Sůl + Kmín + Tymián | rychlost objevování |
| 19 | Šafránový koláč | Šafrán + Med + Skořice | štěstí při objevování |
| 20 | Bažinná polévka | Tymián + Kopr + Kmín | odolnost proti jedu |
| 21 | Hostina hrdiny | Sůl + Kmín + Pepř + Tymián | XP všech dovedností |
| 22 | Sladká hostina | Med + Skořice + Šafrán + Pepř | šance na vzácný úlovek |
| 23 | Rybí hostina | Kopr + Tymián + Pepř + Sůl | HP a obrana Makromonů |
| 24 | Prastarý pokrm | Šafrán + Tymián + Med + Kopr | všechny staty Makromonů |
| 25 | Pepřová topinka | Pepř | XP Kácení |
| 26 | Selská klobása | Kmín + Pepř | rychlost Makromonů |
| 27 | Žhavá pečeně | Žhnoucí sůl + Pepř | kritický zásah Makromonů |
| 28 | Měsíční bochník | Měsíční kmín + Sůl | delší vaření bez hráče |
| 29 | Světluščí pudink | Světluščí med + Skořice | šance na koření |
| 30 | Zlatý závin | Zlatá skořice + Med | mince z prodeje |
| 31 | Dračí čili | Dračí pepř + Kmín + Sůl | síla ohnivých útoků |
| 32 | Mlžné závitky | Mlžná řasa + Kopr + Sůl | šance na vzácné ryby |
| 33 | Bludičkový vývar | Bludičkový lístek + Tymián | dvojitá sklizeň bylin |
| 34 | Královská hostina | Kadidlo + Šafrán + Med + Skořice | všechny bonusy jídel |

### Dovednost Vaření
- `Skill.COOKING` s levelem: XP za porce a objevy, vlastní strom (rychlost, úspora surovin, Štěstí,
  AFK hodiny, Mistr kuchař), ocenění. Žádný nástroj – místo něj stanice.

## Fáze 1 – jak je hotová
- **Hostinec U Plného kotle**: velký okrový dům vedle brány (dřív bez funkce) dostal svítící okna a vývěsní štít
  s hrncem (`city_parts.tavern`, `tavern_sign`), uzel `hostinec` na ulici. Interiér `tools/mapgen/gen_tavern.py`
  (176 × 352 jako kovárna): 8 cihlových kamen ve dvou řadách (zadní pod měděnými digestořemi), regál s kořením,
  výčep s hostinským **Mazánkem** (Makromon Gudwin), sudy a pytle mouky, dlouhý stůl s běhounem u pravé zdi.
  Oheň (4 snímky), hrnec (2 snímky) a plachtu přes zamčenou stanici kreslí aplikace podle stavu (`placeStations`).
- **Koření** jsou suroviny `spice_*` (sekce Koření v Surovinách, ikony 12 × 12 v `tools/skillart/cook_art.py`),
  padají v `SkillStore.claimActivity` (za kus, v Archeologii za nález) a při sklizni (kmín).
- **Objevování**: stanice → výběr 1–4 koření, ukazuje spotřebu, dobu a šanci na nový recept; jídlo se vylosuje při
  startu a ukáže se po „Zvednout pokličku“. Zrušení vrátí koření celé. Kuchařka (stůl / hostinský) ukazuje objevená
  jídla s kořením a neobjevená jako „? ? ?“ s počtem koření.
- **Dovednost Vaření** (`Skill.COOKING`): XP za objev (nové 25 / 75 / 225 / 675 podle počtu koření, známé ¼),
  strom I (Rozdmýchaný oheň, Nos na koření, Šťastná vařečka, Rychlé ruce, Pomalý hrnec, Mistr kuchař + XP) a
  strom II; nové efekty `DiscoverSpeed`, `CookSpeed`, `SpiceFind`, `RecipeLuck`.
- Stav v user_items s předponou `cook_` (interní, cloud jako ostatní): `cook_stations`, `cook_st{i}_mode|mask|dish|since|sec`,
  `cook_rank_{kód}`. Čistá pravidla v `pokemon/cooking/Cooking.kt` (CookingTest).
- Debug: `--es debug_biome TAVERN --es debug_cook seed|station|finish|book|innkeeper`.

## Fáze 2 – jak je hotová (výchozí čísla, doladí se při testování)
- **Mouka** (`flour`, ikona v `cook_art.py`): jen u Mazánka, 4 🪙 za kus (balení 10 / 50 / 200). Každá porce 1 ks.
- **Vaření porcí**: na volné stanici „🍲 Vařit porce“ → výběr objeveného jídla, „Vařit“ nebo „Na všech“ (všechny stanice,
  které zrovna neobjevují). Stanice vaří i bez hráče do AFK stropu Vaření (12 h + strom). Porce se vydají při otevření
  stanice (`CookStore.settle`): spotřebuje se mouka, porce se přičtou k jídlu (`cook_prog_{kód}`), XP 3 × počet koření
  za porci. Když dojde mouka, zbytek se nepočítá.
- **Ranky** v Kuchařce: s `⌈10 · rank^1,35⌉` porcemi tlačítko „Zvýšit na rank …“ za mouku `⌈5 · r^1,2⌉` a od každého
  koření jídla surovinu jeho povolání `⌈3 · r^1,25⌉` (sůl → měď, kmín → zelená bobule, pepř → dub, med → jiskřivka,
  skořice → jablko, kopr → okoun, tymián → rašeliník, šafrán → střep; vzácná koření o stupeň lepší surovinu).
- **Stanice 2–8** u Mazánka: 150 / 400 / 1 000 / 2 500 / 6 000 / 15 000 / 40 000 🪙, k tomu polena a ruda
  (2.–4. dub a měď, dál bříza a stříbro) a level Vaření 3 / 6 / 10 / 15 / 20 / 25 / 30.
- **Rychlost** stanice (třetí vylepšení za koření): +15 % rychlosti porcí za level.

## Fáze 3 – jak je hotová
- **34 ikon jídel** 12 × 12 (`tools/skillart/dish_art.py` → `CookArt.dish`) v Kuchařce, při odkrytí, ve výběru a na vařící stanici.
- **Podtácky** 6 materiálů × 5 zdobení (hliněný, měděný, stříbrný, zlatý, nefritový, ametystový; pásek → tečky → zlatá
  linka → kameny), ručně stínované 18 × 10 (`plate_big`). Rank 1–5 hliněný, 6–10 měděný … 26–30 ametystový.
- **Stůl**: na mapě stojí každé objevené jídlo zmenšené na malém podtácku na svém místě (3 sloupce × 12 řad, `placeTable`);
  ťuknutí na stůl otevře „Dlouhý stůl“ zblízka (jídlo na velkém podtácku, rank a hodnota bonusu).
- **Bonusy** (`Dish.boosts`, `Cooking.bonuses` → `SkillState.cook`), hodnota × rank:
  XP dovedností +1 %/rank, XP všech +0,5 %, XP Makromonů +1 %, útok / obrana / HP / rychlost +0,5 % (Prastarý pokrm 0,3 %
  na všechny čtyři, Rybí hostina 0,4 % HP a obrana), kritický zásah +0,3 % šance (×1,5), ohnivé útoky +1 %, odolnost
  proti jedu +1 % šance stav setřást, mince z bojů a z prodeje +1 %, kořist +0,5 %, efektivita všech nástrojů +0,5 %,
  efektivita prutu +1 %, AFK sběru a Vaření +0,2 h, dvojitý kus (ryby, byliny) +0,3 %, rychlost vaření / objevování,
  štěstí na recepty a nález koření +1 %. Královská hostina +0,5 %/rank ke všem ostatním bonusům.
- **Ocenění** Vaření: první recept, 15 receptů, jídlo na ranku 10, level 20 Vaření.
- Cloud: všechno je v user_items (`cook_*`, `flour`, `spice_*`), synchronizuje se jako ostatní předměty.

## Kuchařské stoly (prosinec 2026)
Cihlová kamna nahradily kuchařské stoly (`tools/mapgen/tavern/kitchen_parts.py`): deska z prken, skříňka, prkénko
s mrkví, nožem a miskou bylinek, litinová plotna. Hrnec s naběračkou kreslí aplikace: v klidu stojí na studené plotně,
při objevování a vaření hraje 18 snímků (spirála žhne, naběračka míchá, nabere, zvedne, podrží, vyleje, zajede zpátky,
nad hladinou stoupají bublinky) a nůž krájí mrkev (6 snímků). Odpočet objevování je přes čelo skříňky. Nákupy
u Mazánka, vylepšení stanice a zvýšení ranku se překreslí na místě (okno už nebliká).

## Postup (každá část dotažená, než začne další)
1. Hostinec v Ozvěně, koření z povolání, jedna stanice a objevování (Sůl → Chléb).
2. Vaření porcí, ranky, nákup stanic a „Vařit na všech“.
3. Stůl s podtácky, bonusy zapojené do hry, strom dovedností, ocenění, cloud.
