# 0194 – Mapa zón: záložky nahoře, jména nad ikonami

## Kontext (kontrola zóny 3 ve hře, 15. 12.)
Zónu 3 jsme ve hře ověřili se všemi objevenými místy (`debug_biome ROOT_*` postupně, pak `debug_journal ZONE`).
Dvě chyby:
- Svislý sloupec záložek Zóna 1 / 2 / 3 ležel přes levý horní roh mapy a v zóně 3 zakrýval Stanici 8 i hlavu hráče.
- Ikony povolání se kreslily přes jména míst („P⛏rovatelna B“).

## Rozhodnutí
- Záložky zón jsou vodorovně nad mapou (`QuestJournalFragment.buildMapPage`), mapa začíná 40 dp pod nimi a celá je vidět.
  Platí pro všechny zóny (zóna 1 a 2 ověřené, vypadají stejně dobře).
- `ZoneMapView` kreslí jména míst až po ikonách a hlavách NPC (jen hráč je nad nimi).
- Jméno Pozorovatelny B je o kus výš (`zone3.json`, `gen_zone3.py` LABEL), aby nesedělo na ikoně krumpáče.
