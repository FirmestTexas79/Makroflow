# 0178 – Další klobouky a královská koruna s efektem

Stav: přijato (2026-12-13)

- Pět nových klobouků nakreslených ve stejném měřítku jako ostatní (vlastní pixel art, kotva na hlavě postavy):
  **Baret** (5), **Slaměný klobouk** (6), **Pirátský klobouk** (7), **Sombrero** (8), **Služební čepice** (9).
  Padají z truhel týdenní výzvy party jako dosavadní klobouky.
- **Královská koruna** (10): nejvzácnější klobouk. Nepadá nikde – dostane ji jen ten, kdo porazí autora hry
  v MTG Commanderu, a to přes promo kód. V kolekci `promo_codes` dokument s `rewardType: "hat"`,
  `itemId: "hat_crown"`, `isActive: true` (kód jde použít jednou na účet).
- Koruna je jediný klobouk s efektem (`Hat.royal`, `RoyalAura`): pulzující zlatá svatozář nad hlavou s obíhajícím
  zábleskem, jiskry, které kolem postavy vyskakují a hasnou, a zlatý prach padající podél těla. Kreslí se po pixelech
  postavy, snímek se s nasazenou korunou překresluje každý tick (33 ms) i na místě.
- `Hat.inChests`: kuchařská čapka (Gudwin) a koruna (promo) v truhlách nejsou.
