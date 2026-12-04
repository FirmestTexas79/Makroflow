package cz.uhk.macroflow.pokemon.arena

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Vzhled arény podle lokace (docs/adr/0038). */
enum class ArenaTheme {
    TOWN, MEADOW, FOREST, MOUNTAINS, CAVE_OPEN, CAVE_MAZE, WATER,
    // region 2, Doly a Hlubina (docs/adr/0131)
    ASH_PLAIN, ORCHARD, CANYON, MISTY_LAKE, SWAMP, MINES,
    ROOT_WATCH, ROOT_SIGNAL, ROOT_BRIDGE, ROOT_SLOPECAMP, ROOT_NAMELESS, ROOT_TEMPLE, ROOT_FOREST,
    /** Gladiátorská aréna pro souboje s trenéry (docs/adr/0078). */
    COLOSSEUM;

    companion object {
        fun fromBiome(name: String?): ArenaTheme = when (name) {
            "TOWN", "OZVENA" -> TOWN
            "MEADOW", "TOWER_FAIRY" -> MEADOW
            "FOREST", "HIDDEN_GROVE", "TOWER_FOREST" -> FOREST
            "MOUNTAINS", "SKY_PASS", "TOWER_ROCK", "TOWER_ICE" -> MOUNTAINS
            "CAVE_OPEN", "TOWER_CAVE" -> CAVE_OPEN
            "CAVE_MAZE", "TOWER_DORM" -> CAVE_MAZE
            "WATER", "LAKE", "TOWER_WATER" -> WATER
            "ASH_PLAIN", "TOWER_FIRE" -> ASH_PLAIN
            "QUIET_ORCHARD" -> ORCHARD
            "ECHO_CANYON", "SAND_TOMB", "ORE_SHAFT" -> CANYON
            "MISTY_LAKE" -> MISTY_LAKE
            "SWAMP", "ALCH_TOWER", "TOWER_POISON" -> SWAMP
            "MINES", "TOWER_ABYSS" -> MINES
            "ROOT_WATCH", "ROOT_CAMP", "ROOT_QUARRY" -> ROOT_WATCH
            "ROOT_SIGNAL" -> ROOT_SIGNAL
            "ROOT_BRIDGE", "ROOT_THRESHOLD" -> ROOT_BRIDGE
            "ROOT_SLOPECAMP" -> ROOT_SLOPECAMP
            "ROOT_NAMELESS" -> ROOT_NAMELESS
            "ROOT_TEMPLE", "ROOT_HEART" -> ROOT_TEMPLE
            "ROOT_FOREST", "ROOT_TRUNK" -> ROOT_FOREST
            else -> MEADOW
        }
    }
}

private fun c(hex: Long) = hex.toInt()

/** Paleta bloků. */
object M {
    val GRASS = Mat(Pattern.GRASS, c(0xFF3E7A2A), c(0xFF58A03A), c(0xFF6DB947), c(0xFF8CCB5A))
    val FLOWERS = Mat(Pattern.FLOWERS, c(0xFF3E7A2A), c(0xFF58A03A), c(0xFF6DB947), c(0xFF8CCB5A))
    val MOSS = Mat(Pattern.MOSS, c(0xFF2A5220), c(0xFF3B6E2C), c(0xFF4A8236), c(0xFF6A9C46))
    val PATH = Mat(Pattern.DIRT, c(0xFF8A6A42), c(0xFFA5845A), c(0xFFB89A6C), c(0xFFC7AB7E))
    val DIRT = Mat(Pattern.DIRT, c(0xFF5E3B1E), c(0xFF7A4E28), c(0xFF8E5E33), c(0xFF6B4423))
    val SAND = Mat(Pattern.SAND, c(0xFFC4AC74), c(0xFFDCC690), c(0xFFE8D5A2), c(0xFFF2E2B8))
    val STONE = Mat(Pattern.STONE, c(0xFF6A6E74), c(0xFF80858C), c(0xFF8E949A), c(0xFF9EA4AA))
    val BOULDER = Mat(Pattern.STONE, c(0xFF625C55), c(0xFF766F67), c(0xFF857D73), c(0xFF968E83))
    val DARK_STONE = Mat(Pattern.STONE, c(0xFF2A2A33), c(0xFF383844), c(0xFF464654), c(0xFF555566))
    val CAVE_WALL = Mat(Pattern.STONE, c(0xFF26222A), c(0xFF342E38), c(0xFF403A46), c(0xFF4C4654))
    val GRAVEL = Mat(Pattern.GRAVEL, c(0xFF6E6A62), c(0xFF858075), c(0xFF99948A), c(0xFFAFA99C))
    val CAVE_GRAVEL = Mat(Pattern.GRAVEL, c(0xFF2E2B2C), c(0xFF3C3839), c(0xFF4A4546), c(0xFF5A5455))
    val SNOW = Mat(Pattern.SNOW, c(0xFFC8D4E0), c(0xFFDDE6EF), c(0xFFEEF4FA), c(0xFFFFFFFF))
    val TILES = Mat(Pattern.TILES, c(0xFF8F9398), c(0xFFC9CDD2), c(0xFFE6E9EC), c(0xFFF7F8F9))
    val COBBLE = Mat(Pattern.COBBLE, c(0xFF4E4A48), c(0xFF7C7672), c(0xFF948E88), c(0xFF66615D))
    val BRICK = Mat(Pattern.BRICK, c(0xFFD8CFC4), c(0xFFA34B32), c(0xFFBF6242), c(0xFF8C3E2A))
    val PLASTER = Mat(Pattern.PLASTER, c(0xFFC8BFA8), c(0xFFEDE4CC), c(0xFFF6EFDC), c(0xFFDCD2B8))
    val PLANK = Mat(Pattern.PLANK, c(0xFF5A3A1E), c(0xFF8A5A2E), c(0xFFA06C38))
    val LEAF = Mat(Pattern.LEAF, c(0xFF25521F), c(0xFF2F6B27), c(0xFF3E8531), c(0xFF5AA040))
    val LEAF_LIGHT = Mat(Pattern.LEAF, c(0xFF2F6B27), c(0xFF3E8531), c(0xFF55A03C), c(0xFF79BB52))
    val LEAF_DARK = Mat(Pattern.LEAF, c(0xFF173816), c(0xFF1F4A1C), c(0xFF2A5E25), c(0xFF3C7A34))
    val LEAF_AUTUMN = Mat(Pattern.LEAF, c(0xFF7A3A12), c(0xFFB0601E), c(0xFFD08A2E), c(0xFFE8B048))
    val BARK = Mat(Pattern.BARK, c(0xFF3E2A18), c(0xFF5A3D22), c(0xFF6E4C2C), c(0xFF4A3220))
    val BIRCH = Mat(Pattern.BARK, c(0xFF3A3A3A), c(0xFFE8E4DA), c(0xFFD2CEC4), c(0xFFB8B2A6))
    val ROOF_RED = Mat(Pattern.ROOF, c(0xFF6E2418), c(0xFFA8382A), c(0xFFC24A36))
    val ROOF_BLUE = Mat(Pattern.ROOF, c(0xFF1E3050), c(0xFF2E4C7A), c(0xFF3E62A0))
    val ROOF_GREEN = Mat(Pattern.ROOF, c(0xFF1E4630), c(0xFF2E6A46), c(0xFF3E8458))
    val WATER = Mat(Pattern.WATER, c(0xFF1E5A8C), c(0xFF2A74AA), c(0xFF3A8CC4), c(0xFF9ED4F0))
    val CAVE_WATER = Mat(Pattern.WATER, c(0xFF0E2A3A), c(0xFF143A50), c(0xFF1C4C66), c(0xFF4FA8C8))
    val CRYSTAL_CYAN = Mat(Pattern.CRYSTAL, c(0xFF1A5A70), c(0xFF2FB5D8), c(0xFF7CE6FF), c(0xFFE8FDFF), emissive = true)
    val CRYSTAL_VIOLET = Mat(Pattern.CRYSTAL, c(0xFF4A2A70), c(0xFF8A55D8), c(0xFFB990FF), c(0xFFF2E6FF), emissive = true)
    val SILVER = Mat(Pattern.CRYSTAL, c(0xFF5E6A78), c(0xFF9AA8B8), c(0xFFCFD9E4), c(0xFFFFFFFF), emissive = true)
    val GOLD = Mat(Pattern.CRYSTAL, c(0xFF7A5210), c(0xFFD49A22), c(0xFFF2C94A), c(0xFFFFF2B0), emissive = true)
    val LAMP = Mat(Pattern.LAMP, c(0xFFB08A20), c(0xFFFFD66B), c(0xFFFFF0B0), emissive = true)
    val WINDOW = Mat(Pattern.WINDOW, c(0xFF3A2A1E), c(0xFF5B7FA8), c(0xFF5B7FA8), c(0xFFA8D0F0))
    val WINDOW_LIT = Mat(Pattern.WINDOW, c(0xFF3A2A1E), c(0xFFF2C66A), c(0xFFF2C66A), c(0xFFFFEBB0), emissive = true)
    val METAL = Mat(Pattern.METAL, c(0xFF1E2228), c(0xFF3A4048), c(0xFF5A626C))
    val RAIL = Mat(Pattern.METAL, c(0xFF3A3C40), c(0xFF6E737A), c(0xFF9AA0A8))
    val MUSHROOM = Mat(Pattern.MUSHROOM, c(0xFF8A2218), c(0xFFC0392B), c(0xFFD9534A), c(0xFFF4EDE0))
    val LILY = Mat(Pattern.LILY, c(0xFF2E6B2A), c(0xFF3E8A36), c(0xFF5AA64A))
    // aréna (docs/adr/0078)
    val ARENA_SAND = Mat(Pattern.SAND, c(0xFFB8925A), c(0xFFD2AE74), c(0xFFDDBC84), c(0xFFE8CC98))
    val SANDSTONE = Mat(Pattern.STONE, c(0xFF9C7A52), c(0xFFC4A274), c(0xFFD2B286), c(0xFFDCC096))
    val SANDSTONE_DARK = Mat(Pattern.STONE, c(0xFF6E5236), c(0xFF8A6A46), c(0xFF967552), c(0xFFA4835E))
    val MARBLE = Mat(Pattern.PLASTER, c(0xFFC8C0B0), c(0xFFE8E2D4), c(0xFFF2EDE2), c(0xFFDAD3C4))
    val ARCH_SHADOW = Mat(Pattern.STONE, c(0xFF1E1610), c(0xFF2C2118), c(0xFF34281E), c(0xFF3C2E22))
    val BANNER_RED = Mat(Pattern.PLASTER, c(0xFF6E1A14), c(0xFF9E2A1E), c(0xFFB43626), c(0xFF8A2218))
    val CLOTH = listOf(
        Mat(Pattern.PLASTER, c(0xFF7A2A20), c(0xFFA83A2C), c(0xFFB84A38), c(0xFF94342A)),
        Mat(Pattern.PLASTER, c(0xFF2A4470), c(0xFF3A5E96), c(0xFF4A70A8), c(0xFF34548A)),
        Mat(Pattern.PLASTER, c(0xFF8A7A30), c(0xFFC2A848), c(0xFFD2BA5A), c(0xFFB09A40)),
        Mat(Pattern.PLASTER, c(0xFF3A5A2A), c(0xFF52783A), c(0xFF628A48), c(0xFF4A6E34)),
        Mat(Pattern.PLASTER, c(0xFFB0A898), c(0xFFE0D8C8), c(0xFFECE6D8), c(0xFFD0C8B8)),
        Mat(Pattern.PLASTER, c(0xFF5A3A6E), c(0xFF7A5294), c(0xFF8A62A4), c(0xFF6A4884))
    )
    val SKIN = Mat(Pattern.PLASTER, c(0xFF9A6A48), c(0xFFC8946A), c(0xFFD4A47C), c(0xFFB88460))
    val REED = Mat(Pattern.LEAF, c(0xFF4A6A26), c(0xFF6A8C34), c(0xFF86A844), c(0xFFA8B45A))
}

