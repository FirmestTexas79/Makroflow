# 0171 – Trailer s vysvětlením mechanik

## Kontext
Samuel chtěl nový trailer, který rychle vysvětlí, jak Makroflow funguje (jídlo, trénink → hra).

## Rozhodnutí
- 60 s na výšku (1080 × 1920), protože hlavní kanály jsou Reels, TikTok a Shorts (Metricool).
- Záběry jsou **skutečná aplikace** z emulátoru (screencap + screenrecord s debug intenty), žádné vymyšlené obrazovky.
  Obrazovky aplikace v telefonu na rozmazaném herním světě, hra přes celou plochu. Titulky Inter Black / Jersey 15,
  pixelové přechody; důležité texty v bezpečné zóně (y 250–1650).
- Scénář: háček (jídlo · série · krok → příběh) → Makroflow → jídlo → trénink → Makrosvět („tvůj den hýbe hrou“)
  → Makromoni → povolání (těžba, kácení, rybaření, archeologie, AFK, výroba) → legendární artefakty (ADR 0168) → tma
  (náznak, bez prozrazení zvratu – viz příběhová bible) → „Makroflow. Tvoje tělo. Tvůj svět.“
- Zvuk: hlas ER (eleven_v4, jeden take kvůli souvislému projevu, střih podle časů slov), hudba eleven_music_v2_5
  (vyšla jako souvislý groove, struktura intro/drop/tma se proto dělá střihem a filtrem v `mix.py`), efekty z `res/raw`.
  Hlasitost −14 LUFS. Míchání v numpy – ffmpeg `amix` s mnoha větvemi z `asplit` končil po první větvi.
- Zdrojáky v `tools/trailer/`, postup v README.

## Důsledky
- Trailer jde kdykoli přegenerovat se změněnými obrazovkami (nové screenshoty → `render.py`).
- Klipy z emulátoru nejsou v repu (desítky MB), jen screenshoty a zvuk.
