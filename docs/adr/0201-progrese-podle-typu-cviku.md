# 0201 – Progrese podle typu cviku, větší skoky u nohou, „Příště“ ve shrnutí tréninku

## Kontext (17. 12.)
Bod B1 ze Samuelova plánu („návrh váhy na příští trénink“) už existoval – dvojitá progrese z ADR 0105
(6–8 opakování, při 10 přidat podle Epleyho, odlehčení po dvou neúspěších, štítky z ADR 0185).
Při kontrole vyšly tři mezery, Samuel schválil všechny tři:
1. Všechny cviky se závažím měly stejný rozsah 6–8 – i upažování, bicepsové zdvihy, předkopávání a výpony,
   kde je běžnější 10–15 a menší skoky.
2. Shrnutí po tréninku neříkalo, co příště.
3. Dřep a mrtvý tah přidávaly po 2,5 kg jako bench.

## Rozhodnutí
1. **Izolované cviky** (`Progression.ISOLATION_IDS`, 31 cviků: motýlky, upažování, zapažování, face pull,
   bicepsové a tricepsové cviky, zápěstí, zkracovačky na kladce, sekání dřeva, Pallofův tlak, krčení ramen,
   stahování s propnutými pažemi, unožování, předkopávání, zakopávání, výpony) mají pravidla
   `ProgressiveOverload.ISOLATION`: **10–15 opakování, váha nahoru při 15**, po přidání mířit na 11;
   rozehřívací série 12 opakování, dojížděcí 15. Vícekloubové cviky dál 6–8, přidat při 10.
   Výběr pravidel `ProgressiveOverload.paramsFor(e)`; `Progression.repRange` a návrh v zápisu série ho používají.
2. **Dřep, mrtvý tah, legpress a hack dřep** (`Progression.BIG_LOWER_IDS`) přidávají **po 5 kg od 50 kg**
   pracovní váhy (`Progression.incrementAt`). Pod 50 kg by 5 kg byl skok přes 10 % váhy, proto tam zůstává 2,5 kg.
   Kdo minule cíl výrazně přetáhl, dostane větší skok sám (Epley, strop 10 %).
3. **Přidání váhy se zaokrouhluje dolů na kotouče** (dřív na nejbližší) – skok tak nikdy nepřekročí Epleyho cíl
   ani strop 10 %, vždy ale aspoň o jeden krok. U benche se nic nemění (108,1 → 107,5).
4. **Shrnutí tréninku** má u každého cviku řádek **„Příště 82,5 kg × 6 ↑“**
   (`ProgressiveOverload.shortLabel`, návrh už včetně dnešního tréninku). Šipky: ↑ přidat váhu nebo zátěž,
   ↓ odlehčit, → o opakování víc, = držet.

## Důsledky
- U izolovaného cviku, kde už jsi dřív dělal 6–8 s vyšší vahou, aplikace navrhne jet s ní na víc opakování
  (o jedno víc každý trénink); váhu přidá až při 15.
- Testy v `ProgressiveOverloadTest` (izolované, vícekloubové, 5 kg u nohou, popisek).
