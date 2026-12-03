"""
Sady oblečení pro Těžbu, Kácení a Chytání hmyzu v regionu 2 (docs/adr/0146) – 16 × 16, kreslené po pixelech.
Styl jako RPG ikony vybavení: rampy s posunem odstínu, světlo zleva shora, odlesky, švy, nýty, přezky, tmavý obrys
(doplní ho Icon.finish). Klíč barev = PAL, '.' = průhledné, 'K' = obrys uvnitř.
Náhled: python tools/skillart/gather2_sets.py → tools/skillart/gather2_sets_preview.png
"""
import os, sys
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from iconkit import Icon, sheet, OUT  # noqa: E402

PAL = {
    'a': (0x2E, 0x16, 0x18),
    'b': (0x58, 0x2C, 0x20),
    'c': (0x84, 0x48, 0x2A),
    'd': (0xAE, 0x6C, 0x3C),
    'e': (0xD2, 0x98, 0x5C),
    'f': (0xEE, 0xC4, 0x8A),
    'g': (0x4A, 0x22, 0x14),
    'h': (0x86, 0x4E, 0x1A),
    'i': (0xC4, 0x86, 0x26),
    'j': (0xEC, 0xBC, 0x48),
    'k': (0xFF, 0xE6, 0x96),
    'm': (0xB8, 0x3A, 0x14),
    'n': (0xF0, 0x86, 0x22),
    'o': (0xFF, 0xD0, 0x5A),
    'p': (0xFF, 0xF8, 0xD0),
    'q': (0x46, 0x48, 0x5E),
    'r': (0x74, 0x78, 0x90),
    's': (0xA8, 0xAE, 0xC2),
    't': (0xDA, 0xE0, 0xEC),
    'u': (0x14, 0x10, 0x18),
    'v': (0x28, 0x22, 0x2C),
    'w': (0x40, 0x38, 0x44),
    'x': (0x5E, 0x56, 0x60),
    'y': (0x86, 0x7E, 0x86),
    'A': (0x14, 0x18, 0x36),
    'B': (0x22, 0x30, 0x5E),
    'C': (0x34, 0x4C, 0x8A),
    'D': (0x52, 0x72, 0xB4),
    'E': (0x86, 0xA6, 0xD8),
    'F': (0x22, 0x40, 0xC0),
    'G': (0x8C, 0xC0, 0xFF),
    'L': (0xD0, 0xC6, 0xB0),
    '1': (0x3E, 0x0C, 0x1A),
    '2': (0x76, 0x16, 0x22),
    '3': (0xB0, 0x26, 0x2A),
    '4': (0xDC, 0x4A, 0x38),
    '5': (0xF6, 0x86, 0x62),
    'z': (0x22, 0x14, 0x1A),
    '6': (0x6C, 0x60, 0x5C),
    '7': (0xA2, 0x96, 0x86),
    '8': (0xD0, 0xC6, 0xB0),
    '9': (0xF2, 0xEC, 0xD8),
    'N': (0x3A, 0x36, 0x26),
    'O': (0x5E, 0x58, 0x3A),
    'P': (0x86, 0x7E, 0x52),
    'Q': (0xB0, 0xA6, 0x74),
    'R': (0xD4, 0xCA, 0x98),
    'S': (0x4A, 0x40, 0x26),
    'T': (0x7A, 0x6C, 0x42),
    'U': (0xA8, 0x98, 0x6A),
    'V': (0xD0, 0xC2, 0x94),
    'W': (0xEE, 0xE4, 0xC0),
    'I': (0x0C, 0x4A, 0x48),
    'J': (0x1E, 0x8A, 0x7C),
    'M': (0x4E, 0xC4, 0xAC),
    'X': (0xB0, 0xF0, 0xE0),
    'Y': (0x6A, 0x94, 0xAE),
    'Z': (0xDC, 0xF4, 0xFA),
}


def grid(rows):
    ic = Icon(16, 16)
    for y, r in enumerate(rows):
        for x, ch in enumerate(r):
            if ch != ".": ic.px(x, y, OUT if ch == "K" else PAL[ch])
    return ic.finish(seams=False)


