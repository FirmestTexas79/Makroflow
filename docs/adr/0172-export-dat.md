# 0172 – Export dat do CSV

## Kontext
Plán (bod 4): uživatel má mít svá data k dispozici (GDPR čl. 20 – přenositelnost), chce si je projít v Excelu
nebo je poslat trenérovi, a pro diplomku se hodí stejný formát.

## Rozhodnutí
- Nastavení → O aplikaci → **Export dat**: ZIP s `jidlo.csv`, `trenink.csv`, `checkin.csv`, `voda.csv`, `kroky.csv`,
  `miry.csv` a `README.txt`, sdílí se systémovou nabídkou (uložit do souborů, Disk, e-mail…).
- CSV podle RFC 4180 (čárka, desetinná tečka, uvozovky), UTF-8 s BOM, aby Excel poznal češtinu. Názvy sloupců
  bez diakritiky (snazší import do R/Pythonu).
- Herní data se neexportují (nejsou osobní údaje o zdraví a mají vlastní zálohu v cloudu).
- Čistá část (`DataExport.tables`, `csv`, `writeZip`) je pokrytá testem `DataExportTest`.
