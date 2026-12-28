package com.example.data

import com.squareup.moshi.JsonClass
import kotlin.math.max

enum class TechTokFeedFilter(val label: String) {
    FOR_YOU("For You"),
    FOLLOWING("Following"),
    SAVED("Saved"),
}

enum class TechTokCategory(val label: String, val tag: String) {
    ANDROID("Android", "#android"),
    CODING("Coding", "#coding"),
    CLOUD("Cloud", "#cloud"),
    HARDWARE("Hardware", "#hardware"),
    SECURITY("Security", "#security"),
    LINUX("Linux", "#linux"),
}

enum class TechTokBackdrop {
    STUDIO,
    CYBER,
    WALLPAPER,
}

@JsonClass(generateAdapter = true)
data class TechTokComment(
    val id: String,
    val authorHandle: String,
    val body: String,
    val timestampLabel: String,
    val likes: Int = 0,
)

@JsonClass(generateAdapter = true)
data class TechTokClip(
    val id: String,
    val creatorName: String,
    val creatorHandle: String,
    val title: String,
    val caption: String,
    val snippetLabel: String,
    val snippetCode: String,
    val soundTitle: String,
    val category: TechTokCategory,
    val backdrop: TechTokBackdrop,
    val durationSeconds: Int = 12,
    val likeCount: Int = 0,
    val shareCount: Int = 0,
    val isLiked: Boolean = false,
    val isBookmarked: Boolean = false,
    val isFollowing: Boolean = false,
    val comments: List<TechTokComment> = emptyList(),
)