# ═════ Horníkův set: kožená přilba s karbidovou lampou, kazajka s kšandami a kobaltem v kapse, plátěné kalhoty
#       s koženými chrániči kolen, okované boty s ocelovou špičkou a hřeby ═════
MINER_HAT = [
    "................",
    "................",
    ".......cdc......",
    ".....cdeffdcb...",
    "....cdeffeddcb..",
    "...cdeffedddcbb.",
    "..ggcdeeddddcbba",
    ".gikigcdddddcbba",
    ".hopnhcdddddcbba",
    ".ipnmicccccccbaa",
    ".ghiihbbbbbbbbaa",
    "..giijjjjkjjjihg",
    "..ddeeeeeeddddc.",
    "...bcccccccccb..",
    "................",
    "................"]
MINER_CHEST = [
    "................",
    "......xyyx......",
    "....cdKxwKdb....",
    "..xwcdeKKddcvv..",
    ".xxwcdejwjdcbvu.",
    ".xwwcdeewwdcbvu.",
    ".xwwcdedwwjcbvu.",
    ".xwwcdddwwdcbvu.",
    ".xwwcGFdwwjcbvu.",
    ".xwwcFFdwwdcbvu.",
    ".ijwcddcwwjcbhh.",
    ".ghwcdccwwdcbgg.",
    "...wbbbbwwbbbv..",
    "...wcdccwwdcbv..",
    "...vbbbbvvbbbv..",
    "................"]
MINER_LEGS = [
    "................",
    "...cdijkidcbb...",
    "...bccdhdcbbb...",
    "...CDEDDDCCCB...",
    "...CDEDDKCDCB...",
    "...CDDDCKCDCB...",
    "...CDDDCBCDCB...",
    "...CDDDB.BDCB...",
    "...CdeeB.BdcB...",
    "...dftdB.BtdB...",
    "...cddcB.BdcB...",
    "...CDDCB.BDCB...",
    "...CDDCB.BDCB...",
    "...EEEDB.BEDB...",
    "...CCCCB.BCCB...",
    "................"]
MINER_BOOTS = [
    "................",
    "....deeeeed.....",
    "....bcccccb.....",
    "....cdjLLic.....",
    "....cdhLLhc.....",
    "....cdjLLic.....",
    "....cdhLLhc.....",
    "....cdjddic.....",
    "....cdddddcrs...",
    "..cdeedddddrsst.",
    "..cdddddddcqrss.",
    "..bbcccccbbqqrr.",
    ".vwwwwwwwwwwwwv.",
    ".usuuusuuusuuus.",
    "................",
    "................"]


# ═════ Dřevorubcův set: kostkovaná vlněná čepice s bambulí, flanelová košile s koženými kšandami,
#       olivové plátěnky se záplatami na kolenou, vysoké šněrovací boty s vlněnými podkolenkami ═════
LUMBER_HAT = [
    "................",
    "................",
    ".......989......",
    "......79987.....",
    ".......676......",
    ".....234432.....",
    "....34z54z432...",
    "...345z54z4321..",
    "...zzzzzzzzzzz..",
    "...34z54z4z321..",
    "..9889889889876.",
    "..8778778778766.",
    "..7667667667666.",
    "...66666666666..",
    "................",
    "................"]
LUMBER_CHEST = [
    "................",
    ".....3998.......",
    "...4458KK8543...",
    "..222j222zj11z..",
    ".2444d3332c2212.",
    ".2444d3392c2212.",
    ".2444d3332c2212.",
    ".z222d222zc11z1.",
    ".244.d3392c2.12.",
    ".244.d3332c2.12.",
    ".244.d3332c2.12.",
    ".333.d229zc1.22.",
    ".....d3332c2....",
    ".....2121212....",
    "................",
    "................"]
LUMBER_LEGS = [
    "................",
    "...bcdijidccb...",
    "...OPQPPPPOON...",
    "...OPQPPKPOON...",
    "...OPPPOKOPON...",
    "...OPPPONOPON...",
    "...OPPON.NPON...",
    "...OdeeN.NdeN...",
    "...defdN.NedN...",
    "...cdddN.NddN...",
    "...OPPON.NPON...",
    "...OPPON.NPON...",
    "...899RN.N98N...",
    "...7777N.N77N...",
    "................",
    "................"]
