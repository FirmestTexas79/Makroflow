# 0186 – Robustní pauza mezi sériemi a notifikace

## Kontext (QOL Q1, Samuel 13. 12. – „Vše co napsal schvaluju“)
Pauzu si dosud počítala tři místa zvlášť (okno tréninku, zápis série, mapa Makrosvěta), každé s vlastním
„+30 s“, „přeskočit“ a vibrací. Přidaný čas v mapě okno nevidělo, po zabití aplikace pauza zmizela a se
zamčeným telefonem nevibrovalo nic – v posilovně je přitom telefon většinu času v kapse.

## Rozhodnutí
- **Jeden stav** `training/rest/RestTimer` (SharedPreferences, přežije zabití aplikace): začátek = zápis série,
  cvik, délka podle cviku, přidaný čas, přeskočeno, pro který konec už se vibrovalo, popisek minulé série.
  Logika je čistá v `RestCore` (start / +30 s / přeskočit / konec / smazání série / stará série) a testovaná.
- Pauzu spouští **každý** zápis přes `WorkoutRepository.log` (i z notifikace); smazání poslední série ji vrátí
  k předchozí (už doběhlé – nevibruje). Konec tréninku (Hotovo, Zrušit, `markEnded`) pauzu i notifikaci smaže.
- Okno tréninku, zápis série i mapa jen čtou stav; +30 s kdekoli platí všude. Vibruje **jednou** – kdo první
  uvidí konec (okno, mapa nebo budík), ten si ho „zabere“ (`claimAlert`).
- **Notifikace** i na zamčeném displeji: systémový odpočet (chronometr, žádná služba na pozadí), tlačítka
  „Zopakovat předešlou sérii“ (zapíše stejný cvik, váhu, opakování a druh série a spustí novou pauzu), „+30 s“,
  „Upravit“ (otevře rozdělaný trénink a zápis série předvyplněný minulou sérií). Na konci vibrace (0-180-120-260)
  a „Konec pauzy – další série“. Kanály „Pauza mezi sériemi“ (běžná důležitost bez zvuku – tichý by Android schoval mezi „Tiché“ a na zamčeném displeji) a „Konec pauzy“ (vysoká důležitost, bez zvuku).
- **Konec pauzy budíkem – varianta A s pojistkou C:** `setExactAndAllowWhileIdle`, když to Android dovolí
  (`canScheduleExactAlarms`), jinak `setAndAllowWhileIdle` (konec může přijít o desítky vteřin později).
- Přepínač v Nastavení se jmenuje „Pauza na zamčeném displeji“: vypnuto = pauza jen v aplikaci (bez notifikace,
  budíku a pilulky v Makrosvětu).
- V Makrosvětu svítí „Konec pauzy · Zpět ▸“, dokud trénink běží; v okně tréninku 90 s.
- Debug: `adb … --ei debug_rest_left N` (MainActivity i mapa) nastaví pauzu, ze které zbývá N s.

## Důsledky
- Po restartu telefonu budík neplatí (pauza se ukáže po otevření aplikace, jen bez vibrace v kapse).
- Další na řadě: widget Trénink 2×1 (Q6) čte stejný `RestTimer`.