object TechTokCatalog {
    fun defaultClips(): List<TechTokClip> = listOf(
        TechTokClip(
            id = "tt-compose-keys",
            creatorName = "Nadia Dev",
            creatorHandle = "@nadiacompose",
            title = "Stop LazyColumn Jitter in 1 Line",
            caption = "Always pass a stable key in LazyColumn items so Compose keeps scroll position and skips extra recompositions.",
            snippetLabel = "Kotlin • Compose",
            snippetCode = "items(clips, key = { it.id }) { clip ->\n    ClipCard(clip = clip)\n}",
            soundTitle = "Synthwave Lo-Fi • Loop 01",
            category = TechTokCategory.ANDROID,
            backdrop = TechTokBackdrop.STUDIO,
            durationSeconds = 11,
            likeCount = 14820,
            shareCount = 1240,
            isFollowing = true,
            comments = listOf(
                TechTokComment("c1", "@dev_raf", "Fixed my feed stutter immediately.", "2h", 42),
                TechTokComment("c2", "@mira_ui", "Adding contentType helps even more on big lists!", "1h", 19),
            ),
        ),
        TechTokClip(
            id = "tt-null-safe",
            creatorName = "Samir Codes",
            creatorHandle = "@samirkotlin",
            title = "Zero-Crash Pager Indexing",
            caption = "Never call list[page] blindly inside a pager. Use getOrNull and a safe empty state so rapid swipes never crash.",
            snippetLabel = "Kotlin • Safety",
            snippetCode = "val clip = clips.getOrNull(page)\nif (clip == null) EmptyFeedState()\nelse TechTokCard(clip)",
            soundTitle = "Midnight Keyboard • Original",
            category = TechTokCategory.CODING,
            backdrop = TechTokBackdrop.CYBER,
            durationSeconds = 10,
            likeCount = 22310,
            shareCount = 2890,
            isFollowing = true,
            comments = listOf(
                TechTokComment("c3", "@omar_kt", "getOrNull saved my demo before launch.", "5h", 67),
            ),
        ),
        TechTokClip(
            id = "tt-redroid-tip",
            creatorName = "Cloud Rig Lab",
            creatorHandle = "@cloudriglab",
            title = "Self-Host Free Cloud Android",
            caption = "Bind your Redroid container to localhost behind HTTPS and keep ADB private inside Docker instead of opening port 5555.",
            snippetLabel = "Docker • Security",
            snippetCode = "ports:\n  - \"127.0.0.1:5555:5555\"\nrestart: unless-stopped",
            soundTitle = "Fiber Pulse • TechTok Beat",
            category = TechTokCategory.CLOUD,
            backdrop = TechTokBackdrop.WALLPAPER,
            durationSeconds = 12,
            likeCount = 18640,
            shareCount = 3410,
            comments = listOf(
                TechTokComment("c4", "@amir_ops", "Clean reverse proxy setup is a must.", "3h", 28),
            ),
        ),
        TechTokClip(
            id = "tt-chip-thermals",
            creatorName = "Silicon Macro",
            creatorHandle = "@siliconmacro",
            title = "Why Vapor Chambers Cool Faster",
            caption = "Phase-change liquid inside a thin copper chamber spreads hotspot heat across the whole phone chassis in milliseconds.",
            snippetLabel = "Hardware • Thermals",
            snippetCode = "Hotspot -> Vaporizes Liquid\nCool Edge -> Condenses Back\nSteady Clocks Under Load",
            soundTitle = "Sub-Bass Circuit • Loop 04",
            category = TechTokCategory.HARDWARE,
            backdrop = TechTokBackdrop.CYBER,
            durationSeconds = 11,
            likeCount = 31900,
            shareCount = 4120,
            comments = listOf(
                TechTokComment("c5", "@techie_z", "Love the macro lighting on chip shots.", "6h", 104),
            ),
        ),
        TechTokClip(
            id = "tt-pbkdf2",
            creatorName = "ZeroTrust Tips",
            creatorHandle = "@zerotrusttips",
            title = "Never Store Plaintext Passwords",
            caption = "Use salted PBKDF2, scrypt, or Argon2 with constant-time comparison so leaked files never expose real user passwords.",
            snippetLabel = "AppSec • Hashing",
            snippetCode = "val match = MessageDigest.isEqual(\n    computedHash,\n    storedHash,\n)",
            soundTitle = "Obsidian Signal • Original",
            category = TechTokCategory.SECURITY,
            backdrop = TechTokBackdrop.STUDIO,
            durationSeconds = 13,
            likeCount = 12450,
            shareCount = 1980,
            isFollowing = true,
            comments = listOf(
                TechTokComment("c6", "@sec_lena", "Constant-time compare is underrated.", "4h", 51),
            ),
        ),
        TechTokClip(
            id = "tt-linux-grep",
            creatorName = "Shell Craft",
            creatorHandle = "@shellcraft",
            title = "Search Code 10x Faster",
            caption = "Skip huge cache folders while searching Android projects from the terminal using grep exclude flags.",
            snippetLabel = "Bash • Terminal",
            snippetCode = "grep -rnIE \"ViewModel\" app/src \\\n  --exclude-dir=build \\\n  --exclude-dir=.gradle",
            soundTitle = "Clicky Switches • ASMR Mix",
            category = TechTokCategory.LINUX,
            backdrop = TechTokBackdrop.WALLPAPER,
            durationSeconds = 9,
            likeCount = 9730,
            shareCount = 870,
            comments = listOf(
                TechTokComment("c7", "@linus_jr", "Instant results even on giant repos.", "8h", 15),
            ),
        ),
        TechTokClip(
            id = "tt-git-restore",
            creatorName = "Commit Clinic",
            creatorHandle = "@commitclinic",
            title = "Undo One File Cleanly",
            caption = "Broke one file? Use git restore on just that path instead of wiping out everything else you edited.",
            snippetLabel = "Git • Workflow",
            snippetCode = "git status --short\ngit restore path/to/File.kt",
            soundTitle = "Focus Pulse • Night Shift",
            category = TechTokCategory.CODING,
            backdrop = TechTokBackdrop.STUDIO,
            durationSeconds = 8,
            likeCount = 16200,
            shareCount = 2150,
            comments = listOf(
                TechTokComment("c8", "@ray_builds", "Way clearer than the old checkout syntax.", "1d", 33),
            ),
        ),
        TechTokClip(
            id = "tt-edge-insets",
            creatorName = "Pixel Polish",
            creatorHandle = "@pixelpolish",
            title = "Edge-to-Edge Without Overlap",
            caption = "Combine enableEdgeToEdge() with WindowInsets.safeDrawing so camera cutouts and gesture pills never clip your buttons.",
            snippetLabel = "Android 15 • UI",
            snippetCode = "Scaffold(\n    contentWindowInsets = WindowInsets.safeDrawing\n) { inner -> ... }",
            soundTitle = "Glass Horizon • Ambient",
            category = TechTokCategory.ANDROID,
            backdrop = TechTokBackdrop.CYBER,
            durationSeconds = 11,
            likeCount = 19840,
            shareCount = 1690,
            comments = listOf(
                TechTokComment("c9", "@hana_dev", "Also keep touch targets >= 48.dp!", "7h", 46),
            ),
        ),
    )
}

fun formatCompactCount(rawCount: Int): String {
    val count = max(0, rawCount)
    return when {
        count >= 1_000_000 -> String.format(java.util.Locale.US, "%.1fM", count / 1_000_000.0).replace(".0M", "M")
        count >= 1_000 -> String.format(java.util.Locale.US, "%.1fK", count / 1_000.0).replace(".0K", "K")
        else -> count.toString()
    }
}
