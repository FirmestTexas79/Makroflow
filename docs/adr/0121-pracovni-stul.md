# 0121 – Pracovní stůl: záložky, filtry a čitelné recepty

**Stav:** přijato · **Datum:** 2026-11-28

## Kontext
Pracovní stůl byl jeden dlouhý seznam (Makrobally, pět setů, doplňky, nástroje) – hráč minutu scrolloval. Recept
s ingrediencemi byl v jednom řádku vedle tlačítka, takže u nástrojů a brnění se čtyřmi surovinami text přetékal z okna.

## Rozhodnutí
- Nahoře **záložky** Makrobally / Nástroje / Výbava / Doplňky s počtem věcí, které jde právě vyrobit; pod nimi filtr
  podle záložky (druh nástroje: sekera, krumpáč, síťka, česák, prut; u výbavy jednotlivé sety s počtem hotových kusů)
  a přepínač **„Jen co můžu vyrobit“**. Záhlaví stojí, posouvá se jen seznam (pevná výška panelu, `WorkshopMenus.PINNED`).
  Poslední záložka, filtr a set se pamatují.
- **Karta výrobku**: ikona v dřevěném políčku, název a bonusy; pod tím ingredience v mřížce po dvou („mám / potřeba“,
  červeně co chybí); dole XP a tlačítko. Co jde vyrobit, má zelený rámeček; vlastněné kusy jsou ztlumené s „Máš ✓“.
