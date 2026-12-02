# 0141 – Šablony B, celková váha u strojů a rychlejší okno tréninku

Stav: přijato · prosinec 2026 · navazuje na 0024, 0028, 0140

## Kontext

Review tréninkové části (0140) našlo tři věci, které Samuel rozhodl takto:

1. „Šablony bych udělal střídající cviky“ – výchozí PUSH/PULL/NOHY B byly totožné s A.
2. „Ano, zapisování celé váhy“ – u stroje na kotouče (obě strany) se zapisovala váha na jednu stranu,
   takže 1RM, objem i rekordy u strojů byly poloviční a nesrovnatelné s blokem závaží.
3. „Nějakým stylem optimalizuj“ – okno tréninku po každé sérii načítalo celý deník a model síly
   počítalo na hlavním vlákně.

## Rozhodnutí

### Šablony B = jiné cviky na stejné partie

| | A (Samuelův trénink) | B |
|---|---|---|
| Push | chest press, šikmý tlak na stroji, francouzský tlak, upažování, zapažování, pec deck | šikmý tlak s jednoručkami, tlak na ramena na stroji, triceps nad hlavou, upažování na kladce, stahování kladky na triceps, rozpažování na kladkách |
| Pull | stahování kladky (široce, V), přítah kladky (široce, vsedě), jednoruční zdvih, kladiva, EZ, reverzní motýlek | shyby, stahování s propnutými pažemi, přítah na stroji, přítah jednoručky, Scottova lavice, šikmý zdvih, face pull |
| Nohy | zakopávání vsedě, RDL, jednonožný legpress, výpony vestoje, předkopávání | zakopávání vleže, hip thrust, hack dřep, výpony vsedě, výpady v chůzi |

Test hlídá, že A a B nemají společný cvik a že každá hlavní partie z A dostane práci i v B.
Uložené (upravené) šablony mají dál přednost – změna se týká jen neupravených B.

### Stroj na kotouče, obě strany = celková váha

- `Rig.MACHINE_BOTH`: pole váhy = celkem na obou stranách („Celkem na obou stranách“),
  obrázek kotoučů nakládá polovinu na stranu, popisek „Na stranu 20 + 5 kg · celkem 50 kg“.
  Jedna strana a ostatní náčiní beze změny.
- Staré zápisy: nový sloupec `workout_sets.totalWeight` (DB 44, staré řádky 0, nové 1) a pole
  `totalWeight` ve Firestore (chybí = stará verze). `MachineWeightUpgrade` (čistá funkce) zdvojnásobí
  váhu u starých sérií cviků, které má uživatel jako „obě strany“ (uložená volba, jinak výchozí),
  a všechny staré série označí. Spouští se při startu (před nahráním do cloudu) a po obnově z cloudu,
  převedené řádky se nahrají zpět, takže je jiné zařízení nepřevede podruhé. Je idempotentní.

### Okno tréninku bez celého deníku

- Nový dotaz `forSession(ids, dnes, „PUSH_%“)`: historie jen cviků v šabloně (model síly), dnešní
  série (pauza, počet) a zápisy téže šablony (kdy minule). Model síly se počítá na pozadí
  (`flowOn(Default)`), jednou na cvik nad předem seskupenými sériemi; `distinctUntilChanged` zahodí
  zbytečné přepočty. Zápis série dostane jen historii svého cviku.
- Plán, výběr tréninku a rychlý zápis potřebují jen střídání A/B → `templateDaysSync()` vrací
  seskupené dny se šablonou (`TemplateDay`), ne všechny série.
- Drobnosti: historie dne, mistři, Smyčka a „Učení“ čtou jen potřebné rozmezí / `MIN(date)`.

## Důsledky

- Historie strojů se po aktualizaci jednou zdvojnásobí – odhady 1RM a návrhy vah navazují.
  Kdo měl u stroje ručně „jedna strana“ nebo „blok závaží“, má váhy beze změny.
- Starší verze aplikace na jiném telefonu by převedené váhy ukázala dvojnásobné – testeři mají
  aktualizovat.
- Celé čtení deníku zůstává jen tam, kde je opravdu potřeba (týdenní report, učení, export).
