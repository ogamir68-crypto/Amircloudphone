package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.TechTokBackdrop
import com.example.data.TechTokCategory
import com.example.data.TechTokClip
import com.example.data.TechTokFeedFilter
import com.example.data.formatCompactCount
import com.example.ui.TechTokUiState
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusCoral
import com.example.ui.theme.StatusEmerald
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.sin

/**
 * Crash-proof TechTok Simulator:
 * - Zero hardware video codecs, MediaPlayer, ExoPlayer, or network streams that can crash.
 * - Uses bundled artwork + GPU-safe Canvas motion + strict bounds-checked VerticalPager.
 * - Clearly labeled as SIMULATOR so users always know content runs locally.
 */
@Composable
fun TechTokScreen(
    state: TechTokUiState,
    onSelectFilter: (TechTokFeedFilter) -> Unit,
    onToggleCategory: (TechTokCategory?) -> Unit,
    onResetFilters: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onToggleLike: (clipId: String, forceLike: Boolean) -> Unit,
    onToggleBookmark: (clipId: String) -> Unit,
    onToggleFollow: (creatorHandle: String) -> Unit,
    onOpenComments: (clipId: String) -> Unit,
    onCloseComments: () -> Unit,
    onAddComment: (clipId: String, body: String) -> Unit,
    onShareClip: (clipId: String) -> Unit,
    onShowCreateSheet: (Boolean) -> Unit,
    onPublishClip: (title: String, caption: String, snippet: String, category: TechTokCategory, backdrop: TechTokBackdrop) -> Boolean,
    onConsumeToast: () -> Unit,
    isCompactMode: Boolean = false,
    onBackClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val clips = state.visibleClips

    LaunchedEffect(state.statusToast) {
        if (state.statusToast != null) {
            delay(2000L)
            onConsumeToast()
        }
    }

    state.activeCommentClip?.let { commentClip ->
        TechTokCommentsSheet(
            clip = commentClip,
            onAddComment = { body -> onAddComment(commentClip.id, body) },
            onDismiss = onCloseComments,
        )
    }

    if (state.showCreateSheet) {
        TechTokCreatePostSheet(
            onPublish = onPublishClip,
            onDismiss = { onShowCreateSheet(false) },
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = if (isCompactMode) 600.dp else 540.dp),
        ) {
            if (clips.isEmpty()) {
                EmptyTechTokFeed(
                    onReset = onResetFilters,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                // Re-key pager safely when filter or feed head changes so index never goes out of bounds
                val pagerKey = "${state.activeFilter.name}-${state.selectedCategory?.name.orEmpty()}-${clips.size}-${clips.firstOrNull()?.id.orEmpty()}"
                key(pagerKey) {
                    val pagerState = rememberPagerState(
                        initialPage = 0,
                        pageCount = { clips.size },
                    )
                    val scope = rememberCoroutineScope()

                    VerticalPager(
                        state = pagerState,
                        key = { index -> clips.getOrNull(index)?.id ?: "fallback-$index" },
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("techtok_vertical_pager"),
                    ) { page ->
                        val clip = clips.getOrNull(page)
                        if (clip == null) {
                            EmptyTechTokFeed(onReset = onResetFilters, modifier = Modifier.fillMaxSize())
                        } else {
                            val isCurrentPage = pagerState.currentPage == page
                            TechTokClipPage(
                                clip = clip,
                                isActive = isCurrentPage,
                                isPaused = state.isPaused,
                                isCompact = isCompactMode,
                                onTogglePlayPause = onTogglePlayPause,
                                onDoubleTapLike = { onToggleLike(clip.id, true) },
                                onToggleLike = { onToggleLike(clip.id, false) },
                                onToggleBookmark = { onToggleBookmark(clip.id) },
                                onToggleFollow = { onToggleFollow(clip.creatorHandle) },
                                onOpenComments = { onOpenComments(clip.id) },
                                onShare = {
                                    onShareClip(clip.id)
                                    runCatching {
                                        val shareText = "${clip.title} by ${clip.creatorHandle}\n${clip.caption}\n\n${clip.snippetCode}"
                                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, clip.title)
                                            putExtra(Intent.EXTRA_TEXT, shareText)
                                        }
                                        context.startActivity(Intent.createChooser(sendIntent, "Share TechTok Tip"))
                                    }
                                },
                                onAutoAdvance = {
                                    val count = clips.size
                                    if (count > 1) {
                                        val nextPage = (page + 1) % count
                                        if (nextPage in 0 until count) {
                                            scope.launch {
                                                runCatching { pagerState.animateScrollToPage(nextPage) }
                                            }
                                        }
                                    }
                                },
                            )
                        }
                    }
                }
            }

            // Floating Top Bar: Feed Tabs + SIMULATOR Pill + Create Button
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Black.copy(alpha = 0.78f), Color.Transparent)
                        )
                    )
                    .padding(horizontal = if (isCompactMode) 6.dp else 10.dp, vertical = if (isCompactMode) 4.dp else 8.dp),
                verticalArrangement = Arrangement.spacedBy(if (isCompactMode) 4.dp else 6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    if (onBackClick != null) {
                        IconButton(
                            onClick = onBackClick,
                            modifier = Modifier.testTag("techtok_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = StatusAmber.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, StatusAmber.copy(alpha = 0.65f)),
                        ) {
                            Text(
                                text = stringResource(R.string.techtok_simulator_badge),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = StatusAmber,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TechTokFeedFilter.entries.forEach { filter ->
                            val selected = state.activeFilter == filter
                            Surface(
                                onClick = { onSelectFilter(filter) },
                                shape = RoundedCornerShape(50),
                                color = if (selected) Color.White.copy(alpha = 0.20f) else Color.Transparent,
                                modifier = Modifier.testTag("techtok_filter_${filter.name.lowercase()}"),
                            ) {
                                Text(
                                    text = filter.label,
                                    style = if (isCompactMode) {
                                        MaterialTheme.typography.labelSmall
                                    } else {
                                        MaterialTheme.typography.labelLarge
                                    },
                                    color = if (selected) Color.White else Color.White.copy(alpha = 0.68f),
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.padding(
                                        horizontal = if (isCompactMode) 8.dp else 11.dp,
                                        vertical = if (isCompactMode) 6.dp else 8.dp,
                                    ),
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = { onShowCreateSheet(true) },
                        modifier = Modifier.testTag("techtok_create_post_button"),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ElectricBlue,
                            border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.8f)),
                            modifier = Modifier.size(if (isCompactMode) 28.dp else 32.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = "Create simulated post",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }

                if (!isCompactMode) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(horizontal = 2.dp),
                    ) {
                        items(TechTokCategory.entries, key = { it.name }) { category ->
                            val selected = state.selectedCategory == category
                            Surface(
                                onClick = { onToggleCategory(category) },
                                shape = RoundedCornerShape(50),
                                color = if (selected) RoyalPurple.copy(alpha = 0.85f) else Color.Black.copy(alpha = 0.35f),
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) CyanAccent else Color.White.copy(alpha = 0.22f),
                                ),
                                modifier = Modifier.testTag("techtok_cat_${category.name.lowercase()}"),
                            ) {
                                Text(
                                    text = category.tag,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Ephemeral toast banner inside TechTok viewport
            AnimatedVisibility(
                visible = state.statusToast != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = if (isCompactMode) 56.dp else 98.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = ObsidianBg.copy(alpha = 0.90f),
                    border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.6f)),
                ) {
                    Text(
                        text = state.statusToast.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = CyanAccent,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun TechTokClipPage(
    clip: TechTokClip,
    isActive: Boolean,
    isPaused: Boolean,
    isCompact: Boolean,
    onTogglePlayPause: () -> Unit,
    onDoubleTapLike: () -> Unit,
    onToggleLike: () -> Unit,
    onToggleBookmark: () -> Unit,
    onToggleFollow: () -> Unit,
    onOpenComments: () -> Unit,
    onShare: () -> Unit,
    onAutoAdvance: () -> Unit,
) {
    val currentOnTogglePlayPause by rememberUpdatedState(onTogglePlayPause)
    val currentOnDoubleTapLike by rememberUpdatedState(onDoubleTapLike)
    val currentOnAutoAdvance by rememberUpdatedState(onAutoAdvance)

    var progress by remember(clip.id) { mutableFloatStateOf(0f) }
    var showHeartBurst by remember { mutableStateOf(false) }

    // Safe playback timer — only runs while clip is active and unpaused
    val durationMs = (clip.durationSeconds.coerceIn(5, 30) * 1000L)
    LaunchedEffect(clip.id, isActive, isPaused) {
        if (!isActive || isPaused) return@LaunchedEffect
        val tickMs = 80L
        val step = tickMs.toFloat() / durationMs.toFloat()
        while (true) {
            delay(tickMs)
            val next = progress + step
            if (next >= 1f) {
                progress = 0f
                currentOnAutoAdvance()
            } else {
                progress = next
            }
        }
    }

    LaunchedEffect(showHeartBurst) {
        if (showHeartBurst) {
            delay(650L)
            showHeartBurst = false
        }
    }

    val backdropRes = when (clip.backdrop) {
        TechTokBackdrop.STUDIO -> R.drawable.img_techtok_studio
        TechTokBackdrop.CYBER -> R.drawable.img_techtok_cyber
        TechTokBackdrop.WALLPAPER -> R.drawable.img_phone_wallpaper
    }
    val previewPainter = if (LocalInspectionMode.current) painterResource(backdropRes) else null

    val infiniteTransition = rememberInfiniteTransition(label = "techtokAmbient")
    val pulsePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "wavePhase",
    )
    val discAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "discSpin",
    )

    val accentColor = when (clip.category) {
        TechTokCategory.ANDROID -> StatusEmerald
        TechTokCategory.CODING -> ElectricBlue
        TechTokCategory.CLOUD -> CyanAccent
        TechTokCategory.HARDWARE -> RoyalPurple
        TechTokCategory.SECURITY -> StatusCoral
        TechTokCategory.LINUX -> StatusAmber
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(clip.id) {
                detectTapGestures(
                    onTap = { currentOnTogglePlayPause() },
                    onDoubleTap = {
                        showHeartBurst = true
                        currentOnDoubleTapLike()
                    },
                )
            },
    ) {
        // Safe local raster backdrop decoded asynchronously with Coil
        AsyncImage(
            model = backdropRes,
            contentDescription = "${clip.title} backdrop",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        // Atmospheric readability vignette
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.56f),
                            Color.Black.copy(alpha = 0.24f),
                            Color.Black.copy(alpha = 0.50f),
                            Color.Black.copy(alpha = 0.88f),
                        )
                    )
                ),
        )

        // GPU-safe ambient equalizer bar visual at mid-screen (zero media codecs!)
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isCompact) 36.dp else 56.dp)
                .align(Alignment.Center)
                .padding(horizontal = 24.dp),
        ) {
            val barCount = 18
            val barWidth = (size.width / (barCount * 2f)).coerceAtLeast(3f)
            val gap = (size.width - barCount * barWidth) / (barCount - 1).coerceAtLeast(1)
            for (i in 0 until barCount) {
                val activeFactor = if (isActive && !isPaused) {
                    (0.35f + 0.65f * ((sin(pulsePhase + i * 0.55f) + 1f) / 2f))
                } else 0.22f
                val barHeight = (size.height * activeFactor).coerceAtLeast(6f)
                val x = i * (barWidth + gap)
                val y = (size.height - barHeight) / 2f
                drawRoundRect(
                    color = accentColor.copy(alpha = 0.22f + activeFactor * 0.28f),
                    topLeft = Offset(x, y),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
                )
            }
        }

        // Featured Center Tech Tip / Code Snippet Card
        Surface(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = if (isCompact) 14.dp else 22.dp)
                .padding(end = if (isCompact) 42.dp else 56.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = ObsidianBg.copy(alpha = 0.82f),
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.65f)),
            shadowElevation = 8.dp,
        ) {
            Column(
                modifier = Modifier.padding(if (isCompact) 11.dp else 16.dp),
                verticalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(accentColor),
                    )
                    Text(
                        text = clip.snippetLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(
                    text = clip.title,
                    style = if (isCompact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.Black.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = clip.snippetCode,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = if (isCompact) 10.sp else 12.sp,
                            lineHeight = if (isCompact) 14.sp else 17.sp,
                        ),
                        color = CyanAccent,
                        modifier = Modifier.padding(if (isCompact) 8.dp else 12.dp),
                    )
                }
            }
        }

        // Pause indicator overlay
        AnimatedVisibility(
            visible = isPaused && isActive,
            enter = fadeIn() + scaleIn(),
            exit = fadeOut() + scaleOut(),
            modifier = Modifier.align(Alignment.Center),
        ) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.55f),
                modifier = Modifier.size(64.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "Paused",
                        tint = Color.White,
                        modifier = Modifier.size(36.dp),
                    )
                }
            }
        }

        // Double-tap Heart Burst Animation
        AnimatedVisibility(
            visible = showHeartBurst,
            enter = scaleIn(animationSpec = spring(dampingRatio = 0.45f)) + fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center),
        ) {
            Icon(
                imageVector = Icons.Filled.Favorite,
                contentDescription = null,
                tint = StatusCoral,
                modifier = Modifier.size(92.dp),
            )
        }

        // Right-side Action Rail
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = if (isCompact) 4.dp else 8.dp, bottom = if (isCompact) 22.dp else 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 10.dp),
        ) {
            // Creator Avatar + accessible Follow badge
            Box(
                modifier = Modifier.size(if (isCompact) 48.dp else 54.dp),
                contentAlignment = Alignment.TopCenter,
            ) {
                Surface(
                    shape = CircleShape,
                    color = ObsidianBg,
                    border = BorderStroke(2.dp, accentColor),
                    modifier = Modifier.size(if (isCompact) 38.dp else 44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = clip.creatorName.take(1).uppercase(),
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onToggleFollow)
                        .testTag("techtok_follow_${clip.id}"),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (clip.isFollowing) StatusEmerald else StatusCoral,
                        modifier = Modifier.size(22.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (clip.isFollowing) Icons.Filled.Check else Icons.Filled.Add,
                                contentDescription = if (clip.isFollowing) "Unfollow ${clip.creatorHandle}" else "Follow ${clip.creatorHandle}",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                }
            }

            // Like
            val likeScale by animateFloatAsState(
                targetValue = if (clip.isLiked) 1.15f else 1f,
                animationSpec = spring(dampingRatio = 0.45f),
                label = "likePop",
            )
            ActionRailButton(
                icon = if (clip.isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                tint = if (clip.isLiked) StatusCoral else Color.White,
                countText = formatCompactCount(clip.likeCount),
                contentDescription = "Like clip",
                testTag = "techtok_like_${clip.id}",
                iconModifier = Modifier.scale(likeScale),
                onClick = onToggleLike,
            )

            // Comments
            ActionRailButton(
                icon = Icons.Filled.ChatBubble,
                tint = Color.White,
                countText = formatCompactCount(clip.comments.size),
                contentDescription = "Open comments",
                testTag = "techtok_comment_${clip.id}",
                onClick = onOpenComments,
            )

            // Bookmark
            ActionRailButton(
                icon = if (clip.isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                tint = if (clip.isBookmarked) StatusAmber else Color.White,
                countText = if (clip.isBookmarked) "Saved" else "Save",
                contentDescription = "Save clip",
                testTag = "techtok_save_${clip.id}",
                onClick = onToggleBookmark,
            )

            // Share
            ActionRailButton(
                icon = Icons.Filled.Share,
                tint = Color.White,
                countText = formatCompactCount(clip.shareCount),
                contentDescription = "Share clip",
                testTag = "techtok_share_${clip.id}",
                onClick = onShare,
            )

            // Spinning Vinyl Sound Disc
            Surface(
                shape = CircleShape,
                color = ObsidianBg,
                border = BorderStroke(2.dp, Color.White.copy(alpha = 0.35f)),
                modifier = Modifier
                    .size(if (isCompact) 32.dp else 40.dp)
                    .rotate(if (isActive && !isPaused) discAngle else 0f),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.MusicNote,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }

        // Bottom-left Creator Caption & Sound Info
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(start = if (isCompact) 10.dp else 14.dp, end = if (isCompact) 62.dp else 76.dp, bottom = if (isCompact) 14.dp else 20.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = clip.creatorHandle,
                    style = if (isCompact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(
                    imageVector = Icons.Filled.Verified,
                    contentDescription = null,
                    tint = CyanAccent,
                    modifier = Modifier.size(14.dp),
                )
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = accentColor.copy(alpha = 0.25f),
                ) {
                    Text(
                        text = clip.category.tag,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                    )
                }
            }
            Text(
                text = clip.caption,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = if (isCompact) 11.sp else 13.sp,
                ),
                color = Color.White.copy(alpha = 0.92f),
                maxLines = if (isCompact) 2 else 3,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = if (isPaused) Icons.Filled.Pause else Icons.Filled.MusicNote,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(13.dp),
                )
                Text(
                    text = clip.soundTitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Smooth bottom playback progress indicator
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            color = accentColor,
            trackColor = Color.White.copy(alpha = 0.18f),
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun ActionRailButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    countText: String,
    contentDescription: String,
    testTag: String,
    iconModifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(
            onClick = onClick,
            modifier = Modifier.testTag(testTag),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = iconModifier.size(28.dp),
            )
        }
        Text(
            text = countText,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = Color.White,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun EmptyTechTokFeed(
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .background(ObsidianBg)
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Filled.SmartDisplay,
            contentDescription = null,
            tint = CyanAccent,
            modifier = Modifier.size(48.dp),
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.techtok_empty_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.techtok_empty_body),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = onReset,
            modifier = Modifier.testTag("techtok_reset_filter_button"),
        ) {
            Text("Show All Clips")
        }
    }
}
