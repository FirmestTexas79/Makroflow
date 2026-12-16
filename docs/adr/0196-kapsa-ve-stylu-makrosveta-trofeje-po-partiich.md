# 0196 – Kapsa a Batoh ve stylu Makrosvěta, trofeje po partiích

## Kontext (17. 12.)
Samuel poslal screenshot Kapsy a Batohu: obrazovka měla krémové Material karty, systémové ikony a velký nadpis
„Kapsa a Batoh“. Proti zbytku Makrosvěta (dřevo, pergamen, pixelové písmo) vypadala zastarale.

K trofejím (ADR 0195) vybral tři úpravy:
- různé tvary trofejí podle partie;
- rozdělit přehled, protože 18 trofejí v jednom seznamu je moc;
- čitelnější váhy: kladky v librách dávaly „72,57 kg“.

## Rozhodnutí
### Kapsa a Batoh
- `InventoryFragment` je přepsaný v kódu, bez XML. Pozadí tvoří tmavá prkna (`PlankDrawable` ve `WoodUi.kt`).
- Nahoře jsou dvě dřevěné záložky Kapsa a Batoh s pixelovými ikonami. Vybraná záložka je z pergamenu a navazuje
  na stránku.
- Obsah je **stejný jako v deníku** (`CollectionPages.pocket` / `bag`):
  - Kapsa: tým se 6 místy, mřížka Makromonů s levelem a XP, detail s týmem, parťákem, zámkem, puštěním a útoky;
  - Batoh: přihrádky s předměty, detail, čtení, použití a nakopávače s evolucí.
- Logika Kapsy a Batohu je vytažená z `QuestJournalFragment` do `pokemon/bag/CollectionHost.kt`. Deník i obrazovka
  Kapsy ji sdílejí, takže chování je všude stejné.
- Po změně týmu nebo parťáka hlavní aplikace obnoví lištu s parťákem a trvalou notifikaci.
- Smazané jsou `fragment_inventory.xml`, `item_captured_pokemon.xml` a řetězce `inv_*`. Zmizely i staré věci:
  - ikona „Spooky Plate“ stahovaná z webu známé hry – předmět teď kreslí Batoh vlastní ikonou;
  - systémové zámky a šipky.
- Obrazovka se otevírá z hlavní navigace i z truhly v Domově. V hlavní aplikaci nechává místo pro horní lištu
  a spodní navigaci, v Makrosvětě jen pro stavový řádek.

### Trofeje
- **Partie** se určuje podle hlavních svalů cviku (`Trophies.bodyPart`). Vyhraje partie s nejvíc hlavními svaly,
  při shodě rozhoduje pořadí: hrudník, záda, nohy, ramena, ruce, střed těla. Bench je tedy hrudník, mrtvý tah nohy,
  přítah kladky záda. Cvik mimo knihovnu spadne do „Ostatní“.
- **Tvar podle partie** (12 × 17, tři kovy, generuje `gen_home.py`), 21 obrázků `home_trophy_<tvar>_<kov>`:

  | partie | tvar |
  |---|---|
  | hrudník | pohár (původní obrázky `home_trophy_<kov>` zůstaly) |
  | záda | křídla |
  | nohy | sloup |
  | ramena | koule |
  | ruce | jednoručka |
  | střed těla | hvězda |
  | ostatní | štít |

- **Přehled police:**
  - nahoře záložky po partiích s počtem trofejí („Záda 4“);
  - pod nimi mřížka trofejí po třech (obrázek, cvik, série);
  - klepnutí otevře detail: série, datum, 1RM proti předchozímu rekordu, kov a kolik rekordů chybí do dalšího kovu;
  - tlačítko „Zpět na polici“ vrátí naposledy vybranou partii.
- **Váhy:** hodnoty na čtvrt kila zůstávají (61,25), ostatní se zaokrouhlí na půl kila. 160 lb (72,57 kg) se ukáže
  jako 72,5 kg. Platí i pro oslavu.

## Důsledky
- Kapsa v hlavní aplikaci a v deníku vypadají a chovají se stejně. Změnu stačí udělat na jednom místě.
- Přibyly testy `partiePodleHlavnichSvalu` (každý cvik knihovny má partii) a `vahyZLiberNaPulKila`.
