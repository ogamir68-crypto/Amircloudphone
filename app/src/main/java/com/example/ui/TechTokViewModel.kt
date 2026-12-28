package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.PreferencesRepository
import com.example.data.TechTokBackdrop
import com.example.data.TechTokCatalog
import com.example.data.TechTokCategory
import com.example.data.TechTokClip
import com.example.data.TechTokComment
import com.example.data.TechTokFeedFilter
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class TechTokUiState(
    val clips: List<TechTokClip> = TechTokCatalog.defaultClips(),
    val activeFilter: TechTokFeedFilter = TechTokFeedFilter.FOR_YOU,
    val selectedCategory: TechTokCategory? = null,
    val isPaused: Boolean = false,
    val activeCommentClipId: String? = null,
    val showCreateSheet: Boolean = false,
    val statusToast: String? = null,
) {
    val visibleClips: List<TechTokClip>
        get() = clips.filter { clip ->
            val matchesFeed = when (activeFilter) {
                TechTokFeedFilter.FOR_YOU -> true
                TechTokFeedFilter.FOLLOWING -> clip.isFollowing
                TechTokFeedFilter.SAVED -> clip.isBookmarked
            }
            val matchesCategory = selectedCategory == null || clip.category == selectedCategory
            matchesFeed && matchesCategory
        }

    val activeCommentClip: TechTokClip?
        get() = activeCommentClipId?.let { id -> clips.firstOrNull { it.id == id } }
}

/**
 * Persistent, crash-safe ViewModel for the TechTok Simulator.
 * Saves user-created clips, comments, likes, bookmarks, follows, and active
 * filters in DataStore so data stays intact when leaving the app.
 */
class TechTokViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepository = PreferencesRepository(application.applicationContext)
    private val _uiState = MutableStateFlow(TechTokUiState())
    val uiState: StateFlow<TechTokUiState> = _uiState.asStateFlow()
    private var persistJob: Job? = null
    private var hasHydrated = false

    init {
        viewModelScope.launch {
            val (clips, filter, category) = prefsRepository.loadTechTokData()
            _uiState.update {
                it.copy(
                    clips = clips,
                    activeFilter = filter,
                    selectedCategory = category,
                )
            }
            hasHydrated = true
        }
    }

    private fun schedulePersist() {
        if (!hasHydrated) return
        persistJob?.cancel()
        persistJob = viewModelScope.launch {
            delay(150L)
            val state = _uiState.value
            prefsRepository.saveTechTokData(state.clips, state.activeFilter, state.selectedCategory)
        }
    }

    fun persistNow() {
        if (!hasHydrated) return
        persistJob?.cancel()
        viewModelScope.launch {
            val state = _uiState.value
            prefsRepository.saveTechTokData(state.clips, state.activeFilter, state.selectedCategory)
        }
    }

    fun selectFilter(filter: TechTokFeedFilter) {
        _uiState.update { it.copy(activeFilter = filter, isPaused = false) }
        schedulePersist()
    }

    fun toggleCategory(category: TechTokCategory?) {
        _uiState.update { state ->
            val next = if (state.selectedCategory == category) null else category
            state.copy(selectedCategory = next, isPaused = false)
        }
        schedulePersist()
    }

    fun resetFilters() {
        _uiState.update {
            it.copy(activeFilter = TechTokFeedFilter.FOR_YOU, selectedCategory = null, isPaused = false)
        }
        schedulePersist()
    }

    fun togglePlayPause() {
        _uiState.update { it.copy(isPaused = !it.isPaused) }
    }

    fun setPaused(paused: Boolean) {
        _uiState.update { it.copy(isPaused = paused) }
    }

    fun toggleLike(clipId: String, forceLike: Boolean = false) {
        _uiState.update { state ->
            state.copy(
                clips = state.clips.map { clip ->
                    if (clip.id != clipId) return@map clip
                    if (forceLike && clip.isLiked) return@map clip
                    val nextLiked = if (forceLike) true else !clip.isLiked
                    val nextCount = (clip.likeCount + if (nextLiked) 1 else -1).coerceAtLeast(0)
                    clip.copy(isLiked = nextLiked, likeCount = nextCount)
                }
            )
        }
        schedulePersist()
    }

    fun toggleBookmark(clipId: String) {
        var saved = false
        _uiState.update { state ->
            state.copy(
                clips = state.clips.map { clip ->
                    if (clip.id != clipId) return@map clip
                    saved = !clip.isBookmarked
                    clip.copy(isBookmarked = saved)
                },
                statusToast = if (saved) "Saved to bookmarks" else "Removed from saved",
            )
        }
        schedulePersist()
    }

    fun toggleFollow(creatorHandle: String) {
        var nowFollowing = false
        _uiState.update { state ->
            val firstMatch = state.clips.firstOrNull { it.creatorHandle == creatorHandle }
            nowFollowing = !(firstMatch?.isFollowing ?: false)
            state.copy(
                clips = state.clips.map { clip ->
                    if (clip.creatorHandle == creatorHandle) clip.copy(isFollowing = nowFollowing) else clip
                },
                statusToast = if (nowFollowing) "Following $creatorHandle" else "Unfollowed $creatorHandle",
            )
        }
        schedulePersist()
    }

    fun openComments(clipId: String) {
        _uiState.update { it.copy(activeCommentClipId = clipId, isPaused = true) }
    }

    fun closeComments() {
        _uiState.update { it.copy(activeCommentClipId = null, isPaused = false) }
    }

    fun addComment(clipId: String, rawBody: String) {
        val clean = rawBody.trim().take(240)
        if (clean.isEmpty()) return
        val newComment = TechTokComment(
            id = "cmt-${UUID.randomUUID().toString().take(8)}",
            authorHandle = "@you",
            body = clean,
            timestampLabel = "now",
            likes = 0,
        )
        _uiState.update { state ->
            state.copy(
                clips = state.clips.map { clip ->
                    if (clip.id != clipId) return@map clip
                    // Keep list bounded for predictable memory usage
                    clip.copy(comments = (listOf(newComment) + clip.comments).take(80))
                }
            )
        }
        schedulePersist()
    }

    fun incrementShare(clipId: String) {
        _uiState.update { state ->
            state.copy(
                clips = state.clips.map { clip ->
                    if (clip.id == clipId) clip.copy(shareCount = clip.shareCount + 1) else clip
                }
            )
        }
        schedulePersist()
    }

    fun setCreateSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showCreateSheet = visible, isPaused = visible) }
    }

    fun publishSimulatedClip(
        rawTitle: String,
        rawCaption: String,
        rawSnippet: String,
        category: TechTokCategory,
        backdrop: TechTokBackdrop,
    ): Boolean {
        val title = rawTitle.trim().take(60)
        val caption = rawCaption.trim().take(220)
        if (title.isEmpty() || caption.isEmpty()) return false
        val snippet = rawSnippet.trim().take(160).ifEmpty {
            "// Posted in TechTok Simulator\nprintln(\"$title\")"
        }

        val clip = TechTokClip(
            id = "tt-user-${UUID.randomUUID().toString().take(8)}",
            creatorName = "You",
            creatorHandle = "@amir_creator",
            title = title,
            caption = caption,
            snippetLabel = "${category.label} • Draft",
            snippetCode = snippet,
            soundTitle = "Original Sound • @amir_creator",
            category = category,
            backdrop = backdrop,
            durationSeconds = 10,
            likeCount = 1,
            shareCount = 0,
            isLiked = true,
            isFollowing = true,
        )

        _uiState.update { state ->
            // Bound total in-memory clips to 50 to prevent unbounded memory growth
            state.copy(
                clips = (listOf(clip) + state.clips).take(50),
                activeFilter = TechTokFeedFilter.FOR_YOU,
                selectedCategory = null,
                showCreateSheet = false,
                isPaused = false,
                statusToast = "Posted to simulated feed!",
            )
        }
        schedulePersist()
        return true
    }

    fun consumeToast() {
        _uiState.update { it.copy(statusToast = null) }
    }
}