/** Materiály regionu 2 a Hlubiny (docs/adr/0131). */
object MX {
    val ASH = Mat(Pattern.GRAVEL, c(0xFF2E2A2A), c(0xFF3C3636), c(0xFF4A4342), c(0xFF5A5250))
    val ASH_LIGHT = Mat(Pattern.SAND, c(0xFF5A524E), c(0xFF6E6560), c(0xFF7E746E), c(0xFF8E847C))
    val ASH_HILL = Mat(Pattern.STONE, c(0xFF5A4A48), c(0xFF6A5856), c(0xFF766462), c(0xFF84706C))
    val CHAR_STONE = Mat(Pattern.STONE, c(0xFF2A2626), c(0xFF3A3434), c(0xFF484040), c(0xFF564C4A))
    val CHAR_WOOD = Mat(Pattern.BARK, c(0xFF141010), c(0xFF221A18), c(0xFF2E2420), c(0xFF1A1412))
    val EMBER = Mat(Pattern.CRYSTAL, c(0xFF7A1A0A), c(0xFFD84A12), c(0xFFFF8A2A), c(0xFFFFD27A), emissive = true)
    val LAVA = Mat(Pattern.WATER, c(0xFFB82A0A), c(0xFFE8521A), c(0xFFFF8A2A), c(0xFFFFE08A), emissive = true)
    val RUIN = Mat(Pattern.BRICK, c(0xFF5A5250), c(0xFF6E6460), c(0xFF7E746E), c(0xFF4A4240))
    val APPLE_LEAF = Mat(Pattern.LEAF, c(0xFF2A5222), c(0xFF3A6E2C), c(0xFF4E8A38), c(0xFF6AA448))
    val BLOSSOM = Mat(Pattern.LEAF, c(0xFFB88AA0), c(0xFFE0B4C8), c(0xFFF2D2DE), c(0xFFFFF0F6))
    val APPLE = Mat(Pattern.PLASTER, c(0xFF7A1A16), c(0xFFC0302A), c(0xFFE05A44), c(0xFFA82A22))
    val HIVE = Mat(Pattern.PLANK, c(0xFF8A6A2A), c(0xFFC8A04A), c(0xFFDCB860))
    val CANYON_SAND = Mat(Pattern.SAND, c(0xFFB0703E), c(0xFFC8884E), c(0xFFD89A5E), c(0xFFE4AE74))
    val RED_ROCK = Mat(Pattern.STONE, c(0xFF7A3418), c(0xFF9A4622), c(0xFFAE5428), c(0xFFBC6434))
    val RED_ROCK_LIGHT = Mat(Pattern.STONE, c(0xFFA8643A), c(0xFFC87E4A), c(0xFFD8925A), c(0xFFE4A46C))
    val RED_ROCK_DARK = Mat(Pattern.STONE, c(0xFF4A1E10), c(0xFF642A16), c(0xFF74321A), c(0xFF843C20))
    val WET_SAND = Mat(Pattern.SAND, c(0xFF7A7460), c(0xFF8E8870), c(0xFF9C9680), c(0xFFAAA48E))
    val MIST_WATER = Mat(Pattern.WATER, c(0xFF3A5A66), c(0xFF4A6E7A), c(0xFF5A808A), c(0xFFB8D0D6))
    val PINK_FLOWER = Mat(Pattern.PLASTER, c(0xFFC0608A), c(0xFFF2A0C0), c(0xFFFFD0E0), c(0xFFE890B0))
    val WILLOW = Mat(Pattern.LEAF, c(0xFF3A5A3A), c(0xFF4E7248), c(0xFF628A58), c(0xFF7AA06A))
    val BOG_WATER = Mat(Pattern.WATER, c(0xFF1A2A1E), c(0xFF22362A), c(0xFF2C4434), c(0xFF5A7A5A))
    val MUD = Mat(Pattern.DIRT, c(0xFF2A2418), c(0xFF3A3020), c(0xFF463A28), c(0xFF322A1C))
    val DEAD_WOOD = Mat(Pattern.BARK, c(0xFF2A2620), c(0xFF3E3830), c(0xFF4E463C), c(0xFF34302A))
    val WISP_TEAL = Mat(Pattern.CRYSTAL, c(0xFF2AA49A), c(0xFF7EF0DC), c(0xFFC8FFF2), c(0xFFFFFFFF), emissive = true)
    val WISP_PINK = Mat(Pattern.CRYSTAL, c(0xFFC04A96), c(0xFFF2A8DC), c(0xFFFFD8F0), c(0xFFFFFFFF), emissive = true)
    val TOWER_STONE = Mat(Pattern.STONE, c(0xFF2E2838), c(0xFF3C3448), c(0xFF484058), c(0xFF564C66))
    val ORE = Mat(Pattern.CRYSTAL, c(0xFF6A3A1A), c(0xFFB06A2A), c(0xFFE0A04A), c(0xFFFFE0A0), emissive = true)
    val DEEP_SOIL = Mat(Pattern.DIRT, c(0xFF120E0C), c(0xFF1C1612), c(0xFF261E18), c(0xFF161210))
    val ROOT_BARK = Mat(Pattern.BARK, c(0xFF1E140E), c(0xFF2E2016), c(0xFF3C2A1C), c(0xFF241810))
    val GLOW_CAP = Mat(Pattern.CRYSTAL, c(0xFF1A6A60), c(0xFF3AC8B0), c(0xFF8AF4E0), c(0xFFE0FFF8), emissive = true)
    val ABYSS = Mat(Pattern.STONE, c(0xFF04060A), c(0xFF06080E), c(0xFF080A12), c(0xFF0A0C16))
    val RED_LAMP = Mat(Pattern.LAMP, c(0xFF8A1A10), c(0xFFFF3A2A), c(0xFFFF8A7A), emissive = true)
    val ROPE = Mat(Pattern.PLANK, c(0xFF6A5030), c(0xFF8E7048), c(0xFFA8865A))
    val CANVAS = Mat(Pattern.PLASTER, c(0xFF6A5E40), c(0xFF8E7E56), c(0xFF9E8E66), c(0xFF7E704C))
    val TENT_DARK = Mat(Pattern.PLASTER, c(0xFF141008), c(0xFF1E180E), c(0xFF241C12), c(0xFF1A140C))
    val PAPER = Mat(Pattern.PLASTER, c(0xFFB8AA88), c(0xFFDCD0B0), c(0xFFF0E8D0), c(0xFFC8BC9A))
    val TEMPLE_STONE = Mat(Pattern.STONE, c(0xFF262A3A), c(0xFF323850), c(0xFF3E4660), c(0xFF4A5270))
    val LUMEN = Mat(Pattern.CRYSTAL, c(0xFF1E3A8A), c(0xFF3A6AE0), c(0xFF8AB0FF), c(0xFFE0ECFF), emissive = true)
    val GLASS_VIOLET = Mat(Pattern.CRYSTAL, c(0xFF3A1A6A), c(0xFF6A3AB8), c(0xFFA878E8), c(0xFFE8D8FF), emissive = true)
    val GLASS_GOLD = Mat(Pattern.CRYSTAL, c(0xFF6A4A10), c(0xFFC8962A), c(0xFFF0C860), c(0xFFFFF0C0), emissive = true)
    val PALE_LEAF = Mat(Pattern.LEAF, c(0xFF3A4A48), c(0xFF4E605C), c(0xFF627670), c(0xFF7A8E86))
    val PALE_BARK = Mat(Pattern.BARK, c(0xFF5A5650), c(0xFF8A8478), c(0xFFA49E92), c(0xFF6E6A62))
    val LANTERN = Mat(Pattern.LAMP, c(0xFFC84A1A), c(0xFFFFA040), c(0xFFFFE0A0), emissive = true)

    /** Barva oblohy a země, než se aréna dopočítá. */
    fun fallback(t: ArenaTheme): Pair<Int, Int> = when (t) {
        ArenaTheme.TOWN -> c(0xFFB8DCF0) to c(0xFFC9CDD2)
        ArenaTheme.FOREST -> c(0xFF7E9E78) to c(0xFF3B6E2C)
        ArenaTheme.MOUNTAINS -> c(0xFFC4D6E6) to c(0xFF858075)
        ArenaTheme.CAVE_OPEN, ArenaTheme.CAVE_MAZE -> c(0xFF0A080C) to c(0xFF2E2B2C)
        ArenaTheme.WATER -> c(0xFFB8DCF0) to c(0xFF2A74AA)
        ArenaTheme.MEADOW -> c(0xFFB8DCF0) to c(0xFF58A03A)
        ArenaTheme.COLOSSEUM -> c(0xFFF2D6A8) to c(0xFFD2AE74)
        ArenaTheme.ASH_PLAIN -> c(0xFF8A5A4A) to c(0xFF3C3636)
        ArenaTheme.ORCHARD -> c(0xFFF2DCA8) to c(0xFF58A03A)
        ArenaTheme.CANYON -> c(0xFFF0C890) to c(0xFFC8884E)
        ArenaTheme.MISTY_LAKE -> c(0xFFC8D2D8) to c(0xFF4A6E7A)
        ArenaTheme.SWAMP -> c(0xFF4A5E52) to c(0xFF22362A)
        ArenaTheme.MINES -> c(0xFF140806) to c(0xFF3C3636)
        else -> c(0xFF0C1424) to c(0xFF1C1612)
    }
}

object Arenas {
    const val W = 480
    const val H = 288

    /** Kamera je pro všechny lokace stejná – Makromoni stojí vždy na stejném místě obrazovky. */
    val camera = Camera(V3(0f, 3f, -6f), 8f, 10f, 60f)

    /** Nohy soupeře a hráčova Makromona v pixelech arény (W × H). Hráč stojí pod dolním okrajem. */
    const val ENEMY_X = 336f
    const val ENEMY_Y = 162f
    const val PLAYER_X = 144f
    const val PLAYER_Y = 300f

    /** Výška podstavce soupeře. */
    const val PEDESTAL = 0.5f

    val enemyFoot: V3 = camera.unproject(ENEMY_X, ENEMY_Y, W, H, PEDESTAL)!!
    val playerFoot: V3 = camera.unproject(PLAYER_X, PLAYER_Y, W, H, 0f)!!

    /** Aréna W × (H + [extraTop]); obraz se prodlouží nahoru (víc oblohy a korun), scéna se neposune. */
    fun render(theme: ArenaTheme, seed: Int = 0, extraTop: Int = 0): IntArray =
        VoxelRenderer.render(scene(theme, seed), camera, W, H + extraTop, extraTop + H / 2f)

    /** Rozměry náhledu v 1/[div] rozlišení (šířka, výška). */
    fun previewSize(extraTop: Int, div: Int = PREVIEW_DIV): Pair<Int, Int> = W / div to (H + extraTop + div - 1) / div

    const val PREVIEW_DIV = 3

    /**
     * Rychlý náhled v 1/[div] rozlišení s hrubší stínovou mapou (docs/adr/0048) – ukáže se hned,
     * než se dopočítá plná aréna. Stejná kamera i scéna, takže po prolnutí nic neposkočí.
     */
    fun renderPreview(theme: ArenaTheme, seed: Int = 0, extraTop: Int = 0, div: Int = PREVIEW_DIV): IntArray {
        val (w, h) = previewSize(extraTop, div)
        return VoxelRenderer.render(scene(theme, seed), camera, w, h, (extraTop + H / 2f) / div, shadowSize = 256)
    }

    fun scene(theme: ArenaTheme, seed: Int = 0): Scene = when (theme) {
        ArenaTheme.MEADOW -> Builder(seed).meadow()
        ArenaTheme.TOWN -> Builder(seed).town()
        ArenaTheme.FOREST -> Builder(seed).forest()
        ArenaTheme.MOUNTAINS -> Builder(seed).mountains()
        ArenaTheme.CAVE_OPEN -> Builder(seed).caveOpen()
        ArenaTheme.CAVE_MAZE -> Builder(seed).caveMaze()
        ArenaTheme.WATER -> Builder(seed).water()
        ArenaTheme.COLOSSEUM -> Builder(seed).colosseum()
        ArenaTheme.ASH_PLAIN -> Builder(seed).ashPlain()
        ArenaTheme.ORCHARD -> Builder(seed).orchard()
        ArenaTheme.CANYON -> Builder(seed).canyon()
        ArenaTheme.MISTY_LAKE -> Builder(seed).mistyLake()
        ArenaTheme.SWAMP -> Builder(seed).swamp()
        ArenaTheme.MINES -> Builder(seed).mines()
        ArenaTheme.ROOT_WATCH -> Builder(seed).rootWatch()
        ArenaTheme.ROOT_SIGNAL -> Builder(seed).rootSignal()
        ArenaTheme.ROOT_BRIDGE -> Builder(seed).rootBridge()
        ArenaTheme.ROOT_SLOPECAMP -> Builder(seed).rootSlopeCamp()
        ArenaTheme.ROOT_NAMELESS -> Builder(seed).rootNameless()
        ArenaTheme.ROOT_TEMPLE -> Builder(seed).rootTemple()
        ArenaTheme.ROOT_FOREST -> Builder(seed).rootForest()
    }

