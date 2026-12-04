"""
Sady oblečení pro Těžbu, Kácení a Chytání hmyzu v Hlubině (docs/adr/0150) – 16 × 16, kreslené po pixelech.
Styl jako gather2_sets.py: rampy, světlo zleva shora, švy, nýty, tmavý obrys (doplní Icon.finish).
Klíč barev = PAL, '.' = průhledné, 'K' = obrys uvnitř.
Náhled: python tools/skillart/gather3_sets.py → tools/skillart/gather3_sets_preview.png
"""
import os, sys
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from iconkit import Icon, sheet, OUT  # noqa: E402

PAL = {
    # tichá ruda (šedomodrá)
    'a': (0x14, 0x18, 0x26), 'b': (0x26, 0x30, 0x44), 'c': (0x3E, 0x4C, 0x64), 'd': (0x5E, 0x70, 0x88), 'e': (0x8A, 0x9C, 0xB0), 'f': (0xC4, 0xD0, 0xDC),
    # kůže a mosaz
    'g': (0x3A, 0x1C, 0x12), 'h': (0x6E, 0x3E, 0x1E), 'i': (0xC4, 0x86, 0x26), 'j': (0xEC, 0xBC, 0x48),
    # ocel
    'q': (0x46, 0x48, 0x5E), 'r': (0x74, 0x78, 0x90), 's': (0xA8, 0xAE, 0xC2), 't': (0xDA, 0xE0, 0xEC),
    # tmavé
    'u': (0x14, 0x10, 0x18), 'v': (0x28, 0x22, 0x2C), 'w': (0x40, 0x38, 0x44), 'x': (0x5E, 0x56, 0x60), 'y': (0x86, 0x7E, 0x86),
    # lumenit
    'A': (0x2A, 0x10, 0x4A), 'B': (0x4E, 0x22, 0x8A), 'C': (0x7A, 0x44, 0xC8), 'D': (0xA8, 0x7C, 0xF0), 'E': (0xD6, 0xC0, 0xFF), 'F': (0xF6, 0xF0, 0xFF),
    # mízový krystal
    '1': (0x3A, 0x06, 0x12), '2': (0x7A, 0x0E, 0x1C), '3': (0xB8, 0x22, 0x26), '4': (0xEC, 0x52, 0x34), '5': (0xFF, 0x9C, 0x5E),
    # bledá bříza
    '6': (0x6A, 0x66, 0x6E), '7': (0xA2, 0x9E, 0xA4), '8': (0xCE, 0xCA, 0xCA), '9': (0xEC, 0xEA, 0xE4), 'W': (0xFF, 0xFF, 0xFA),
    # mlžná jedle
    'I': (0x0E, 0x1E, 0x26), 'J': (0x18, 0x34, 0x38), 'L': (0x26, 0x50, 0x4A), 'M': (0x3E, 0x72, 0x5E), 'N': (0x6C, 0x9E, 0x84),
    # světluška
    'O': (0x4E, 0x8A, 0x2E), 'P': (0x8C, 0xD0, 0x4A), 'Q': (0xC8, 0xFF, 0x8A), 'R': (0xF0, 0xFF, 0xD4),
    # beton
    'S': (0x28, 0x26, 0x26), 'T': (0x46, 0x44, 0x40), 'U': (0x68, 0x64, 0x5E), 'V': (0x8E, 0x8A, 0x80), 'X': (0xB6, 0xB0, 0xA2),
    # slonovina (slepý brouk)
    'k': (0x5A, 0x4E, 0x5C), 'm': (0x8E, 0x80, 0x84), 'n': (0xBE, 0xB0, 0xA4), 'o': (0xE0, 0xD6, 0xC4), 'p': (0xF8, 0xF2, 0xE4),
    # větev koruny
    'G': (0x2C, 0x24, 0x30), 'H': (0x48, 0x3E, 0x4A), 'Y': (0x68, 0x5C, 0x66), 'Z': (0x8C, 0x80, 0x86),
}


def grid(rows):
    assert len(rows) == 16 and all(len(r) == 16 for r in rows), [len(r) for r in rows]
    ic = Icon(16, 16)
    for y, r in enumerate(rows):
        for x, ch in enumerate(r):
            if ch != ".": ic.px(x, y, OUT if ch == "K" else PAL[ch])
    return ic.finish(seams=False)


