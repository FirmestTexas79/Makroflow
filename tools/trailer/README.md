# Trailer Makroflow (docs/adr/0171)

Video 1080 × 1920 na výšku (~60 s) pro Reels / TikTok / Shorts: hlas ER + hudba z ElevenLabs, záběry ze skutečné aplikace.

1. **Záběry** (emulátor `Makroflow_Test`, debug build): obrazovky aplikace `adb shell screencap` → `shots/*.png`;
   hra `adb shell screenrecord --size 720x1606` s debug intenty (`--es debug_biome MINES`, `--es debug_battle MEADOW`,
   `--es debug_dig DIG_RIVERBANK`, `--es debug_open forge` …). Klipy se připraví na 1080 × 1920 / 30 fps:
   `ffmpeg -i rec.mp4 -vf "fps=30,scale=1080:2409:flags=neighbor,crop=1080:1920:0:250" -an clips/<jméno>.mp4`
   (jména podle `render.py`: rec1, rec2, rec4, rec5, m_TOWN, m_MINES, m_FOREST, m_MISTY_LAKE, m_SWAMP, m_FORGE,
   m_TOWER_ABYSS, m_ROOT_NAMELESS, m_HIDDEN_GROVE). Klipy nejsou v repu (velké), leží na PC v `build/shots`.
2. **Obraz:** `python3 render.py shots <clips> build_video.mp4` (titulky, telefon, přechody, legendární nástroje z `MaterialArt.kt`).
3. **Zvuk:** `python3 mix.py audio ../../app/src/main/res/raw build_audio.m4a` (střih hlasu, tlumené intro, ducking, tma).
4. **Spojení:** `ffmpeg -i build_video.mp4 -i build_audio.m4a -map 0:v -map 1:a -c:v libx264 -crf 23 -c:a copy -movflags +faststart trailer.mp4`
5. **Storka:** `python3 story.py trailer.mp4 story.mp4 [start_s]` (15 s, „NOVÝ TRAILER“, telefon s výřezem traileru od 24,35 s, „HLEDÁM TESTERY“).
6. **Nahrání:** přes Google Disk, složka „Makro“ → Metricool. Konektor Disku bere jen do ~7 MB, trailer proto zmenšit:
   `ffmpeg -i trailer.mp4 -c:v libx264 -preset medium -tune animation -b:v 800k -maxrate 1600k -bufsize 3200k -pass 1 -an -f null /dev/null`
   a pak totéž s `-pass 2 -c:a aac -b:a 96k -movflags +faststart trailer_ig.mp4`.
