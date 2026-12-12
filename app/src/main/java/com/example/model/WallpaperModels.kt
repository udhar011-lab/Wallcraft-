package com.example.model

import androidx.annotation.DrawableRes
import com.example.R

enum class WallpaperStyle(
    val displayName: String,
    val promptDirective: String,
    val accentHexLabel: String
) {
    AUTO_CINEMATIC(
        displayName = "Auto Cinematic",
        promptDirective = "Breathtaking cinematic photorealistic atmospheric style suitable for a flagship smartphone",
        accentHexLabel = "CINEMA"
    ),
    AMOLED_BLACK(
        displayName = "AMOLED Black",
        promptDirective = "AMOLED Black aesthetic with pitch-black OLED void shadows, rich high-contrast luminous highlights, and ultra-clean dark upper lockscreen space",
        accentHexLabel = "AMOLED"
    ),
    CYBERPUNK(
        displayName = "Cyberpunk",
        promptDirective = "Cyberpunk futuristic neon aesthetic with glowing electric cyan, magenta, ultraviolet, rain reflections, and high-tech atmospheric haze",
        accentHexLabel = "NEON"
    ),
    ANIME(
        displayName = "Anime",
        promptDirective = "High-budget Makoto Shinkai inspired anime film aesthetic with luminous painterly skies, dramatic lighting, crisp linework, and emotional atmosphere",
        accentHexLabel = "ANIME"
    ),
    MINIMAL(
        displayName = "Minimal",
        promptDirective = "Refined minimalist art aesthetic with clean geometric silhouettes, generous tranquil negative space, subtle gradients, and poised composition",
        accentHexLabel = "MINIMAL"
    ),
    SPIRITUAL(
        displayName = "Spiritual",
        promptDirective = "Majestic sacred spiritual epic art with divine ethereal radiance, cosmic mysticism, volumetric god-rays, and serene grandeur",
        accentHexLabel = "SACRED"
    ),
    RENDER_3D(
        displayName = "3D Render",
        promptDirective = "Hyper-detailed 3D Octane/Unreal Engine cinema render with physically based glass, metallic subsurface scattering, and studio rim lighting",
        accentHexLabel = "3D OCTANE"
    ),
    WATERCOLOR(
        displayName = "Watercolor",
        promptDirective = "Expressive fine-art watercolor and ink illustration with delicate pigment bleeds, atmospheric washes, and luminous paper highlights",
        accentHexLabel = "PAINTED"
    ),
    VINTAGE(
        displayName = "Vintage",
        promptDirective = "Nostalgic 35mm analog cinema film aesthetic with warm Kodachrome grain, soft halation glow, golden nostalgia, and timeless atmosphere",
        accentHexLabel = "35MM FILM"
    )
}

enum class CameraFraming(val displayName: String, val directive: String) {
    AUTO("Auto Framing", "choose the most dramatic mobile camera angle automatically"),
    LOW_ANGLE("Low-Angle", "low-angle hero perspective looking slightly upward"),
    EYE_LEVEL("Eye-Level", "intimate eye-level editorial mobile framing"),
    WIDE_ANGLE("Wide-Angle", "expansive wide-angle vertical smartphone lens composition")
}

enum class WallpaperApplyTarget(val label: String) {
    HOME("Home Screen"),
    LOCK("Lock Screen"),
    BOTH("Home & Lock Screens")
}

data class QuickIdeaChip(
    val label: String,
    val rawPrompt: String,
    val suggestedStyle: WallpaperStyle
)

data class ShowcasePreset(
    val id: String,
    val title: String,
    val rawInput: String,
    val style: WallpaperStyle,
    val engineeredPrompt: String,
    @DrawableRes val imageRes: Int
)

data class WebWallpaperMatch(
    val id: String,
    val imageUrl: String,
    val thumbnailUrl: String,
    val title: String,
    val creator: String,
    val source: String,
    val width: Int,
    val height: Int
)

data class WebWallpaperSearchResult(
    val searchQuery: String,
    val matches: List<WebWallpaperMatch>
)