# ═════ Razičův set: ocelová přilba Řádu s lumenitovým výbrusem místo lampy, kabátec podšitý tichou rudou,
#       kalhoty s lumenitovými chrániči kolen, okované boty s mízovým krystalem v podpatku ═════
DMINER_HAT = [
    "................",
    "................",
    ".......rsr......",
    ".....rsttsrq....",
    "....rsttsrrqv...",
    "...rsttsrrrqvv..",
    "..wwrsssrrrrqvvu",
    ".wCDCwrrrrrrqvvu",
    ".BEFDBrrirrrqvvu",
    ".CFDCBqqqqqqqvuu",
    ".wBCCwvvvvvvvvuu",
    "..wxxyyyyyyyyxwv",
    "..rssssssssrrrq.",
    "...qqqqqqqqqqq..",
    "................",
    "................"]
DMINER_CHEST = [
    "................",
    "......xyyx......",
    "....cdKxwKdb....",
    "..cdcdeKKddcbb..",
    ".cdecdefwedcbba.",
    ".cdecdeewwdcbba.",
    ".cddcdeiwwicbba.",
    ".cddcdddwwdcbba.",
    ".cddcCDdwwdcbba.",
    ".cddcDCdwwicbba.",
    ".hihcddcwwdcbgg.",
    ".ghgcdccwwdcbgg.",
    "...cbbbbwwbbba..",
    "...cdddcwwddcb..",
    "...baaaaabbaab..",
    "................"]
DMINER_LEGS = [
    "................",
    "...hiijjihhgg...",
    "...ghhhihhggg...",
    "...cdedddcccb...",
    "...cdeddKcdcb...",
    "...cdddcKcdcb...",
    "...cdddcbcdcb...",
    "...cdddb.bdcb...",
    "...CDEDb.bDCb...",
    "...DFEDb.bEDb...",
    "...BCCBb.bCBb...",
    "...cddcb.bdcb...",
    "...cddcb.bdcb...",
    "...deedb.bedb...",
    "...ccccb.bccb...",
    "................"]
DMINER_BOOTS = [
    "................",
    "....deeeeed.....",
    "....bcccccb.....",
    "....cdiddic.....",
    "....cdhddhc.....",
    "....cdiddic.....",
    "....cdhddhc.....",
    "....cdddddc.....",
    "....cdddddcrs...",
    "..cdeedddddrsst.",
    "..cdddddddcqrss.",
    "..b34bcccbbqqrr.",
    ".v2453wwwwwwwwv.",
    ".u1221uuuuuuuuu.",
    "................",
    "................"]


# ═════ Set mlžného dřevaře: bílá plstěná kapuce s jehlicí mlžné jedle za páskou, kabát pošitý bílou kůrou
#       s tmavými čárkami, kalhoty z jedlové plsti, boty s podrážkou z větve koruny (hvězdný prach) ═════
FOGLOG_HAT = [
    "................",
    "................",
    "......899.......",
    ".....89W98......",
    "....89WW987.....",
    "...789W99877.LM.",
    "..7899988877MN..",
    "..789998877LML..",
    "..JJJLJJJJJJJJ..",
    "..78v9988877766.",
    "..7889v8877766..",
    "..67888777666...",
    "...6677776666...",
    "................",
    "................",
    "................"]
FOGLOG_CHEST = [
    "................",
    ".....7LKKL6.....",
    "...789LKKL776...",
    "..899W9LL98776..",
    ".899v98JJ8v8776.",
    ".89998v9J98v766.",
    ".89v989JJ98876..",
    ".8998989J8v8776.",
    ".899.989JJ87.76.",
    ".8v9.v899J8v.76.",
    ".899.9889J877.6.",
    ".777.8v89J876...",
    ".....7777J776...",
    ".....6666I666...",
    "................",
    "................"]
FOGLOG_LEGS = [
    "................",
    "...7899887766...",
    "...JLLMLLLJJI...",
    "...LMNMMMLLLJ...",
    "...LMNMMKLMLJ...",
    "...LMMMLKLMLJ...",
    "...LMMMLJLMLJ...",
    "...LMMMJ.JMLJ...",
    "...LMNMJ.JNLJ...",
    "...LMMLJ.JMLJ...",
    "...LMMLJ.JMLJ...",
    "...LMMLJ.JMLJ...",
    "...MNNMJ.JNMJ...",
    "...JJJJI.IJJI...",
    "................",
    "................"]
FOGLOG_BOOTS = [
    "................",
    "....9889........",
    "....7777........",
    "....LMNML.......",
    "....LMMML.......",
    "....LNMML.......",
    "....LMMML.......",
    "....LMNMLL......",
    "...LMNMMMLJ.....",
    "..LMNNMMMLLJJ...",
    "..LMMMMMMMLLJJ..",
    "..JJLLLLLLJJJI..",
    ".GYZtYZYYtYZYYG.",
    ".GHHHHGHHHHGHHG.",
    "................",
    "................"]


