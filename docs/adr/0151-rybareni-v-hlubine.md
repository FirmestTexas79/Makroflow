# 0151 – Rybaření v Hlubině a Set tichého rybáře

## Kontext
Rybaření končilo v regionu 1 na 90 (Molo, Duhový lipan), Hlubinný prut (ADR 0148) má sílu 280 a neměl kde chytat.
Samuel vybral (4. 12. 2026) Rybaření jako další povolání pro stejný balík jako ADR 0149 a 0150.

## Rozhodnutí
Tři místa (kódy 51–53) se stejnými stupni jako Těžba, Kácení a hmyz v Hlubině (300 / 380 / 460, 1 440 / 1 620 / 1 800 s,
200 / 240 / 285 XP) – bez nové lokace, voda v Hlubině už je:

| místo | ryba | lokace | úlovek |
|---|---|---|---|
| Inkoustová tůň | Inkoustovka | Les pod korunou (tůň `lp_tun`, menší měřítko 1,5) | 100 % |
| Mělčina u soch | Lumenka | Práh – vlevo od hráze | 80 % Lumenka, 20 % Inkoustovka |
| Světlo pod trůnem | Úhoř koruny | Práh – tmavá voda vedle světelného sloupu, vpravo od ostrova (kroužky na světlé vodě nebyly vidět) | 75 % Úhoř, 25 % Lumenka |

Klepnutí na hladinu tůně teď patří rybářskému místu; text tůně (`lp_tun`) zůstává u uzlu.

**Set tichého rybáře** (kódy 113–116, stejné bonusy jako sady Hlubiny v ADR 0150): Klobouk se světlými mušemi,
Šupinová vesta, Brodicí kalhoty z úhoří kůže, Boty s kořenovou podrážkou. Recepty: ryby z Hlubiny + suroviny ostatních
povolání v Hlubině + kořeny, do bot Duhový lipan.

Art: ryby 12 × 12 v `gather3_art.py` (Inkoustovka a Lumenka tvarem jako ryby regionu 2, úhoř stočený do S),
sada ručně v `gather3_sets.py`. Test: `Region3GatherTest` (místa 42–53, sady 101–116), `WalkGridTest` (Práh).
