# 0183 – Vstup do Makrosvěta: podržení s portálem, parťák jako brána, vykukující Makromon, vypínač Herní část

## Kontext
Vstup do Makrosvěta bylo dvousekundové podržení tlačítka domů bez jakékoli odezvy – hráči o něm nevěděli
a nevěděli, jestli drží dost dlouho. Herní část navíc nešla vypnout pro toho, kdo chce jen fitness tracker.

## Rozhodnutí (schváleno 13. 12. podle GIFů vykukovani.gif a podrzeni.gif)
- **Podržení** tlačítka domů `MakrosvetGate.HOLD_MS` = 1,2 s: krátké klepnutí nic neukáže; při podržení se kolem
  tlačítka plní pixelový prstenec, uvnitř se točí portál, vtahují se listy a jiskry a prosvítá silueta Makromona
  (`PortalHoldView`), na konci záblesk a Makrosvět. Prvním `HINT_HOLDS` (3) podržením svítí „PODRŽ PRO MAKROSVĚT“.
- **Vykukující Makromon** (`MakromonPeekView`): po `PEEK_IDLE_MS` klidu na Dashboardu vystřelí zpoza tlačítka listy
  a jiskry, vykoukne startér (nováček) nebo aktivní Makromon, rozhlédne se a schová; klepnutí = nápověda
  „PODRŽ TLAČÍTKO ▸ MAKROSVĚT“. Kdo už v Makrosvětě byl, tomu nejvýš jednou za `REMIND_DAYS` (7) dní.
- **Parťák na liště** je brána: klepnutí ukáže bublinu „Jdeme do Makrosvěta? ▸“.
- **Nastavení → Makrosvět → Herní část**: vypnutá = bez parťáka, bublin, vykukování i vstupu podržením;
  ostatní herní volby zešednou.