# ═════ Set světluškáře: šedá kukla se skleněnou lucernou plnou mlžných světlušek, betonově šedý plášť s kapsami
#       (v každé cvrček), tmavé kalhoty s nášivkami světlušek, měkké boty podšité krovkami slepých brouků ═════
GLOWBUG_HAT = [
    "................",
    "......tsst......",
    "......sRQs......",
    "......rPOr......",
    "......qrrq......",
    ".....VXXXVU.....",
    "....VXXVVVUT....",
    "...VXXVVVVUUT...",
    "...VXVVVVVUUT...",
    "..TVVVUUUUUUTS..",
    "..TUSSSSSSSSTS..",
    "..TUS......STS..",
    "..TUS......STS..",
    "...TS......SS...",
    "................",
    "................"]
GLOWBUG_CHEST = [
    "................",
    ".....XVKKVU.....",
    "...VXXVKKVUUT...",
    "..VXXXVUUVUhgS..",
    ".VXXVVVUUVhgUTS.",
    ".VXVsQsUUhgUUTS.",
    ".VXVrPrUhgUUUTS.",
    ".VXVrOrhgVUUUTS.",
    ".VXVVVhgUVTTTTS.",
    ".VXV.gVVUVTU.TS.",
    ".VXV.VVUUVTU.TS.",
    ".UVU.VVUUTTU.ST.",
    ".....VVVVUU.....",
    ".....TTTTTT.....",
    "................",
    "................"]
GLOWBUG_LEGS = [
    "................",
    "...hiijjihhgg...",
    "...wxxxwwwwvv...",
    "...wxyxwwwwwv...",
    "...wxyxwKwwwv...",
    "...wxxxwKwPwv...",
    "...wxQxwvwOwv...",
    "...wPxwv.vwwv...",
    "...wxxwv.vwwv...",
    "...wxxwv.vwQv...",
    "...wxxwv.vwPv...",
    "...wxxwv.vwwv...",
    "...xyyxv.vyxv...",
    "...vvvvu.uvvu...",
    "................",
    "................"]
GLOWBUG_BOOTS = [
    "................",
    "................",
    "....nooon.......",
    "....mnnnm.......",
    "....xyyyx.......",
    "....xyyyx.......",
    "....xyyyx.......",
    "....xyyyxx......",
    "...nopopnmk.....",
    "..nopDopnnmkk...",
    "..nooooonnmmkk..",
    "..kmmmmmmmmmkk..",
    ".vwwwwwwwwwwwv..",
    "................",
    "................",
    "................"]


# ═════ Set tichého rybáře (docs/adr/0151): tmavý klobouk se svítícími mušemi ze šupin lumenek, vesta z černých šupin
#       inkoustovek přes fialovou košili, stříbřité brodicí kalhoty z úhoří kůže, boty s podrážkou z kořínků ═════
DFISH_HAT = [
    "................",
    "................",
    "................",
    ".....xyyyxw.....",
    "....xyyxxxwv....",
    "....xyxxxwwv.F..",
    "....xxxxwwwvEDE.",
    "....BCDCCBBA.E..",
    "..wxxxxxxwwwvv..",
    ".wxyyyyxxxxwwvv.",
    ".vwwwwwwwwwwvvu.",
    "..vvuuuuuuuuuu..",
    "................",
    "................",
    "................",
    "................"]
DFISH_CHEST = [
    "................",
    "......CDDC......",
    "....bcKDCKcb....",
    "..bcbcdKKdcbba..",
    ".bcdbcdcCdcbbaa.",
    ".bcdbdcdCcdbbaa.",
    ".bccbcdcCdcbbaa.",
    ".bcdbdcdCcdbbaa.",
    ".bccbcdcCdcbbaa.",
    ".bcdbdcdCcdbbaa.",
    ".hihbcdcCdcbagg.",
    ".ghgbdcdCcdbagg.",
    "...bbbbbCbbbba..",
    "...bcdcbCbcdcb..",
    "...aaaaaBaaaaa..",
    "................"]
DFISH_LEGS = [
    "................",
    "....g......g....",
    "....h......h....",
    "...rsiststirq...",
    "...rsttsssrrq...",
    "...rsCDsssrrq...",
    "...rsssssrrqq...",
    "...rsssrKrrrq...",
    "...rsssrqrrrq...",
    "...rssrq.qrrq...",
    "...rtsrq.qsrq...",
    "...rssrq.qrrq...",
    "...rssrq.qrrq...",
    "...wxxwv.vxwv...",
    "...vvvvu.uvvu...",
    "................"]
