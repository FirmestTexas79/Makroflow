# 0133 – Strom dovedností II (levely 51+)

## Kontext
ADR 0059 dává dovednostní bod jen do Lv 50 (49 bodů) a nechává místo pro „Strom II“. Hráč nad Lv 50 už dostával
jen pasivní bonus (strop 50 %), takže levely 51–200 neměly co odemykat.

## Rozhodnutí
- **Mistrovské body:** od Lv 51 přibude za každý level jeden (do Lv 200 celkem 150). Jsou oddělené od bodů prvního
  stromu – `SkillMath.masteryPointsEarned`, `SkillState.availablePoints(skill, tier)`, `freePoints` (obě hromádky pro štítky).
- **Uzel má `tier`** (1 = strom do Lv 50, 2 = Strom II). `SkillTree.of(skill)` dál vrací první strom, `of(skill, 2)` druhý,
  `all(skill)` oba (přeučení vrací body z obou). Efekty Stromu II se sčítají stejně jako dosud – žádné nové typy efektů.
- **Kořen Stromu II navazuje na vrchol prvního stromu** (Mistr horník, Legendární lovec…), takže se otevře, až má hráč
  vrchol a Lv 51. Každá dovednost má 7–9 uzlů (85–104 bodů): do Lv 100 je bodů zhruba na polovinu, do Lv 200 na všechno.
  Velmistrovský vrchol (10 bodů) chce Lv 100.
- Sběrné dovednosti sdílejí kostru (efektivita, XP IV–V, dvojitý kus, AFK, Vypravěč = XP ostatním, efektivita II, vrchol),
  Chytání, Výroba, Pěstování a Archeologie mají vlastní.
- **Šance na dvojitý kus nad 100 %** už se neztrácí: `rollDouble` dá jistý dvojitý kus a zbytek je šance na trojitý
  (strop 3). U šancí do 100 % se nic nemění.
- Strop zrychlení růstu bobulí 75 % → 85 % (Strom II Pěstování přidává 15 %).
- **UI:** v okně stromu přepínač „Strom I / Strom II ✦“ s volnými body. Strom II má vlastní vzhled: indigová noc
  s ditherovanou mlhovinou, srpkem měsíce, třpytivými hvězdami a padající hvězdou; koupené uzly jsou ametystové, dostupné
  noční modř se zlatým obrysem. Pod Lv 51 je strom vidět zamčený (lákadlo). Deník ukazuje body Stromu II a další mistrovský bod,
  hláška při levelu říká „Mistrovský bod do Stromu II“.

## Důsledky
- Uložené hry se nemění (nové uzly mají vlastní `skill_node_*_ii_*`).
- Pokryto `SkillTreeTwoTest` (body, kořeny, ceny, dokončitelnost, oddělené hromádky, efekty, trojitý kus, strop růstu).
