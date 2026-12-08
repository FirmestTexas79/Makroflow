# 0160 – Snacky: procházka a opravy

Stav: přijato (prosinec 2026) · navazuje na 0156 a 0159

## Nálezy a rozhodnutí
1. **„Nová potravina“ / úprava potraviny** – dlouhý formulář se zavřel tahem dolů nebo klepnutím vedle
   a rozepsané hodnoty zmizely. → Bez madla, nejde stáhnout ani zavřít klepnutím vedle, nahoře křížek.
2. **„Co jsem snědl“ (Snědeno ›)** – nadpis „SNACK“, celkové kcal malým písmem v rohu, plochý seznam.
   → Jednotná hlavička (DNES · Co jsem snědl · „1 211 z 2 274 kcal · B · S · T“) a položky
   **po jídlech** (snídaně, oběd …) se součtem, stejně jako v Historii. Mazání tahem doleva zůstává.
3. **Horní lišta (účet, přidat jídlo) překrývala obsah** při posouvání – hlavně velké tlačítko na hlavní
   stránce zakrývalo čísla v kartách. → Při posouvání dolů se lišta schová, při posunu nahoru nebo u
   horního okraje se vrátí (MainActivity najde posuvný seznam obrazovky sám, platí pro všechny záložky).