DFISH_BOOTS = [
    "................",
    "................",
    "....wxxxw.......",
    "....vwwwv.......",
    "....wxyxw.......",
    "....wxxxw.......",
    "....wxyxw.......",
    "....wxxxww......",
    "...wxyyxxwvv....",
    "..wxyyxxxwwvv...",
    "..wxxxxxxwwvvv..",
    "..vwwwwwwwvvvu..",
    ".hghhghhghhghhg.",
    "..g..g..g..g..g.",
    "................",
    "................"]


# ═════ Set nočního sadaře (docs/adr/0152): slaměný klobouk, na krempě se drží chomáčky mlhy, jantarová zástěra s kapsou švestek,
#       tmavé kalhoty se záplatami z kůry kořene, boty se svítícími tkaničkami z lusků lucernek ═════
DORCH_HAT = [
    "................",
    "................",
    "......nooon.....",
    ".....noppoonm...",
    ".....noooonnm...",
    ".....nnoonnmm...",
    ".....hhihhhhg...",
    "..mnooooonnnmmk.",
    ".mnoppooooonnmmk",
    ".kmmmmmmmmmmmmk.",
    "fe............ef",
    ".f............f.",
    "................",
    "................",
    "................",
    "................"]
DORCH_CHEST = [
    "................",
    "......xyyx......",
    "....wxKyyKxw....",
    "..wxwxyKKyxwxv..",
    ".wxxwjjjjjiwxvu.",
    ".wxxwjjjjiiwxvu.",
    ".wxxwjjjjiiwxvu.",
    ".wxxhjjjjiihxvu.",
    ".wxxhjjjjiihxvu.",
    ".wxxhiCDCiihxvu.",
    ".xyxhiDCDihhxvu.",
    "....hiiiiihh....",
    "....hiiiiihh....",
    "....ghhhhhgg....",
    "................",
    "................"]
DORCH_LEGS = [
    "................",
    "...hiijjihhgg...",
    "...wxxxwwwwvv...",
    "...wxyxwwwwwv...",
    "...wxyxwKwwwv...",
    "...wxxxwKwwwv...",
    "...wxxxwvwwwv...",
    "...wxxwv.vwwv...",
    "...hhgwv.vhgv...",
    "...h3hwv.v3hv...",
    "...hhgwv.vhgv...",
    "...wxxwv.vwwv...",
    "...xyyxv.vyxv...",
    "...vvvvu.uvvu...",
    "................",
    "................"]
DORCH_BOOTS = [
    "................",
    "................",
    "....hhhhh.......",
    "....g5h5g.......",
    "....hh5hh.......",
    "....g5h5g.......",
    "....hh5hh.......",
    "....ghhhhh......",
    "...ghiihhhgg....",
    "..ghiiihhhggg...",
    "..ghhhhhhhgggg..",
    "..gggggggggggg..",
    ".vwwwwwwwwwwwwv.",
    "................",
    "................",
    "................"]


SETS = {
    "DMSET_HAT": DMINER_HAT, "DMSET_CHEST": DMINER_CHEST, "DMSET_LEGS": DMINER_LEGS, "DMSET_BOOTS": DMINER_BOOTS,
    "FLSET_HAT": FOGLOG_HAT, "FLSET_CHEST": FOGLOG_CHEST, "FLSET_LEGS": FOGLOG_LEGS, "FLSET_BOOTS": FOGLOG_BOOTS,
    "GBSET_HAT": GLOWBUG_HAT, "GBSET_CHEST": GLOWBUG_CHEST, "GBSET_LEGS": GLOWBUG_LEGS, "GBSET_BOOTS": GLOWBUG_BOOTS,
    "DFSET_HAT": DFISH_HAT, "DFSET_CHEST": DFISH_CHEST, "DFSET_LEGS": DFISH_LEGS, "DFSET_BOOTS": DFISH_BOOTS,
    "DOSET_HAT": DORCH_HAT, "DOSET_CHEST": DORCH_CHEST, "DOSET_LEGS": DORCH_LEGS, "DOSET_BOOTS": DORCH_BOOTS,
}
SET_ICONS = {k: (lambda rows=v: grid(rows)) for k, v in SETS.items()}

if __name__ == "__main__":
    sheet([f() for f in SET_ICONS.values()], os.path.join(HERE, "gather3_sets_preview.png"), scale=12)