    /** Pás mezi kamerou a Makromony – nic vysokého tam nesmí stát. */
    fun inClearZone(x: Float, z: Float, margin: Float = 0f): Boolean {
        val e = enemyFoot; val p = playerFoot
        // lichoběžník od hráče (a kamery) k soupeři
        if (z < p.z - 6f - margin || z > e.z + 2.2f + margin) return false
        val t = ((z - p.z) / (e.z - p.z)).coerceIn(0f, 1f)
        val cx = p.x + (e.x - p.x) * t
        val half = 2.6f + 0.6f * t + margin
        return abs(x - cx) < half
    }

    private class Builder(val seed: Int) {
        val boxes = ArrayList<Box>()
        val lights = ArrayList<PointLight>()
        val rnd = Random(seed * 7919 + 17)
        val E = enemyFoot
        val P = playerFoot

        fun box(x0: Float, y0: Float, z0: Float, x1: Float, y1: Float, z1: Float, m: Mat, shadow: Boolean = true) {
            boxes.add(Box(minOf(x0, x1), minOf(y0, y1), minOf(z0, z1), maxOf(x0, x1), maxOf(y0, y1), maxOf(z0, z1), m, shadow))
        }

        fun ground(m: Mat, y: Float = 0f) = box(-40f, y - 3f, -12f, 50f, y, 80f, m)

        fun r(a: Float, b: Float) = a + rnd.nextFloat() * (b - a)

        fun free(x: Float, z: Float, margin: Float = 1f) = !inClearZone(x, z, margin)

        /** Podstavec soupeře (výška [PEDESTAL]) se schodem. */
        fun pedestal(top: Mat, w: Float = 3.2f, d: Float = 3f) {
            box(E.x - w / 2, 0f, E.z - d / 2 + 0.3f, E.x + w / 2, PEDESTAL, E.z + d / 2 + 0.3f, top)
        }

        fun tree(x: Float, z: Float, h: Float, leaf: Mat, trunk: Mat = M.BARK, size: Float = 1.5f) {
            box(x - 0.4f, 0f, z - 0.4f, x + 0.4f, h, z + 0.4f, trunk)
            box(x - size, h - 0.6f, z - size, x + size, h + 1.4f, z + size, leaf)
            box(x - size + 0.6f, h + 1.4f, z - size + 0.6f, x + size - 0.6f, h + 2.2f, z + size - 0.6f, leaf)
            repeat(3) {
                val ox = r(-size, size); val oz = r(-size, size)
                box(x + ox - 0.5f, h - 1f + r(0f, 1.6f), z + oz - 0.5f, x + ox + 0.5f, h + r(0.2f, 1.8f), z + oz + 0.5f, leaf)
            }
        }

        fun pine(x: Float, z: Float, h: Float, leaf: Mat) {
            box(x - 0.35f, 0f, z - 0.35f, x + 0.35f, h * 0.35f, z + 0.35f, M.BARK)
            var y = h * 0.25f; var s = 1.7f
            while (s > 0.3f) { box(x - s, y, z - s, x + s, y + 0.9f, z + s, leaf); y += 0.8f; s -= 0.45f }
        }

        fun bush(x: Float, z: Float, s: Float, m: Mat) {
            box(x - s, 0f, z - s * 0.8f, x + s, s * 1.1f, z + s * 0.8f, m)
            box(x - s * 0.5f, s * 1.1f, z - s * 0.4f, x + s * 0.6f, s * 1.5f, z + s * 0.4f, m)
        }

        fun tufts(n: Int, m: Mat, area: (Float, Float) -> Boolean = { _, _ -> true }) {
            repeat(n) {
                val x = r(-10f, 18f); val z = r(-2f, 20f)
                if (!area(x, z)) return@repeat
                if (abs(x - E.x) < 1.8f && abs(z - E.z - 0.3f) < 1.8f) return@repeat
                if (abs(x - P.x) < 1.2f && abs(z - P.z) < 1.2f) return@repeat
                val hh = r(0.15f, 0.35f)
                box(x - 0.09f, 0f, z - 0.09f, x + 0.09f, hh, z + 0.09f, m, shadow = false)
                box(x + 0.12f, 0f, z - 0.06f, x + 0.26f, hh * 0.7f, z + 0.08f, m, shadow = false)
            }
        }

        fun scene(atm: Atmosphere) = Scene(boxes, atm, seed)

        /** Vzdálené pohoří (stupňovité, v mlze) – vyplní oblohu nad obzorem. */
        fun range(z0: Float, hMin: Float, hMax: Float, rock: Mat, snow: Mat?) {
            var x = -120f
            while (x < 140f) {
                val w = r(10f, 22f); val hh = r(hMin, hMax); val z = z0 + r(0f, 20f)
                var y = 0f; var inset = 0f
                while (y < hh) {
                    val step = r(2f, 4f)
                    val top = minOf(hh, y + step)
                    box(x + inset, y, z + inset * 0.5f, x + w - inset, top, z + 30f, if (snow != null && top > hh * 0.78f) snow else rock, shadow = false)
                    y = top; inset += r(1f, 2.4f)
                    if (inset * 2 > w - 2f) break
                }
                x += w * r(0.55f, 0.9f)
            }
        }

        /** Klenba korun nad hlavou (Hvozd) – s průhledy na oblohu. */
        fun canopy(m: Mat, m2: Mat) {
            var z = -4f
            while (z < 30f) {
                var x = -16f
                while (x < 28f) {
                    if (rnd.nextFloat() > 0.28f) {
                        val y = r(7f, 9.5f)
                        box(x, y, z, x + r(2f, 4f), y + r(1f, 2.2f), z + r(2f, 3.5f), if (rnd.nextFloat() > 0.3f) m else m2)
                    }
                    x += r(2.2f, 3.6f)
                }
                z += r(2.2f, 3.2f)
            }
        }

        // ── Louka ──
        fun meadow(): Scene {
            ground(M.FLOWERS)
            // vyšlapaná cestička loukou
            var z = -4f
            while (z < 26f) {
                val x = 7.5f + sin(z * 0.28f) * 2.2f - z * 0.1f
                box(x - 0.9f, 0f, z, x + 0.9f, 0.03f, z + 0.5f, M.PATH, shadow = false)
                z += 0.5f
            }
            pedestal(M.GRASS)
            box(E.x - 1.1f, 0f, E.z + 1.8f, E.x + 1.7f, 0.9f, E.z + 2.6f, M.GRASS)
            // živý plot a stromy vzadu
            var x = -16f
            while (x < 30f) {
                if (abs(x - (7.5f + sin(19f * 0.28f) * 2.2f - 1.9f)) > 1.5f) box(x, 0f, 19f, x + 2f, r(1.6f, 2.4f), 20.4f, M.LEAF)
                x += 2f
            }
            for ((tx, tz) in listOf(-7.5f to 7f, -10f to 13f, -6f to 16.5f, 13.5f to 15f, 18f to 11f, 22f to 17.5f, -13f to 22f, 3f to 23f, 10f to 24f)) {
                if (free(tx, tz, 1.5f)) tree(tx, tz, r(2.6f, 3.6f), if (rnd.nextFloat() > 0.8f) M.LEAF_LIGHT else M.LEAF)
            }
            for ((bx, bz) in listOf(-4.5f to 4f, 10f to 4.5f, 11.5f to 8.5f, -5f to 10.5f, 15f to 6f)) if (free(bx, bz, 0.5f)) bush(bx, bz, r(0.6f, 0.9f), M.LEAF_LIGHT)
            // plot z kůlů vpravo
            var fz = 5f
            while (fz < 17f) { box(14.8f, 0f, fz, 15.1f, 1.1f, fz + 0.3f, M.PLANK); fz += 2f }
            box(14.85f, 0.7f, 5f, 15.05f, 0.85f, 17.3f, M.PLANK)
            // druhá řada stromů v dálce
            var bx = -30f
            while (bx < 45f) { tree(bx + r(-1f, 1f), r(30f, 36f), r(3f, 5f), if (rnd.nextFloat() > 0.6f) M.LEAF_LIGHT else M.LEAF); bx += r(4f, 6f) }
            range(80f, 14f, 30f, Mat(Pattern.STONE, c(0xFF6F8AA0), c(0xFF7C98AE), c(0xFF86A2B8), c(0xFF92ACC0)), M.SNOW)
            tufts(90, M.LEAF_LIGHT)
            return scene(Atmosphere(c(0xFF5BA8E8), c(0xFFCDE8F5), c(0xFFCDE8F5), 16f, 170f, 0.8f,
                light = c(0xFFFFF6E4), ambient = 0.64f, sun = V3(-1f, 1.1f, 0.1f)))
        }

        // ── Město ──
        fun town(): Scene {
            ground(M.TILES)
            // dlážděný okraj náměstí
            box(-40f, 0f, 19f, 50f, 0.04f, 21f, M.COBBLE, shadow = false)
            // pódium soupeře
            box(E.x - 1.8f, 0f, E.z - 1.3f, E.x + 1.8f, PEDESTAL, E.z + 1.9f, M.STONE)
            // domy vzadu
            house(-15f, 23f, 6f, M.PLASTER, M.ROOF_RED, 4f)
            house(-8.5f, 23.5f, 5f, M.BRICK, M.ROOF_BLUE, 3.6f)
            house(-2f, 23f, 6.5f, M.PLASTER, M.ROOF_GREEN, 4.6f)
            house(5.5f, 23.5f, 5.5f, M.BRICK, M.ROOF_RED, 4f)
            house(12f, 23f, 6f, M.PLASTER, M.ROOF_BLUE, 4.4f)
            house(19f, 23.5f, 5f, M.BRICK, M.ROOF_GREEN, 3.8f)
            // kašna vlevo
            val fx = -6.5f; val fz = 8.5f
            box(fx - 2f, 0f, fz - 2f, fx + 2f, 0.7f, fz + 2f, M.COBBLE)
            box(fx - 1.6f, 0.55f, fz - 1.6f, fx + 1.6f, 0.62f, fz + 1.6f, M.WATER, shadow = false)
            box(fx - 0.3f, 0.6f, fz - 0.3f, fx + 0.3f, 1.8f, fz + 0.3f, M.COBBLE)
            box(fx - 0.7f, 1.8f, fz - 0.7f, fx + 0.7f, 2.1f, fz + 0.7f, M.COBBLE)
            // lampy
            for ((lx, lz) in listOf(-3.5f to 13.5f, 12f to 15f, 16f to 5f, -1f to 20f)) {
                box(lx - 0.12f, 0f, lz - 0.12f, lx + 0.12f, 2.6f, lz + 0.12f, M.METAL)
                box(lx - 0.3f, 2.6f, lz - 0.3f, lx + 0.3f, 3.1f, lz + 0.3f, M.LAMP, shadow = false)
                box(lx - 0.36f, 3.1f, lz - 0.36f, lx + 0.36f, 3.2f, lz + 0.36f, M.METAL)
                lights.add(PointLight(V3(lx, 2.8f, lz), c(0xFFFFD68A), 3.5f, 0.35f))
            }
            // truhlíky s keři
            for ((px, pz) in listOf(9.5f to 7f, 13f to 9.5f, -3.5f to 4f)) {
                box(px - 0.9f, 0f, pz - 0.6f, px + 0.9f, 0.5f, pz + 0.6f, M.PLANK)
                box(px - 0.8f, 0.5f, pz - 0.5f, px + 0.8f, 1.2f, pz + 0.5f, M.LEAF_LIGHT)
            }
            for ((tx, tz) in listOf(-11f to 12f, 18f to 12f, -13f to 19f, 24f to 18f)) tree(tx, tz, 3f, M.LEAF)
            // kostel s věží za domy
            box(1f, 0f, 31f, 9f, 7f, 40f, M.PLASTER)
            for (i in 0 until 5) box(0.6f, 7f + i * 0.6f, 30.6f + i * 0.9f, 9.4f, 7.6f + i * 0.6f, 40.4f - i * 0.9f, M.ROOF_RED)
            box(3f, 0f, 28.5f, 7f, 16f, 32.5f, M.PLASTER)
            box(4.2f, 12.2f, 28.4f, 5.8f, 13.8f, 28.5f, M.WINDOW_LIT)
            box(2.7f, 16f, 28.2f, 7.3f, 16.6f, 32.8f, M.COBBLE)
            for (i in 0 until 5) { val k = i * 0.45f; box(3f + k, 16.6f + i * 1.2f, 28.5f + k, 7f - k, 17.8f + i * 1.2f, 32.5f - k, M.ROOF_BLUE) }
            box(4.85f, 22.6f, 30.35f, 5.15f, 24.2f, 30.65f, M.GOLD)
            range(90f, 14f, 26f, Mat(Pattern.STONE, c(0xFF7890A6), c(0xFF849CB2), c(0xFF8EA6BA), c(0xFF9AB0C4)), M.SNOW)
            return scene(Atmosphere(c(0xFF5FA6E6), c(0xFFD6ECF6), c(0xFFD6ECF6), 18f, 170f, 0.8f,
                light = c(0xFFFFF4E2), ambient = 0.66f, sun = V3(-1f, 1.1f, 0.15f), lights = lights))
        }