LUMBER_BOOTS = [
    "................",
    "....98989.......",
    "....77777.......",
    "....cd4dc.......",
    "....cd3dc.......",
    "....ce4ec.......",
    "....cd3dc.......",
    "....cd4dc.......",
    "....cddddc......",
    "...cdeeddcbb....",
    "..cdeeedddccb...",
    "..cddddddcccbb..",
    "..bbccccccbbba..",
    ".vwwwwwwwwwwwv..",
    ".uvvuuvvuuvvuu..",
    "................"]


# ═════ Set lovce hmyzu: tropická helma s tyrkysovou páskou, vážkou a síťkou, vesta s lahvičkami (můra, vážka),
#       turistické pumpky s tyrkysovými podkolenkami, kotníkové boty s návleky ═════
BUG_HAT = [
    "................",
    "................",
    "......UVVU......",
    ".....UVWWVT.....",
    "....UVWWVVUT....",
    "....UVVVVUUT.J..",
    "....IJMJJJJIJMJ.",
    "..TUVVVVVUUUTSJ.",
    ".SUVWWVVVUUUTTS.",
    ".S87878787878S..",
    "..78787878787...",
    "..8.7.8.7.8.7...",
    "................",
    "................",
    "................",
    "................"]
BUG_CHEST = [
    "................",
    "....VWK..KUT....",
    "...UVWVKKVUTS...",
    "..UVVWVJJUVUTS..",
    "..UVVVUJJUUUTS..",
    "..UYZYUJJUYZTS..",
    "..UYXYUJJUYMTS..",
    "..UYMYUJJUYMTS..",
    "..UTTTUJJUTTTS..",
    "..UVVVUJJUVUTS..",
    "..UVTVUJJUTUTS..",
    "..UVTVUJJUTUTS..",
    "..UVVVUJJUUUTS..",
    "..STTTSIISTTSS..",
    "................",
    "................"]
BUG_LEGS = [
    "................",
    "...SjTTTTTTjS...",
    "...UVVVUUUUUT...",
    "...UVWVUKUUUT...",
    "...UVVVUKUUUT...",
    "...UVVVTSTUUT...",
    "..UVVVVT.TUUUT..",
    "..UVVVVT.TUUUT..",
    "..TUUUTT.TTUTS..",
    "...JMJJ...JMJ...",
    "...JXJI...JMI...",
    "...JMJI...JJI...",
    "...JJJI...JJI...",
    "...IIII...III...",
    "................",
    "................"]
BUG_BOOTS = [
    "................",
    "................",
    "....JMJJI.......",
    "....JXJJI.......",
    "....JMJJI.......",
    "....cdeec.......",
    "....cdeec.......",
    "....cddec.......",
    "....cddddcb.....",
    "...cdeeddccbb...",
    "..cdeeeeddccbb..",
    "..cddddddcccbb..",
    "..bbbccccbbbba..",
    ".vwwwwwwwwwwwv..",
    "................",
    "................"]


SETS = {
    "MSET_HAT": MINER_HAT, "MSET_CHEST": MINER_CHEST, "MSET_LEGS": MINER_LEGS, "MSET_BOOTS": MINER_BOOTS,
    "LSET_HAT": LUMBER_HAT, "LSET_CHEST": LUMBER_CHEST, "LSET_LEGS": LUMBER_LEGS, "LSET_BOOTS": LUMBER_BOOTS,
    "BSET_HAT": BUG_HAT, "BSET_CHEST": BUG_CHEST, "BSET_LEGS": BUG_LEGS, "BSET_BOOTS": BUG_BOOTS,
}
SET_ICONS = {k: (lambda rows=v: grid(rows)) for k, v in SETS.items()}

if __name__ == "__main__":
    sheet([f() for f in SET_ICONS.values()], os.path.join(HERE, "gather2_sets_preview.png"), scale=12)
