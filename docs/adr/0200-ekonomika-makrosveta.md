# 0200 – Ekonomika Makrosvěta: strop arény, levnější Vaření, víc mincí za jídlo a pohyb

## Kontext (17. 12.)
Audit ekonomiky (bod D2 ze Samuelova plánu). Odhad denního příjmu mincí ve středu hry
(4 Makromoni, level 20):

| Zdroj | Samuel (zapisuje vše) | běžný tester | hráč hlavně v aréně |
|---|---|---|---|
| Denní úkoly | ~75 | ~45 | ~80 |
| Divoké souboje (1–5, stojí energii) | ~60 | ~30 | ~120 |
| Aréna – 3 AI trenéři (první výhra dne) | ~112 | ~32 | ~112 |
| Aréna – duchové (až 6 × 40) | 0 | 0 | ~240 |
| Hodnocené (3–13 za výhru, bez stropu) | ~28 | 0 | ~100 |
| Archeologie (odhad) | ~30 | 0 | ~60 |
| **Celkem** | **~300** | **~110** | **~700** |

Jednorázově: 40 úspěchů = 1 650 mincí, týdenní truhla party 20–80.

Problémy:
1. **Aréna nestojí energii a hodnocené zápasy nemají strop.** Rozhodnutí o energii (ADR 0065) přitom chce,
   aby hra táhla k funkční části a nic nešlo farmit. U Samuela byla na jídle a pohybu závislá asi třetina
   mincí, u hráče arény pětina.
2. **Vaření bylo mimo měřítko.** Mouka 4 🪙 za porci: stanice na 12 h snědla 1 440 mincí (přes 4 dny příjmu),
   jedno jídlo na rank 30 ~44 500 mincí, stanice 2–8 dohromady 65 050 (osmá 40 000).
3. Úkoly za jídlo a pohyb se platily hůř než herní (4 jídla 15, check-in 10 proti ~30 za herní).
4. Olivové semínko (10) bylo dražší než Makroball z obchodu (4 za kus), modré skoro stejně.

## Rozhodnutí (Samuel schválil 17. 12. celý návrh)
1. **Aréna:**
   - mince jen za prvních **5 hodnocených výher denně** (`Ranked.PAID_WINS_PER_DAY`); body do žebříčku
     a odměny za nový rank dál bez omezení. Nad strop ukáže souboj řádek „MINCE ZA HODNOCENÉ – DNES UŽ MÁŠ (5/5)“,
     karta Hodnocený ukazuje „🪙 ještě N×“;
   - za duchy a kamarády mince nejvýš za **3 výhry denně** (`Arena.GHOST_PAID_MAX`). AI trenéři beze změny.
     Karta soupeře ukazuje skutečnou odměnu, nebo „dnes bez mincí“ (`Arena.coinsIfWonToday`).
   - Počítadla: `trainer/DailyCounter.kt` (řetězec „datum|počet“ v GamePrefs).
2. **Mouka 1 🪙** (`Cooking.FLOUR_PRICE`), balení u Mazánka 50 / 200 / 500. Stanice na 12 h ~360 mincí,
   rank 10 ~890, max jídla ~11 000.
3. **Stanice 5–8:** 2 000 / 3 500 / 5 500 / 8 000 (dřív 2 500 / 6 000 / 15 000 / 40 000), celkem 20 550.
4. **Denní úkoly:** Pravidelnost (4 jídla) 15 → 25, Ranní rituál 10 → 20, Hydratace 20 → 25.
   **Nově bonus +30 🪙 za vyzvednutí všech tří úkolů dne** (`DailyQuests.ALL_DONE_BONUS`, zlaté oznámení,
   na stránce úkolů řádek „Splň všechny tři: +30 🪙 navíc“).
5. **Semínka:** olivové 3, modré 12, černozlaté 40 (dřív 10 / 20 / 50) – vždy levnější než hotový ball,
   protože pěstování trvá a ball potřebuje i fragment energie.

## Důsledky
- Odhad po úpravě: Samuel ~300 → ~330 (víc z úkolů a bonusu), hráč arény ~700 → ~550;
  podíl mincí závislých na jídle a pohybu u Samuela ~35 % → ~42 %, u hráče arény ~20 % → ~38 %.
- Testy: `DailyCounterTest`, `DailyQuestsTest.allDoneBonus` a `fitnessQuestsPayWell`,
  `SkillsTest.seedCheaperThanShopBall`, `CookingTest.cookingFitsIncome`.
- Kruhy bonusů ve Výhni a Alchymii mají vlastní měny – doladí se podle Samuelova hraní (zůstává otevřené).