        // ── Gladiátorská aréna (docs/adr/0078) ──
        fun colosseum(): Scene {
            ground(M.ARENA_SAND)
            // světlejší uhlazené skvrny v písku
            repeat(40) {
                val x = r(-14f, 22f); val z = r(-3f, 17f)
                box(x, 0f, z, x + r(0.6f, 2f), 0.02f, z + r(0.5f, 1.4f), M.SAND, shadow = false)
            }
            // nízký písečný val soupeře
            box(E.x - 1.7f, 0f, E.z - 1.2f, E.x + 1.7f, PEDESTAL, E.z + 1.8f, M.ARENA_SAND)

            // ovál arény kolem obou bojovníků; za kamerou nic (výhled zůstane volný)
            val cx = (E.x + P.x) / 2f; val cz = P.z + 1f
            val R = 18.5f
            fun ring(r0: Float, r1: Float, y0: Float, y1: Float, m: Mat, stepDeg: Float = 4f, skip: (Float) -> Boolean = { false }) {
                var a = -14f
                while (a <= 194f) {
                    if (!skip(a)) {
                        val rad = Math.toRadians(a.toDouble())
                        val rm = (r0 + r1) / 2f
                        val x = cx + rm * cos(rad).toFloat(); val z = cz + rm * sin(rad).toFloat()
                        val half = maxOf((r1 - r0) / 2f, rm * Math.toRadians(stepDeg.toDouble()).toFloat() / 2f + 0.05f)
                        box(x - half, y0, z - half, x + half, y1, z + half, m)
                    }
                    a += stepDeg
                }
            }
            val gate = { a: Float -> abs(a - 90f) < 7f }
            // podium – zeď kolem písku, uprostřed vzadu brána
            ring(R, R + 1.2f, 0f, 2.6f, M.SANDSTONE, skip = gate)
            ring(R - 0.25f, R + 1.4f, 2.6f, 2.95f, M.MARBLE)
            // brána: tmavý průchod, mříž a oblouk
            val gz = cz + R
            box(cx - 2.2f, 0f, gz + 0.6f, cx + 2.2f, 2.6f, gz + 1.8f, M.ARCH_SHADOW)
            var gx = cx - 2f
            while (gx <= cx + 2f) { box(gx - 0.07f, 0f, gz + 0.3f, gx + 0.07f, 2.6f, gz + 0.45f, M.METAL); gx += 0.5f }
            box(cx - 2.2f, 1.6f, gz + 0.3f, cx + 2.2f, 1.75f, gz + 0.45f, M.METAL)
            box(cx - 2.6f, 0f, gz - 0.1f, cx - 2.1f, 2.6f, gz + 1.2f, M.SANDSTONE_DARK)
            box(cx + 2.1f, 0f, gz - 0.1f, cx + 2.6f, 2.6f, gz + 1.2f, M.SANDSTONE_DARK)
            // prapory na podiu
            var ba = 10f
            while (ba < 175f) {
                if (abs(ba - 90f) > 12f) {
                    val rad = Math.toRadians(ba.toDouble())
                    val bx = cx + (R - 0.05f) * cos(rad).toFloat(); val bz = cz + (R - 0.05f) * sin(rad).toFloat()
                    box(bx - 0.45f, 0.7f, bz - 0.45f, bx + 0.45f, 2.55f, bz + 0.45f, M.BANNER_RED, shadow = false)
                    box(bx - 0.46f, 2.25f, bz - 0.46f, bx + 0.46f, 2.4f, bz + 0.46f, M.GOLD, shadow = false)
                }
                ba += 22f
            }
            // hlediště: stupně, na nich diváci
            for (i in 0 until 6) {
                val r0 = R + 1.2f + i * 1.15f
                val top = 2.95f + (i + 1) * 0.75f
                ring(r0, r0 + 1.15f, 2.95f, top, if (i % 2 == 0) M.SANDSTONE else M.SANDSTONE_DARK)
                var a = -12f
                while (a <= 192f) {
                    if (rnd.nextFloat() < 0.62f) {
                        val rad = Math.toRadians((a + r(-1.2f, 1.2f)).toDouble())
                        val rr = r0 + 0.55f
                        val x = cx + rr * cos(rad).toFloat(); val z = cz + rr * sin(rad).toFloat()
                        val cloth = M.CLOTH[rnd.nextInt(M.CLOTH.size)]
                        box(x - 0.24f, top, z - 0.2f, x + 0.24f, top + 0.62f, z + 0.2f, cloth)
                        box(x - 0.15f, top + 0.62f, z - 0.15f, x + 0.15f, top + 0.92f, z + 0.15f, M.SKIN)
                    }
                    a += 3.2f
                }
            }
            // vnější zeď s arkádami (dvě patra oblouků)
            val outer = R + 1.2f + 6 * 1.15f
            ring(outer, outer + 1.4f, 0f, 13.5f, M.SANDSTONE)
            var aa = -10f
            while (aa <= 190f) {
                val rad = Math.toRadians(aa.toDouble())
                val x = cx + (outer - 0.05f) * cos(rad).toFloat(); val z = cz + (outer - 0.05f) * sin(rad).toFloat()
                for ((y0, y1) in listOf(8.0f to 10.2f, 11.0f to 12.7f)) {
                    box(x - 0.55f, y0, z - 0.55f, x + 0.55f, y1, z + 0.55f, M.ARCH_SHADOW, shadow = false)
                    box(x - 0.7f, y1, z - 0.7f, x + 0.7f, y1 + 0.18f, z + 0.7f, M.MARBLE, shadow = false)
                }
                aa += 6f
            }
            ring(outer - 0.2f, outer + 1.6f, 13.5f, 14f, M.MARBLE)
            // ohniště po stranách
            for (a in listOf(28f, 62f, 118f, 152f)) {
                val rad = Math.toRadians(a.toDouble())
                val x = cx + (R - 1.4f) * cos(rad).toFloat(); val z = cz + (R - 1.4f) * sin(rad).toFloat()
                if (!free(x, z, 0.8f)) continue
                box(x - 0.22f, 0f, z - 0.22f, x + 0.22f, 1.5f, z + 0.22f, M.METAL)
                box(x - 0.5f, 1.5f, z - 0.5f, x + 0.5f, 1.75f, z + 0.5f, M.METAL)
                box(x - 0.35f, 1.75f, z - 0.35f, x + 0.35f, 2.2f, z + 0.35f, M.LAMP, shadow = false)
                lights.add(PointLight(V3(x, 2.1f, z), c(0xFFFFB45A), 4f, 0.45f))
            }
            return scene(Atmosphere(c(0xFF4F8ED6), c(0xFFF2D6A8), c(0xFFF0D8B0), 24f, 170f, 0.6f,
                light = c(0xFFFFEAC8), ambient = 0.62f, sun = V3(-0.9f, 1f, -0.25f), lights = lights))
        }

        fun house(x0: Float, z0: Float, w: Float, wall: Mat, roof: Mat, h: Float) {
            val x1 = x0 + w; val z1 = z0 + 5f
            box(x0, 0f, z0, x1, h, z1, wall)
            box(x0 - 0.1f, 0f, z0 - 0.1f, x1 + 0.1f, 0.5f, z1 + 0.1f, M.COBBLE)
            // okna a dveře na přední stěně
            val door = x0 + w / 2f - 0.5f
            box(door, 0f, z0 - 0.08f, door + 1f, 1.8f, z0, M.PLANK)
            var wx = x0 + 0.7f
            while (wx + 1f < x1 - 0.5f) {
                if (wx + 1f < door - 0.2f || wx > door + 1.2f)
                    box(wx, 1.4f, z0 - 0.06f, wx + 1f, 2.4f, z0, if (rnd.nextFloat() > 0.75f) M.WINDOW_LIT else M.WINDOW)
                wx += 1.6f
            }
            if (h > 3.9f) { var ux = x0 + 0.7f; while (ux + 1f < x1 - 0.4f) { box(ux, 2.8f, z0 - 0.06f, ux + 1f, 3.6f, z0, M.WINDOW); ux += 1.6f } }
            // stupňovitá střecha
            for (i in 0 until 4) {
                val inset = i * 0.65f
                box(x0 - 0.35f, h + i * 0.5f, z0 - 0.35f + inset, x1 + 0.35f, h + (i + 1) * 0.5f, z1 + 0.35f - inset, roof)
            }
            box(x1 - 1.4f, h + 1f, z0 + 3f, x1 - 0.6f, h + 3f, z0 + 3.8f, M.BRICK)
        }

        // ── Hvozd ──
        fun forest(): Scene {
            ground(M.MOSS)
            var z = -4f
            while (z < 30f) {
                val x = 8f + sin(z * 0.22f + 1f) * 2.5f
                box(x - 0.8f, 0f, z, x + 0.8f, 0.03f, z + 0.5f, M.PATH, shadow = false)
                z += 0.5f
            }
            pedestal(M.MOSS)
            // kořeny kolem podstavce
            box(E.x - 2.2f, 0f, E.z + 0.2f, E.x - 1.4f, 0.3f, E.z + 0.6f, M.BARK)
            box(E.x + 1.5f, 0f, E.z - 0.4f, E.x + 2.4f, 0.25f, E.z, M.BARK)
            // husté stromy
            val spots = listOf(-6f to 2f, -8.5f to 7f, -5.5f to 11f, -10f to 14f, -4f to 17f, 1f to 19f, 6f to 21f, 12f to 18f,
                15f to 13f, 17f to 7f, 20f to 16f, -12f to 20f, 9f to 26f, -1f to 25f, 14.5f to 23f, 22f to 22f, -14f to 9f, 12.5f to 2.5f, 15.5f to 3f, 11f to 14.5f, 19f to 3f)
            for ((tx, tz) in spots) if (free(tx, tz, 1.4f)) {
                if (rnd.nextFloat() > 0.35f) tree(tx, tz, r(5f, 7f), if (rnd.nextFloat() > 0.85f) M.LEAF_AUTUMN else M.LEAF_DARK, M.BARK, r(1.6f, 2.2f))
                else pine(tx, tz, r(6f, 8f), M.LEAF_DARK)
            }
            // padlý kmen, houby, kapradí
            box(10f, 0f, 9f, 14.5f, 0.8f, 9.8f, M.BARK)
            for ((mx, mz) in listOf(-3f to 6f, 11f to 5f, 12.2f to 10.4f, -4.2f to 9f, 5.8f to 12f)) if (free(mx, mz, 0f)) {
                box(mx - 0.08f, 0f, mz - 0.08f, mx + 0.08f, 0.28f, mz + 0.08f, M.MUSHROOM)
                box(mx - 0.28f, 0.28f, mz - 0.28f, mx + 0.28f, 0.46f, mz + 0.28f, M.MUSHROOM)
            }
            for ((bx, bz) in listOf(-3.5f to 2f, 9.5f to 3f, -4f to 13f, 13f to 4.5f, 16f to 10f, 3f to 16f)) if (free(bx, bz, 0.4f)) bush(bx, bz, r(0.5f, 0.8f), M.LEAF)
            canopy(M.LEAF_DARK, M.LEAF)
            tufts(200, M.LEAF)
            // světlušky
            repeat(10) {
                val fx = r(-6f, 16f); val fz = r(2f, 18f); val fy = r(0.6f, 2.4f)
                if (free(fx, fz, 0f)) {
                    box(fx - 0.05f, fy, fz - 0.05f, fx + 0.05f, fy + 0.1f, fz + 0.05f, M.LAMP, shadow = false)
                    lights.add(PointLight(V3(fx, fy, fz), c(0xFFE8FF9A), 1.6f, 0.3f))
                }
            }
            return scene(Atmosphere(c(0xFF7FB0C8), c(0xFFB8D8C0), c(0xFF5E7E5A), 9f, 36f, 0.9f,
                light = c(0xFFFFEFC4), ambient = 0.5f, sun = V3(-0.35f, 1f, -0.3f), lights = lights))
        }