val QUICK_IDEA_CHIPS = listOf(
    QuickIdeaChip(
        label = "Barish + Akeli Bike",
        rawPrompt = "raat me barish aur ek akeli bike",
        suggestedStyle = WallpaperStyle.AUTO_CINEMATIC
    ),
    QuickIdeaChip(
        label = "Cyberpunk Mahadev",
        rawPrompt = "mahadev cyberpunk neon look",
        suggestedStyle = WallpaperStyle.CYBERPUNK
    ),
    QuickIdeaChip(
        label = "AMOLED Chand & Pahad",
        rawPrompt = "kaale aasman me sunehra chand aur silent pahad amoled",
        suggestedStyle = WallpaperStyle.AMOLED_BLACK
    ),
    QuickIdeaChip(
        label = "Tokyo Neon Rain Anime",
        rawPrompt = "raat ki baarish me japan ki gali aur glowing umbrella",
        suggestedStyle = WallpaperStyle.ANIME
    ),
    QuickIdeaChip(
        label = "Divine Bansuri Minimal",
        rawPrompt = "krishna ji ki bansuri aur morpankh dark minimal look",
        suggestedStyle = WallpaperStyle.SPIRITUAL
    ),
    QuickIdeaChip(
        label = "Samurai Under Sakura",
        rawPrompt = "lone samurai standing under glowing cherry blossoms at midnight",
        suggestedStyle = WallpaperStyle.AUTO_CINEMATIC
    )
)

val SHOWCASE_PRESETS = listOf(
    ShowcasePreset(
        id = "showcase_rainy_bike",
        title = "Midnight Rain Cafe Racer",
        rawInput = "raat me barish aur ek akeli bike",
        style = WallpaperStyle.AUTO_CINEMATIC,
        engineeredPrompt = "A cinematic 9:16 vertical mobile phone wallpaper of a lone classic motorcycle parked on the side of a wet, rain-slicked city street at night. Glistening pavement with reflective puddles glowing under amber streetlights and distant neon shop signs in moody indigo, gold, and crimson tones. Gentle rain falling through volumetric mist, glistening droplets on the bike's chrome, exhaust, and wet leather seat. Low-angle framing emphasizing the motorcycle in the lower half, with the moody rainy night sky, street lamps, and hazy urban backdrop filling the upper frame, leaving subtle atmospheric headroom for a lockscreen clock. Deep cinematic shadows, natural lens flare, ultra-high detail, full-bleed screen composition, no text, no watermarks.",
        imageRes = R.drawable.img_showcase_rainy_bike_1797081820666
    ),
    ShowcasePreset(
        id = "showcase_cyber_shiva",
        title = "Cyberpunk Himalayan Mahadev",
        rawInput = "mahadev cyberpunk neon look",
        style = WallpaperStyle.CYBERPUNK,
        engineeredPrompt = "A majestic cyberpunk-inspired 9:16 vertical mobile wallpaper of Lord Shiva meditating atop a futuristic neon-lit Himalayan peak. Lord Shiva seated in deep meditation in the lower-middle frame, traditional dreadlocks (jatta) with faint glowing cybernetic patterns, a glowing blue neon crescent moon in his hair, a high-tech glowing trishul standing beside him emitting subtle electric energy, and a luminous Third Eye. Cyberpunk futuristic aesthetic mixed with ancient mysticism, neon teal, electric blue, and deep ultraviolet lighting cutting through Himalayan mountain mist and futuristic neon temple architecture in the lower thirds. The upper top portion features a vast cosmic night sky with neon nebulae and starry dust, providing clean dark space for a phone lockscreen clock. Hyper-detailed, 9:16 vertical mobile wallpaper aspect ratio, AMOLED-optimized deep blacks, full-bleed screen composition, no text, no watermarks.",
        imageRes = R.drawable.img_showcase_cyber_shiva_1797081821820
    ),
    ShowcasePreset(
        id = "showcase_amoled_peak",
        title = "AMOLED Crescent Obsidian Peak",
        rawInput = "kaale aasman me sunehra chand aur silent pahad amoled",
        style = WallpaperStyle.AMOLED_BLACK,
        engineeredPrompt = "A minimalist AMOLED-optimized 9:16 vertical mobile wallpaper of a solitary glowing golden crescent moon and delicate silver starfield suspended high in a pitch-black void night sky, casting warm amber rim light along a sleek jagged obsidian mountain silhouette mirrored in a calm alpine lake across the lower third. Wide-angle mobile framing keeping the upper 35 percent pure deep AMOLED black negative space for crisp smartphone lockscreen clock and notification readability. Ultra-crisp fine water ripples, subtle atmospheric golden mist, full-bleed screen composition, designed strictly for a smartphone lockscreen, no text, no watermarks, no borders.",
        imageRes = R.drawable.img_showcase_amoled_peak_1797081844926
    )
)