        // ── Hory ──
        fun mountains(): Scene {
            ground(M.GRAVEL)
            // kamenné plotny v zemi
            repeat(40) {
                val x = r(-12f, 20f); val z = r(-2f, 18f)
                box(x, 0f, z, x + r(0.8f, 2f), 0.04f, z + r(0.8f, 1.6f), M.STONE, shadow = false)
            }
            // skalní římsa soupeře
            box(E.x - 1.8f, 0f, E.z - 1.2f, E.x + 1.8f, PEDESTAL, E.z + 1.8f, M.STONE)
            box(E.x - 1.2f, 0f, E.z + 1.8f, E.x + 2.6f, 1.6f, E.z + 3.2f, M.BOULDER)
            // rozeklané skály vzadu – bloky různé hloubky a výšky, mezi nimi prosvítají štíty
            var cx = -34f
            while (cx < 44f) {
                val w = r(2.5f, 5f); val z0 = r(17f, 23f); val hh = r(1.5f, 6.5f)
                box(cx, 0f, z0, cx + w, hh, 40f, if (rnd.nextFloat() > 0.3f) M.STONE else M.BOULDER)
                if (hh > 3.5f) box(cx + r(0f, 0.8f), hh, z0 + r(0.4f, 1.5f), cx + w - r(0f, 0.8f), hh + r(1f, 3f), 40f, M.STONE)
                if (hh > 4.5f) box(cx, hh, z0, cx + w, hh + 0.25f, z0 + r(0.8f, 1.8f), M.SNOW)
                cx += w
            }
            // skalní stěna vpravo a vlevo (schody)
            box(13f, 0f, 6f, 30f, 2.2f, 18f, M.STONE)
            box(15f, 2.2f, 8f, 30f, 4.2f, 18f, M.BOULDER)
            box(15f, 4.2f, 8f, 30f, 4.45f, 11f, M.SNOW)
            box(-30f, 0f, 5f, -8.5f, 1.8f, 18f, M.STONE)
            box(-30f, 1.8f, 8f, -10f, 3.6f, 18f, M.BOULDER)
            // balvany
            for ((bx, bz) in listOf(-4.5f to 3f, 9.5f to 3.5f, -6f to 9f, 10f to 11f, -3f to 13f)) if (free(bx, bz, 0.6f)) {
                val s = r(0.6f, 1.1f)
                box(bx - s, 0f, bz - s, bx + s, s * 1.3f, bz + s, M.BOULDER)
            }
            // vzdálené štíty
            range(45f, 18f, 40f, M.STONE, M.SNOW)
            for ((px, pz, ph) in listOf(Triple(-20f, 60f, 24f), Triple(5f, 72f, 34f), Triple(30f, 62f, 26f), Triple(-45f, 70f, 28f), Triple(55f, 75f, 30f))) {
                box(px - 14f, 0f, pz - 6f, px + 14f, ph * 0.6f, pz + 6f, M.STONE, shadow = false)
                box(px - 9f, ph * 0.6f, pz - 4f, px + 9f, ph * 0.85f, pz + 4f, M.STONE, shadow = false)
                box(px - 4.5f, ph * 0.85f, pz - 2f, px + 4.5f, ph, pz + 2f, M.SNOW, shadow = false)
            }
            tufts(50, M.REED)
            return scene(Atmosphere(c(0xFF6A9ED8), c(0xFFDCE8F2), c(0xFFC4D6E6), 16f, 150f, 0.85f,
                light = c(0xFFFFFFFF), ambient = 0.6f, sun = V3(-0.5f, 1f, -0.5f)))
        }

        private fun caveShell(floor: Mat, wall: Mat, silver: Boolean = false, gems: Boolean = true) {
            ground(floor)
            box(-40f, 0f, -12f, -7f, 14f, 80f, wall)
            box(15f, 0f, -12f, 50f, 14f, 80f, wall)
            box(-40f, 0f, 20f, 50f, 14f, 80f, wall)
            box(-40f, 7f, -12f, 50f, 12f, 80f, wall)
            // nerovné stěny
            repeat(26) {
                val side = rnd.nextInt(3)
                val y = r(0f, 6f); val hh = r(1f, 3.5f)
                when (side) {
                    0 -> { val z = r(0f, 20f); box(-7f, y, z, -7f + r(0.6f, 2f), y + hh, z + r(1f, 3f), wall) }
                    1 -> { val z = r(0f, 20f); box(15f - r(0.6f, 2f), y, z, 15f, y + hh, z + r(1f, 3f), wall) }
                    else -> { val x = r(-7f, 15f); box(x, y, 20f - r(0.6f, 2f), x + r(1f, 3f), y + hh, 20f, wall) }
                }
            }
            // svítící krystalky a kořeny ve stropě
            if (gems) repeat(16) {
                val x = r(-7f, 15f); val z = r(-4f, 20f)
                val cyan = rnd.nextBoolean()
                val mat = if (silver) M.SILVER else if (cyan) M.CRYSTAL_CYAN else M.CRYSTAL_VIOLET
                val col = if (silver) c(0xFFB8C8E0) else if (cyan) c(0xFF6FE0FF) else c(0xFFB480FF)
                box(x, 6.3f, z, x + 0.4f, 7f, z + 0.4f, mat, shadow = false)
                lights.add(PointLight(V3(x + 0.2f, 6.4f, z + 0.2f), col, 3.2f, 0.7f))
            }
            // krápníky ze stropu
            repeat(18) {
                val x = r(-7f, 15f); val z = r(4f, 20f)
                if (free(x, z, 0f)) box(x, r(4.6f, 6f), z, x + 0.5f, 7f, z + 0.5f, wall, shadow = false)
            }
        }

        // ── Starý důl (stříbro) ──
        fun caveMaze(): Scene {
            caveShell(M.CAVE_GRAVEL, M.CAVE_WALL, silver = true)
            box(E.x - 1.8f, 0f, E.z - 1.2f, E.x + 1.8f, PEDESTAL, E.z + 1.8f, M.DARK_STONE)
            // koleje s pražci
            var z = -4f
            while (z < 20f) { box(9.4f, 0f, z, 11.6f, 0.08f, z + 0.35f, M.PLANK, shadow = false); z += 0.9f }
            box(9.8f, 0.08f, -4f, 9.95f, 0.2f, 20f, M.RAIL); box(11.05f, 0.08f, -4f, 11.2f, 0.2f, 20f, M.RAIL)
            // důlní výdřeva
            for (fz in listOf(9f, 16f)) {
                box(-6.4f, 0f, fz, -5.8f, 5.6f, fz + 0.6f, M.PLANK)
                box(13.8f, 0f, fz, 14.4f, 5.6f, fz + 0.6f, M.PLANK)
                box(-6.6f, 5.6f, fz - 0.1f, 14.6f, 6.2f, fz + 0.7f, M.PLANK)
                box(-5.5f, 3.2f, fz - 0.25f, -5.1f, 3.7f, fz + 0.1f, M.LAMP, shadow = false)
                lights.add(PointLight(V3(-5f, 3.3f, fz - 0.6f), c(0xFFFFB060), 7f, 0.9f))
                box(13.1f, 3.2f, fz - 0.25f, 13.5f, 3.7f, fz + 0.1f, M.LAMP, shadow = false)
                lights.add(PointLight(V3(13f, 3.3f, fz - 0.6f), c(0xFFFFB060), 7f, 0.9f))
            }
            // stříbrné žíly ve stěnách
            repeat(9) {
                val side = rnd.nextInt(3)
                val y = r(0.5f, 4f)
                val (x, zz) = when (side) { 0 -> -7f to r(3f, 19f); 1 -> 14.8f to r(3f, 19f); else -> r(-5f, 13f) to 19.8f }
                box(x - 0.25f, y, zz - 0.25f, x + 0.25f, y + 0.4f, zz + 0.25f, M.SILVER, shadow = false)
                lights.add(PointLight(V3(x, y + 0.2f, zz), c(0xFFB8C8E0), 1.8f, 0.35f))
            }
            // vozík
            box(10f, 0.2f, 12f, 11.8f, 1.2f, 13.6f, M.RAIL)
            box(10.1f, 1.1f, 12.1f, 11.7f, 1.35f, 13.5f, M.SILVER)
            lights.add(PointLight(V3(E.x, 3f, E.z - 1f), c(0xFFFFD0A0), 9f, 0.55f))
            lights.add(PointLight(V3(P.x + 1f, 2.5f, P.z + 1f), c(0xFFFFD0A0), 6f, 0.4f))
            repeat(60) {
                val x = r(-6f, 14f); val zz = r(-2f, 19f)
                if (free(x, zz, -0.5f)) box(x, 0f, zz, x + r(0.2f, 0.5f), r(0.1f, 0.3f), zz + r(0.2f, 0.4f), M.DARK_STONE, shadow = false)
            }
            return scene(Atmosphere(c(0xFF000000), c(0xFF0A080C), c(0xFF0A080C), 12f, 34f, 0.95f,
                light = c(0xFFB4AEC8), ambient = 0.75f, sun = V3(-0.3f, 1f, -0.3f), lights = lights, clouds = false))
        }

        // ── Mechová jeskyně (zlato, krystaly) ──
        fun caveOpen(): Scene {
            caveShell(M.MOSS, M.CAVE_WALL)
            // tmavé kamenné plochy v mechu
            repeat(12) { val x = r(-7f, 15f); val z = r(-2f, 19f); box(x, 0f, z, x + r(0.6f, 1.4f), 0.04f, z + r(0.6f, 1.2f), M.STONE, shadow = false) }
            box(E.x - 1.8f, 0f, E.z - 1.2f, E.x + 1.8f, PEDESTAL, E.z + 1.8f, M.STONE)
            box(E.x - 1.6f, PEDESTAL, E.z - 1f, E.x + 1.6f, PEDESTAL + 0.05f, E.z + 1.6f, M.MOSS)
            // podzemní jezírko vlevo
            box(-7f, -0.3f, 6f, -2f, 0.02f, 14f, M.CAVE_WATER, shadow = false)
            // krystaly
            for ((kx, kz, mat) in listOf(Triple(-5.5f, 3f, M.CRYSTAL_CYAN), Triple(-6f, 16f, M.CRYSTAL_VIOLET), Triple(12.5f, 5f, M.CRYSTAL_VIOLET),
                    Triple(13f, 15f, M.CRYSTAL_CYAN), Triple(3f, 18.5f, M.CRYSTAL_CYAN), Triple(8.5f, 18f, M.CRYSTAL_VIOLET), Triple(-1f, 12f, M.CRYSTAL_CYAN))) {
                if (!free(kx, kz, 0f)) continue
                box(kx - 0.3f, 0f, kz - 0.3f, kx + 0.3f, r(1.2f, 2f), kz + 0.3f, mat, shadow = false)
                box(kx + 0.3f, 0f, kz - 0.2f, kx + 0.7f, r(0.6f, 1.1f), kz + 0.2f, mat, shadow = false)
                box(kx - 0.7f, 0f, kz, kx - 0.35f, r(0.5f, 0.9f), kz + 0.35f, mat, shadow = false)
                lights.add(PointLight(V3(kx, 1f, kz), if (mat === M.CRYSTAL_CYAN) c(0xFF6FE0FF) else c(0xFFB480FF), 5.5f, 0.85f))
            }
            // zlatý balvan vzadu
            box(10f, 0f, 16.5f, 12.5f, 1.8f, 19f, M.BOULDER)
            box(10.6f, 1.2f, 16.4f, 11.2f, 1.6f, 16.6f, M.GOLD, shadow = false)
            box(11.5f, 0.5f, 16.4f, 12f, 0.9f, 16.6f, M.GOLD, shadow = false)
            lights.add(PointLight(V3(11f, 1f, 16f), c(0xFFFFD060), 3f, 0.6f))
            // světlo ze stropní pukliny nad arénou
            lights.add(PointLight(V3(E.x - 1f, 5.5f, E.z - 1f), c(0xFFCFF4E0), 10f, 0.75f))
            lights.add(PointLight(V3(P.x, 3f, P.z + 1f), c(0xFFA8E8D0), 6f, 0.45f))
            tufts(120, M.LEAF_LIGHT)
            return scene(Atmosphere(c(0xFF000000), c(0xFF06100E), c(0xFF06100E), 12f, 34f, 0.95f,
                light = c(0xFFA8C8B4), ambient = 0.75f, sun = V3(-0.3f, 1f, -0.3f), lights = lights, clouds = false))
        }

        // ── Voda ──
        fun water(): Scene {
            // písečný břeh vpředu, dál voda
            box(-40f, -3f, -12f, 50f, 0f, 0.8f, M.SAND)
            repeat(12) { val x = -12f + it * 2.4f; box(x, -3f, 0.8f, x + 2.4f, 0f, 0.8f + r(0f, 1.6f), M.SAND) }
            box(-40f, -3f, 0.8f, 50f, -0.35f, 80f, M.WATER, shadow = false)
            // kamenný ostrůvek soupeře
            box(E.x - 1.7f, -0.6f, E.z - 1.2f, E.x + 1.7f, PEDESTAL, E.z + 1.8f, M.BOULDER)
            box(E.x - 1.4f, PEDESTAL, E.z - 0.9f, E.x + 1.4f, PEDESTAL + 0.05f, E.z + 1.5f, M.MOSS)
            box(E.x + 1.4f, -0.6f, E.z + 0.6f, E.x + 2.5f, 0.1f, E.z + 1.6f, M.BOULDER)
            // lekníny
            repeat(22) {
                val x = r(-8f, 16f); val z = r(3f, 18f)
                if (abs(x - E.x) < 2.3f && abs(z - E.z) < 2.3f) return@repeat
                val s = r(0.35f, 0.7f)
                box(x - s, -0.35f, z - s * 0.8f, x + s, -0.3f, z + s * 0.8f, M.LILY, shadow = false)
                if (rnd.nextFloat() > 0.7f) box(x - 0.12f, -0.3f, z - 0.12f, x + 0.12f, -0.15f, z + 0.12f, M.MUSHROOM, shadow = false)
            }
            // rákosí na březích
            fun reeds(x0: Float, z0: Float, n: Int) = repeat(n) {
                val x = x0 + r(-1.2f, 1.2f); val z = z0 + r(-0.8f, 0.8f)
                box(x - 0.06f, -0.4f, z - 0.06f, x + 0.06f, r(0.7f, 1.6f), z + 0.06f, M.REED)
                if (rnd.nextFloat() > 0.6f) box(x - 0.09f, 0.9f, z - 0.09f, x + 0.09f, 1.25f, z + 0.09f, M.BARK)
            }
            reeds(-6f, 1.2f, 14); reeds(10f, 1.4f, 12); reeds(-9f, 8f, 10); reeds(15.5f, 9f, 10)
            // protější břeh se stromy
            box(-40f, -3f, 21f, 50f, 0.3f, 60f, M.GRASS)
            box(-40f, -3f, 20f, 50f, 0.05f, 21f, M.SAND)
            for (tx in listOf(-12f, -6.5f, -1f, 5f, 10.5f, 16f, 21f)) tree(tx + r(-1f, 1f), r(23f, 26f), r(3f, 4.5f), if (rnd.nextFloat() > 0.7f) M.LEAF_LIGHT else M.LEAF)
            // levý břeh
            box(-40f, -3f, 0f, -9f, 0.1f, 21f, M.GRASS)
            tree(-11f, 6f, 3.5f, M.LEAF); tree(-12f, 13f, 4f, M.LEAF_LIGHT)
            range(70f, 12f, 26f, Mat(Pattern.STONE, c(0xFF6F8AA0), c(0xFF7C98AE), c(0xFF86A2B8), c(0xFF92ACC0)), M.SNOW)
            return scene(Atmosphere(c(0xFF5AA6E6), c(0xFFD2ECF8), c(0xFFD2ECF8), 16f, 160f, 0.8f,
                light = c(0xFFFFF8E8), ambient = 0.66f, sun = V3(-0.5f, 1f, -0.45f)))
        }

        // ═══════════════ Region 2 a Hlubina (docs/adr/0131) ═══════════════

        /** Mrtvý strom: kmen s několika holými větvemi do stran a nahoru. */
        fun deadTree(x: Float, z: Float, h: Float, m: Mat) {
            box(x - 0.35f, 0f, z - 0.35f, x + 0.35f, h, z + 0.35f, m)
            repeat(4) {
                val y = r(h * 0.45f, h * 0.95f); val dir = if (it % 2 == 0) 1f else -1f; val len = r(0.8f, 1.8f)
                box(if (dir > 0) x + 0.3f else x - 0.3f - len, y, z - 0.12f, if (dir > 0) x + 0.3f + len else x - 0.3f, y + 0.22f, z + 0.12f, m)
                box(if (dir > 0) x + 0.2f + len else x - 0.4f - len, y, z - 0.1f, if (dir > 0) x + 0.42f + len else x - 0.18f - len, y + r(0.5f, 1.1f), z + 0.1f, m)
            }
        }

        // ── Popelavá pláň: popel, ohořelé pahýly, žhnoucí uhlíky, sutiny a ohniště pod zakouřenou oblohou ──
        fun ashPlain(): Scene {
            ground(MX.ASH)
            repeat(50) { val x = r(-14f, 22f); val z = r(-3f, 20f); box(x, 0f, z, x + r(0.6f, 2.2f), 0.04f, z + r(0.5f, 1.4f), if (rnd.nextFloat() > 0.3f) MX.ASH_LIGHT else M.GRAVEL, shadow = false) }
            box(E.x - 1.8f, 0f, E.z - 1.2f, E.x + 1.8f, PEDESTAL, E.z + 1.8f, MX.CHAR_STONE)
            // žhnoucí praskliny v popelu
            repeat(16) {
                val x = r(-8f, 16f); val z = r(1f, 19f)
                if (free(x, z, 0f)) {
                    box(x, 0f, z, x + r(0.6f, 1.6f), 0.05f, z + 0.12f, MX.EMBER, shadow = false)
                    if (it % 3 == 0) lights.add(PointLight(V3(x + 0.5f, 0.2f, z), c(0xFFFF7A2A), 1.6f, 0.45f))
                }
            }
            // ohořelé pahýly a padlé kmeny
            for ((tx, tz) in listOf(-6f to 6f, -9f to 13f, 13f to 8f, 17f to 15f, -3f to 18f, 8f to 21f, -13f to 19f, 20f to 6f)) if (free(tx, tz, 1f)) deadTree(tx, tz, r(2f, 4.5f), MX.CHAR_WOOD)
            box(10f, 0f, 12f, 14f, 0.6f, 12.7f, MX.CHAR_WOOD)
            // sutiny: zbytky zdí
            box(-10f, 0f, 16f, -5f, 1.4f, 16.8f, MX.RUIN); box(-10f, 1.4f, 16f, -7.5f, 2.6f, 16.8f, MX.RUIN); box(-5.6f, 0f, 16f, -5f, 2.1f, 16.8f, MX.RUIN)
            box(14f, 0f, 18f, 20f, 1.8f, 18.8f, MX.RUIN); box(17f, 1.8f, 18f, 20f, 3f, 18.8f, MX.RUIN)
            // ohniště
            val fx = -4.5f; val fz = 4f
            for (k in 0 until 6) { val a = k * 1.047f; box(fx + cos(a) * 0.9f - 0.25f, 0f, fz + sin(a) * 0.9f - 0.25f, fx + cos(a) * 0.9f + 0.25f, 0.35f, fz + sin(a) * 0.9f + 0.25f, M.BOULDER) }
            box(fx - 0.4f, 0f, fz - 0.4f, fx + 0.4f, 0.3f, fz + 0.4f, MX.EMBER, shadow = false)
            box(fx - 0.15f, 0.3f, fz - 0.15f, fx + 0.15f, 0.8f, fz + 0.15f, M.LAMP, shadow = false)
            lights.add(PointLight(V3(fx, 0.8f, fz), c(0xFFFF9A3A), 5f, 0.9f))
            range(60f, 10f, 22f, MX.ASH_HILL, null)
            return scene(Atmosphere(c(0xFF4A2A2A), c(0xFFC07A4A), c(0xFF8A6050), 12f, 90f, 0.85f,
                light = c(0xFFFFC8A0), ambient = 0.55f, sun = V3(-0.8f, 0.6f, 0.2f), lights = lights, clouds = true))
        }

        // ── Ztichlý sad: řady starých jabloní s jablky, úly, kamenná zídka, popadané ovoce, zlaté odpoledne ──
        fun orchard(): Scene {
            ground(M.GRASS)
            pedestal(M.GRASS)
            for (row in 0 until 4) for (k in 0 until 7) {
                val tx = -12f + k * 5f + (if (row % 2 == 0) 0f else 2.5f); val tz = 5f + row * 5.5f
                if (!free(tx, tz, 1.6f)) continue
                val h = r(2.2f, 3f)
                tree(tx, tz, h, if (rnd.nextFloat() > 0.3f) MX.APPLE_LEAF else MX.BLOSSOM, M.BARK, r(1.4f, 1.8f))
                repeat(5) {                                                        // jablka v koruně
                    val ax = tx + r(-1.5f, 1.5f); val az = tz - r(1.2f, 1.7f); val ay = h + r(-0.4f, 1.2f)
                    box(ax - 0.14f, ay, az - 0.14f, ax + 0.14f, ay + 0.28f, az + 0.14f, MX.APPLE, shadow = false)
                }
            }
            repeat(26) {                                                           // popadaná jablka
                val x = r(-10f, 18f); val z = r(1f, 20f)
                if (free(x, z, 0f)) box(x - 0.13f, 0f, z - 0.13f, x + 0.13f, 0.24f, z + 0.13f, MX.APPLE, shadow = false)
            }
            for ((hx, hz) in listOf(-5.5f to 3.5f, -7f to 4.8f, 12f to 4f)) if (free(hx, hz, 0.5f)) {    // úly
                box(hx - 0.45f, 0f, hz - 0.4f, hx + 0.45f, 0.9f, hz + 0.4f, MX.HIVE)
                box(hx - 0.55f, 0.9f, hz - 0.5f, hx + 0.55f, 1.05f, hz + 0.5f, M.PLANK)
            }
            var x = -40f
            while (x < 50f) { box(x, 0f, 26f, x + r(1f, 1.8f), r(0.8f, 1.2f), 27f, M.COBBLE); x += 1.5f }
            var bx = -30f
            while (bx < 45f) { tree(bx + r(-1f, 1f), r(31f, 36f), r(3f, 4.5f), MX.APPLE_LEAF); bx += r(4f, 6f) }
            tufts(120, M.LEAF_LIGHT)
            return scene(Atmosphere(c(0xFF7AA6D6), c(0xFFF2DCA8), c(0xFFE8D4A4), 14f, 110f, 0.8f,
                light = c(0xFFFFE6B0), ambient = 0.6f, sun = V3(-1f, 0.7f, 0.3f)))
        }

        // ── Ozvěnový kaňon: vrstvené rudé stěny vlevo i vpravo, suché koryto s oblázky, hnízdo na římse ──
        fun canyon(): Scene {
            ground(MX.CANYON_SAND)
            var z = -4f
            while (z < 40f) {                                                       // suché koryto
                val x = 3f + sin(z * 0.15f) * 3f
                box(x - 1.4f, -0.05f, z, x + 1.4f, 0.02f, z + 0.6f, M.GRAVEL, shadow = false)
                z += 0.6f
            }
            box(E.x - 1.8f, 0f, E.z - 1.2f, E.x + 1.8f, PEDESTAL, E.z + 1.8f, MX.RED_ROCK)
            fun wall(x0: Float, x1: Float, z0: Float, z1: Float) {
                var y = 0f; var k = 0
                while (y < 16f) {
                    val hgt = r(0.8f, 2.2f); val inset = k * r(0.1f, 0.5f) * (if (x0 < 0) 1f else -1f)
                    val m = when (k % 3) { 0 -> MX.RED_ROCK; 1 -> MX.RED_ROCK_LIGHT; else -> MX.RED_ROCK_DARK }
                    box(x0 + (if (x0 < 0) 0f else inset), y, z0, x1 + (if (x0 < 0) inset else 0f), y + hgt, z1, m)
                    y += hgt; k++
                }
            }
            for (zz in listOf(-4f, 4f, 12f, 20f, 28f)) { wall(-40f, -8.5f + r(-1.5f, 1.5f), zz, zz + 8f); wall(15.5f + r(-1.5f, 1.5f), 50f, zz, zz + 8f) }
            box(-40f, 0f, 34f, 50f, 20f, 60f, MX.RED_ROCK_DARK)
            // hnízdo na římse vlevo
            box(-9.2f, 5f, 12f, -7f, 5.5f, 14f, M.PLANK); box(-8.8f, 5.5f, 12.4f, -7.4f, 5.8f, 13.6f, M.BARK)
            for ((bx, bz) in listOf(-5f to 4f, 11f to 5f, -6f to 14f, 12f to 17f, 0f to 22f)) if (free(bx, bz, 0.6f)) {
                val s = r(0.5f, 1.2f); box(bx - s, 0f, bz - s, bx + s, s * 1.1f, bz + s, MX.RED_ROCK_LIGHT)
            }
            tufts(40, M.REED)
            return scene(Atmosphere(c(0xFF5A8ED0), c(0xFFF0C890), c(0xFFD8A070), 18f, 120f, 0.8f,
                light = c(0xFFFFE0B8), ambient = 0.55f, sun = V3(-0.3f, 1f, 0.2f)))
        }

        // ── Mlžné jezero: šedavá voda v husté mlze, lekníny s růžovými květy, dřevěné molo a Merrinova loďka ──
        fun mistyLake(): Scene {
            box(-40f, -3f, -12f, 50f, 0f, 0.8f, MX.WET_SAND)
            box(-40f, -3f, 0.8f, 50f, -0.35f, 80f, MX.MIST_WATER, shadow = false)
            box(E.x - 1.7f, -0.6f, E.z - 1.2f, E.x + 1.7f, PEDESTAL, E.z + 1.8f, M.BOULDER)
            box(E.x - 1.4f, PEDESTAL, E.z - 0.9f, E.x + 1.4f, PEDESTAL + 0.05f, E.z + 1.5f, M.MOSS)
            repeat(26) {
                val x = r(-9f, 17f); val z = r(3f, 22f)
                if (abs(x - E.x) < 2.3f && abs(z - E.z) < 2.3f) return@repeat
                val s = r(0.35f, 0.7f)
                box(x - s, -0.35f, z - s * 0.8f, x + s, -0.3f, z + s * 0.8f, M.LILY, shadow = false)
                if (rnd.nextFloat() > 0.5f) box(x - 0.12f, -0.3f, z - 0.12f, x + 0.12f, -0.12f, z + 0.12f, MX.PINK_FLOWER, shadow = false)
            }
            // molo vlevo s loďkou
            var mz = 0.5f
            while (mz < 9f) { box(-9f, 0.05f, mz, -6.8f, 0.2f, mz + 0.45f, M.PLANK); mz += 0.55f }
            for (pz in listOf(1f, 4.5f, 8f)) { box(-9f, -1f, pz, -8.7f, 0.6f, pz + 0.3f, M.BARK); box(-7.1f, -1f, pz, -6.8f, 0.6f, pz + 0.3f, M.BARK) }
            box(-6.3f, -0.4f, 5f, -5f, 0.15f, 8.5f, M.PLANK); box(-6.2f, -0.2f, 5.2f, -5.1f, 0.05f, 8.3f, M.BARK)
            box(-6.3f, 0.6f, 6.6f, -6.2f, 0.62f, 6.7f, M.LAMP, shadow = false)
            lights.add(PointLight(V3(-6f, 0.8f, 6.6f), c(0xFFFFD68A), 3f, 0.6f))
            fun reeds(x0: Float, z0: Float, n: Int) = repeat(n) {
                val x = x0 + r(-1.2f, 1.2f); val z = z0 + r(-0.8f, 0.8f)
                box(x - 0.06f, -0.4f, z - 0.06f, x + 0.06f, r(0.8f, 1.8f), z + 0.06f, M.REED)
            }
            reeds(10f, 1.4f, 14); reeds(15.5f, 9f, 12); reeds(-3f, 1.2f, 6)
            // protější břeh: vrby v mlze
            box(-40f, -3f, 24f, 50f, 0.3f, 60f, M.MOSS)
            for (tx in listOf(-14f, -8f, -2f, 4f, 10f, 16f, 22f)) tree(tx + r(-1f, 1f), r(25f, 28f), r(3.5f, 5f), MX.WILLOW, M.BARK, r(1.8f, 2.4f))
            return scene(Atmosphere(c(0xFF7A8C9C), c(0xFFC8D2D8), c(0xFFC8D2D8), 5f, 38f, 0.95f,
                light = c(0xFFE8EEF4), ambient = 0.7f, sun = V3(-0.4f, 1f, -0.2f), lights = lights, clouds = false))
        }

        // ── Bludná bažina: kalná zelená voda, bahnité ostrůvky, mrtvé stromy, orobinec, bludičky a nakloněná věž ──
        fun swamp(): Scene {
            box(-40f, -3f, -12f, 50f, -0.3f, 80f, MX.BOG_WATER, shadow = false)
            box(-40f, -3f, -12f, 50f, 0f, 1.5f, MX.MUD)
            repeat(7) {                                                           // bahnité ostrůvky
                val x = r(-10f, 16f); val z = r(4f, 20f)
                if (free(x, z, 1f)) { val s = r(1f, 2.4f); box(x - s, -1f, z - s * 0.7f, x + s, 0.05f, z + s * 0.7f, MX.MUD); box(x - s + 0.4f, 0.05f, z - s * 0.5f, x + s - 0.4f, 0.1f, z + s * 0.5f, M.MOSS) }
            }
            box(E.x - 1.8f, -0.6f, E.z - 1.2f, E.x + 1.8f, PEDESTAL, E.z + 1.8f, MX.MUD)
            box(E.x - 1.5f, PEDESTAL, E.z - 0.9f, E.x + 1.5f, PEDESTAL + 0.05f, E.z + 1.5f, M.MOSS)
            repeat(40) {                                                           // okřehek
                val x = r(-10f, 18f); val z = r(1f, 22f)
                box(x, -0.3f, z, x + r(0.3f, 0.9f), -0.27f, z + r(0.3f, 0.7f), M.LILY, shadow = false)
            }
            for ((tx, tz) in listOf(-7f to 7f, -10f to 15f, 12f to 6f, 16f to 14f, -2f to 20f, 8f to 22f, 20f to 20f, -14f to 22f)) if (free(tx, tz, 1f)) deadTree(tx, tz, r(3f, 5.5f), MX.DEAD_WOOD)
            fun cattails(x0: Float, z0: Float, n: Int) = repeat(n) {
                val x = x0 + r(-1.2f, 1.2f); val z = z0 + r(-0.8f, 0.8f); val hh = r(0.9f, 1.8f)
                box(x - 0.05f, -0.4f, z - 0.05f, x + 0.05f, hh, z + 0.05f, M.REED)
                if (rnd.nextFloat() > 0.4f) box(x - 0.09f, hh - 0.4f, z - 0.09f, x + 0.09f, hh - 0.05f, z + 0.09f, M.BARK)
            }
            cattails(-5f, 2f, 14); cattails(11f, 2.4f, 12); cattails(-9f, 10f, 10); cattails(15f, 10f, 10)
            // bludičky
            repeat(8) {
                val x = r(-8f, 16f); val z = r(3f, 20f); val y = r(0.8f, 2.4f)
                if (!free(x, z, 0f)) return@repeat
                val pink = it % 3 == 0
                box(x - 0.08f, y, z - 0.08f, x + 0.08f, y + 0.16f, z + 0.08f, if (pink) MX.WISP_PINK else MX.WISP_TEAL, shadow = false)
                lights.add(PointLight(V3(x, y, z), if (pink) c(0xFFF2A8DC) else c(0xFF8EF0DC), 2.6f, 0.7f))
            }
            // nakloněná věž Charmirry v dálce
            for (k in 0 until 9) { val off = k * 0.25f; box(20f + off, k * 1.2f, 32f, 23f + off, (k + 1) * 1.2f, 35f, MX.TOWER_STONE) }
            box(22.2f, 7.2f, 31.9f, 22.8f, 8f, 32f, M.WINDOW_LIT, shadow = false)
            lights.add(PointLight(V3(22.5f, 7.6f, 31.5f), c(0xFFFFC8F0), 4f, 0.6f))
            for (k in 0 until 4) { val s = 2f - k * 0.5f; box(21.5f + 2.25f - s, 10.8f + k * 0.7f, 33.5f - s, 21.5f + 2.25f + s, 11.5f + k * 0.7f, 33.5f + s, M.ROOF_BLUE) }
            return scene(Atmosphere(c(0xFF1E2A2E), c(0xFF5A7466), c(0xFF4A5E52), 6f, 42f, 0.95f,
                light = c(0xFFC8D8C0), ambient = 0.6f, sun = V3(-0.4f, 1f, -0.3f), lights = lights, clouds = false))
        }

        // ── Doly: tmavá šachta s výdřevou, rudné žíly a žhnoucí láva v puklinách, popel ──
        fun mines(): Scene {
            caveShell(MX.ASH, M.CAVE_WALL, gems = false)
            box(E.x - 1.8f, 0f, E.z - 1.2f, E.x + 1.8f, PEDESTAL, E.z + 1.8f, M.DARK_STONE)
            for (fz in listOf(8f, 15f)) {
                box(-6.4f, 0f, fz, -5.8f, 5.6f, fz + 0.6f, MX.CHAR_WOOD); box(13.8f, 0f, fz, 14.4f, 5.6f, fz + 0.6f, MX.CHAR_WOOD)
                box(-6.6f, 5.6f, fz - 0.1f, 14.6f, 6.2f, fz + 0.7f, MX.CHAR_WOOD)
            }
            repeat(8) {                                                            // láva v puklinách
                val x = r(-6f, 14f); val z = r(2f, 19f)
                if (free(x, z, 0f)) { box(x, -0.1f, z, x + r(1f, 2.5f), 0.03f, z + r(0.2f, 0.4f), MX.LAVA, shadow = false); lights.add(PointLight(V3(x + 0.8f, 0.3f, z), c(0xFFFF6A20), 3.5f, 0.8f)) }
            }
            box(-7f, 0f, 17f, -3f, 0.04f, 20f, MX.LAVA, shadow = false); lights.add(PointLight(V3(-5f, 0.5f, 18f), c(0xFFFF6A20), 6f, 0.9f))
            repeat(10) {                                                           // rudné žíly
                val y = r(0.5f, 4f); val zz = r(3f, 19f); val left = it % 2 == 0
                val x = if (left) -7f else 14.8f
                box(x - 0.25f, y, zz - 0.3f, x + 0.25f, y + 0.4f, zz + 0.3f, MX.ORE, shadow = false)
            }
            lights.add(PointLight(V3(E.x, 3f, E.z - 1f), c(0xFFFFB080), 8f, 0.5f))
            return scene(Atmosphere(c(0xFF000000), c(0xFF140806), c(0xFF140806), 10f, 32f, 0.95f,
                light = c(0xFFC8A890), ambient = 0.7f, sun = V3(-0.3f, 1f, -0.3f), lights = lights, clouds = false))
        }

        // ── Hlubina: společný základ – tmavá hlína, nad hlavou oblouky obřích kořenů, svítící houby a popílek ──
        private fun deep(ground: Mat? = MX.DEEP_SOIL, roots: Boolean = true) {
            if (ground != null) ground(ground)
            if (roots) {
                for ((x0, z0, span) in listOf(Triple(-16f, 17f, 15f), Triple(3f, 25f, 17f), Triple(17f, 14f, 14f), Triple(-8f, 33f, 20f))) {      // oblouky kořenů
                    val th = r(1.1f, 1.6f)
                    for (k in 0..48) {
                        val t = k / 48f
                        val x = x0 + t * span; val y = sin(t * 3.14f) * span * 0.6f
                        val zz = z0 + sin(t * 6f) * 0.8f
                        box(x - th, y, zz - th, x + th, y + th * 1.4f, zz + th, MX.ROOT_BARK)
                        if (k % 12 == 6) box(x - 0.2f, y - r(1f, 2.5f), zz - 0.2f, x + 0.2f, y, zz + 0.2f, MX.ROOT_BARK)      // visící kořínek
                    }
                }
                for ((px, pz) in listOf(-11f to 9f, 19f to 7f, -13f to 22f, 22f to 19f)) {           // kroucené kořenové sloupy
                    for (k in 0 until 14) {
                        val ox = sin(k * 0.5f) * 0.6f
                        box(px + ox - 0.9f, k * 1f, pz - 0.9f, px + ox + 0.9f, k * 1f + 1.05f, pz + 0.9f, MX.ROOT_BARK)
                    }
                }
                box(-40f, 12f, -12f, 50f, 16f, 80f, MX.ROOT_BARK, shadow = false)          // kořenový strop
            }
            repeat(16) {                                                           // trsy svítících hub
                val cx = r(-10f, 18f); val cz = r(2f, 22f)
                if (!free(cx, cz, 0.6f)) return@repeat
                repeat(3) {
                    val x = cx + r(-0.6f, 0.6f); val z = cz + r(-0.5f, 0.5f); val s = r(0.22f, 0.5f)
                    box(x - 0.07f, 0f, z - 0.07f, x + 0.07f, s * 1.6f, z + 0.07f, M.SNOW, shadow = false)
                    box(x - s, s * 1.6f, z - s, x + s, s * 1.6f + 0.18f, z + s, MX.GLOW_CAP, shadow = false)
                }
                lights.add(PointLight(V3(cx, 0.8f, cz), c(0xFF6AF0D0), 3.6f, 0.75f))
            }
        }
        private fun deepAtm(fog: Int = c(0xFF16223A), ambient: Float = 0.86f, light: Int = c(0xFFB0BCD8)) =
            Atmosphere(c(0xFF04060E), c(0xFF1A2640), fog, 14f, 64f, 0.92f, light = light, ambient = ambient,
                sun = V3(-0.3f, 1f, -0.4f), lights = lights, clouds = false)

        // Pozorovatelna B: kovová plošina se zábradlím a velký reflektor
        fun rootWatch(): Scene {
            deep()
            box(-40f, -0.3f, -12f, 50f, 0.02f, 7f, M.METAL)
            var x = -10f
            while (x < 18f) { box(x, 0f, 6.8f, x + 0.15f, 1.1f, 7f, M.RAIL); x += 1.6f }
            box(-10f, 1f, 6.8f, 18f, 1.12f, 7f, M.RAIL)
            box(E.x - 1.8f, 0f, E.z - 1.2f, E.x + 1.8f, PEDESTAL, E.z + 1.8f, M.METAL)
            box(-6.5f, 0f, 9f, -5.7f, 3.2f, 9.8f, M.METAL); box(-7.4f, 3.2f, 8.4f, -4.8f, 4.8f, 10.4f, M.METAL)
            box(-7.1f, 3.5f, 8.3f, -5.1f, 4.5f, 8.4f, M.LAMP, shadow = false)
            lights.add(PointLight(V3(-6f, 4f, 7f), c(0xFFF0F4FF), 16f, 1f))
            for (lx in listOf(-2f, 6f, 12f)) { box(lx - 0.15f, 0f, 6.7f, lx + 0.15f, 1.8f, 6.9f, M.METAL); box(lx - 0.25f, 1.8f, 6.6f, lx + 0.25f, 2.2f, 7f, M.LAMP, shadow = false); lights.add(PointLight(V3(lx, 2f, 6.4f), c(0xFFFFE0A0), 4f, 0.7f)) }
            box(14f, 0f, 3f, 16f, 1.2f, 4.5f, M.PLANK); box(14.3f, 1.2f, 3.2f, 15.7f, 2f, 4.3f, M.PLANK)
            return scene(deepAtm())
        }

        // Signální útes: skalní hrana, za ní propast, anténní stožár s rudým světlem
        fun rootSignal(): Scene {
            deep(roots = false)
            box(-40f, -40f, 21f, 50f, -0.01f, 80f, MX.ABYSS, shadow = false)
            box(E.x - 1.8f, 0f, E.z - 1.2f, E.x + 1.8f, PEDESTAL, E.z + 1.8f, M.DARK_STONE)
            for (k in 0 until 14) { val y = k * 1.1f; val s = 0.6f - k * 0.03f; box(13f - s, y, 16f - s, 13f + s, y + 1f, 16f + s, M.RAIL, shadow = false); box(13f - s - 0.4f, y + 0.9f, 16f - 0.05f, 13f + s + 0.4f, y + 1f, 16f + 0.05f, M.RAIL, shadow = false) }
            box(12.8f, 15.4f, 15.8f, 13.2f, 15.8f, 16.2f, MX.RED_LAMP, shadow = false)
            lights.add(PointLight(V3(13f, 15.6f, 15.6f), c(0xFFFF3A2A), 6f, 1f))
            box(10f, 0f, 13f, 11.5f, 1.2f, 14.2f, M.METAL); box(10.2f, 1.2f, 13.2f, 11.3f, 1.3f, 14f, M.LAMP, shadow = false)
            for ((bx, bz) in listOf(-6f to 6f, -8f to 16f, 15f to 8f)) if (free(bx, bz, 0.6f)) { val s = r(0.7f, 1.3f); box(bx - s, 0f, bz - s, bx + s, s * 1.2f, bz + s, M.DARK_STONE) }
            return scene(Atmosphere(c(0xFF02040A), c(0xFF141C30), c(0xFF0C1222), 14f, 70f, 0.9f, light = c(0xFF9AA8C8), ambient = 0.6f,
                sun = V3(-0.3f, 1f, -0.4f), lights = lights, clouds = false, stars = true))
        }

        // Kořenový most: stojíš na obřím kořeni nad propastí
        fun rootBridge(): Scene {
            box(-40f, -40f, -12f, 50f, -6f, 80f, MX.ABYSS, shadow = false)
            box(-4f, -3f, -12f, 14f, 0f, 40f, MX.ROOT_BARK)
            box(-4.6f, -2f, -12f, -4f, 0.4f, 40f, MX.ROOT_BARK); box(14f, -2f, -12f, 14.6f, 0.5f, 40f, MX.ROOT_BARK)
            box(E.x - 1.8f, 0f, E.z - 1.2f, E.x + 1.8f, PEDESTAL, E.z + 1.8f, MX.ROOT_BARK)
            for ((x0, y0) in listOf(-18f to -2f, 22f to 1f, -26f to 4f)) for (k in 0..10) box(x0 + k * 0.5f, y0 + sin(k * 0.3f) * 2f, 2f + k * 3f, x0 + k * 0.5f + 1.8f, y0 + sin(k * 0.3f) * 2f + 1.6f, 5f + k * 3f, MX.ROOT_BARK)
            var z = 0f
            while (z < 30f) { box(-4.4f, 0.4f, z, -4.2f, 1.3f, z + 0.2f, M.PLANK); box(14.2f, 0.5f, z, 14.4f, 1.4f, z + 0.2f, M.PLANK); z += 2.5f }
            box(-4.45f, 1.2f, 0f, -4.15f, 1.3f, 30f, MX.ROPE); box(14.15f, 1.3f, 0f, 14.45f, 1.4f, 30f, MX.ROPE)
            for (lz in listOf(2.5f, 10f, 17.5f, 25f)) for (lx in listOf(-4.4f, 14.2f)) { box(lx, 1.4f, lz, lx + 0.3f, 1.8f, lz + 0.3f, M.LAMP, shadow = false); lights.add(PointLight(V3(lx + (if (lx < 0) 0.6f else -0.4f), 1.6f, lz), c(0xFFFFC870), 5f, 0.85f)) }
            deep(ground = null, roots = false)                                     // bez plné země – most visí nad propastí
            return scene(deepAtm(fog = c(0xFF060A16)))
        }

        // Tábor na svahu: stany, bedny, ohniště
        fun rootSlopeCamp(): Scene {
            deep()
            box(E.x - 1.8f, 0f, E.z - 1.2f, E.x + 1.8f, PEDESTAL, E.z + 1.8f, MX.DEEP_SOIL)
            fun tent(x: Float, z: Float, w: Float) {
                for (k in 0 until 6) { val s = w - k * (w / 6f); box(x - s, k * 0.35f, z, x + s, (k + 1) * 0.35f, z + 2.4f, MX.CANVAS) }
                box(x - 0.3f, 0f, z - 0.02f, x + 0.3f, 1.1f, z, MX.TENT_DARK, shadow = false)
            }
            tent(-7.5f, 7f, 2.4f); tent(14f, 9f, 2.6f); tent(-1f, 17f, 2.2f); tent(9f, 20f, 2f)
            for ((lx, lz) in listOf(-5f to 5f, 11.5f to 7f)) { box(lx - 0.08f, 0f, lz - 0.08f, lx + 0.08f, 1.6f, lz + 0.08f, M.PLANK); box(lx - 0.2f, 1.6f, lz - 0.2f, lx + 0.2f, 2f, lz + 0.2f, MX.LANTERN, shadow = false); lights.add(PointLight(V3(lx, 1.8f, lz), c(0xFFFFB050), 4.5f, 0.8f)) }
            for ((bx, bz) in listOf(-4.5f to 4f, -4f to 5.1f, 10f to 4.5f, 11.2f to 5.2f)) if (free(bx, bz, 0f)) box(bx - 0.4f, 0f, bz - 0.4f, bx + 0.4f, 0.8f, bz + 0.4f, M.PLANK)
            val fx = 3f; val fz = 15f
            box(fx - 0.4f, 0f, fz - 0.4f, fx + 0.4f, 0.2f, fz + 0.4f, MX.EMBER, shadow = false)
            box(fx - 0.15f, 0.2f, fz - 0.15f, fx + 0.15f, 0.7f, fz + 0.15f, M.LAMP, shadow = false)
            lights.add(PointLight(V3(fx, 0.8f, fz), c(0xFFFF9A3A), 7f, 0.95f))
            return scene(deepAtm())
        }

        // Svah bezejmenných: kolíky s papírovými jmenovkami, kamínky
        fun rootNameless(): Scene {
            deep()
            for (k in 0 until 6) box(-40f, 0f, 12f + k * 3f, 50f, 0.5f + k * 0.55f, 80f, MX.DEEP_SOIL)      // svah stoupá dozadu
            lights.add(PointLight(V3(4f, 3f, 14f), c(0xFFB8C8F0), 14f, 0.6f))
            box(E.x - 1.8f, 0f, E.z - 1.2f, E.x + 1.8f, PEDESTAL, E.z + 1.8f, M.DARK_STONE)
            repeat(46) {
                val x = r(-12f, 20f); val z = r(2f, 24f)
                if (!free(x, z, 0.4f)) return@repeat
                val hh = r(0.9f, 1.6f); val y0 = if (z > 12f) minOf(5, ((z - 12f) / 3f).toInt() + 1) * 0.55f - 0.05f else 0f
                box(x - 0.09f, y0, z - 0.09f, x + 0.09f, y0 + hh, z + 0.09f, M.PLANK)
                box(x + 0.09f, y0 + hh - 0.45f, z - 0.02f, x + 0.55f, y0 + hh - 0.12f, z + 0.02f, MX.PAPER, shadow = false)
                if (rnd.nextFloat() > 0.6f) box(x - 0.2f, 0f, z - 0.15f, x + 0.2f, 0.15f, z + 0.15f, M.BOULDER)
            }
            return scene(deepAtm(fog = c(0xFF101420), ambient = 0.58f))
        }

        // Chrám Lumenců: kamenné sloupy, modré svítící krystaly a vitráž v dálce
        fun rootTemple(): Scene {
            deep(ground = MX.TEMPLE_STONE, roots = false)
            box(E.x - 1.8f, 0f, E.z - 1.2f, E.x + 1.8f, PEDESTAL, E.z + 1.8f, MX.TEMPLE_STONE)
            for (zz in listOf(4f, 10f, 16f)) for (xx in listOf(-7.5f, 15f)) {
                box(xx - 0.8f, 0f, zz - 0.8f, xx + 0.8f, 0.5f, zz + 0.8f, MX.TEMPLE_STONE)
                box(xx - 0.55f, 0.5f, zz - 0.55f, xx + 0.55f, 7f, zz + 0.55f, MX.TEMPLE_STONE)
                box(xx - 0.8f, 7f, zz - 0.8f, xx + 0.8f, 7.6f, zz + 0.8f, MX.TEMPLE_STONE)
                box(xx - 0.2f, 3f, zz - 0.62f, xx + 0.2f, 3.6f, zz - 0.55f, MX.LUMEN, shadow = false)
                lights.add(PointLight(V3(xx, 3.3f, zz - 1f), c(0xFF6A9AFF), 4f, 0.8f))
            }
            box(-40f, 0f, 22f, 50f, 14f, 30f, MX.TEMPLE_STONE)
            for (k in 0 until 7) for (j in 0 until 5) {                            // vitráž
                val m = if ((k + j) % 3 == 0) MX.LUMEN else if ((k + j) % 3 == 1) MX.GLASS_VIOLET else MX.GLASS_GOLD
                box(0f + k * 1.2f, 4f + j * 1.2f, 21.9f, 1.1f + k * 1.2f, 5.1f + j * 1.2f, 22f, m, shadow = false)
            }
            lights.add(PointLight(V3(4f, 7f, 20f), c(0xFF8AB0FF), 12f, 0.8f))
            return scene(deepAtm(fog = c(0xFF0A1028), light = c(0xFFA8B8E8)))
        }

        // Les pod korunou: bledé stromy a papírové lucerny v korunách
        fun rootForest(): Scene {
            deep(ground = M.MOSS, roots = true)
            pedestal(M.MOSS)
            for ((tx, tz) in listOf(-6f to 4f, -9f to 11f, -5f to 17f, 13f to 6f, 16f to 13f, 11f to 19f, 2f to 22f, -12f to 20f, 20f to 20f)) if (free(tx, tz, 1.5f)) {
                tree(tx, tz, r(4f, 6f), MX.PALE_LEAF, MX.PALE_BARK, r(1.6f, 2.2f))
            }
            repeat(14) {
                val x = r(-10f, 18f); val z = r(3f, 22f); val y = r(2.5f, 5f)
                if (!free(x, z, 0f)) return@repeat
                box(x - 0.18f, y, z - 0.18f, x + 0.18f, y + 0.45f, z + 0.18f, MX.LANTERN, shadow = false)
                lights.add(PointLight(V3(x, y + 0.2f, z), c(0xFFFFB050), 3.5f, 0.8f))
            }
            tufts(90, M.LEAF)
            return scene(deepAtm(fog = c(0xFF0E1420), ambient = 0.6f, light = c(0xFFB8C0D8)))
        }

    }
}
