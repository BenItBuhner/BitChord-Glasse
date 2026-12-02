package com.music.bitchord.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import com.music.bitchord.data.canvas.CanvasArtwork
import com.music.bitchord.data.settings.LibrarySort
import kotlinx.coroutines.flow.StateFlow

/**
 * What the shared pages — Home, Explore, Library, Search and the rows they are
 * built from — need from the app around them: a handful of the user's settings
 * and which tracks are on disk. The phone answers from `AppSettings` and
 * `Downloads`, the desktop from its own stores; the pages read the same values
 * either way. Installed once at start, beside [com.music.bitchord.ui.player.PlayerPlatform].
 */
interface AppUiHost {
    /** A swipe on a track row plays it next rather than adding it to the end of the queue. */
    val swipeToPlayNext: StateFlow<Boolean>

    /** Playlist browse ids pinned to the front of the Library's Playlists shelf, in pin order. */
    val pinnedPlaylists: StateFlow<List<String>>

    /** How a Library "Show all" grid is ordered. */
    val librarySort: StateFlow<LibrarySort>

    /** Video ids of the tracks already downloaded, for the mark on their rows. */
    @Composable
    fun downloadedIds(): Set<String>

    /**
     * A release's motion cover, for Home's Top Picks — the same lookup the
     * album page makes. Null is the normal answer, and the only one where the
     * user has animated artwork off or the platform has no lookup.
     */
    suspend fun releaseMotion(album: String, artist: String): CanvasArtwork? = null

    /**
     * Apple Music's looping clip of the YouTube artist [browseId], billed as
     * [artistName], for Home's Top Picks. Null as for [releaseMotion].
     */
    suspend fun artistMotion(browseId: String, artistName: String): CanvasArtwork? = null
}

object AppUi {
    @Volatile
    private var installed: AppUiHost? = null

    fun install(host: AppUiHost) {
        installed = host
    }

    val host: AppUiHost
        get() = checkNotNull(installed) { "AppUi.install was not called" }
}

/**
 * Whether the feeds answer a pull at the top with a refresh.
 *
 * On a phone that is a drag with a finger. A window has no such gesture — only
 * the mouse wheel, which scrolling up past the top of a page would turn into a
 * refresh nobody asked for — so the desktop switches it off.
 */
val LocalPullToRefreshEnabled = staticCompositionLocalOf { true }

/**
 * The fling every page's vertical list uses. Null keeps the platform's own; the phone
 * provides Glassé's iOS deceleration under Liquid Glass (`rememberGlassFlingBehavior`),
 * so a flick glides on and eases into the bounce like the Glassé demo does instead of
 * Android's short, hard stop.
 */
val LocalPageFling = staticCompositionLocalOf<androidx.compose.foundation.gestures.FlingBehavior?> { null }

/**
 * How a sideways shelf that settles on a card flings. Null keeps Compose's own snapping; the
 * phone provides Glassé's (`rememberGlassSnapFlingBehavior`) under Liquid Glass: iOS's
 * deceleration for the glide and the kit's spring for the settle.
 */
val LocalShelfFling = staticCompositionLocalOf<(@Composable (androidx.compose.foundation.lazy.LazyListState) -> androidx.compose.foundation.gestures.FlingBehavior)?> { null }

/** [LocalShelfFling] for [state], or Compose's own snapping. */
@Composable
fun shelfFling(state: androidx.compose.foundation.lazy.LazyListState): androidx.compose.foundation.gestures.FlingBehavior =
    LocalShelfFling.current?.invoke(state)
        ?: androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior(lazyListState = state)

/** [LocalPageFling], or the platform's default fling. */
@Composable
fun pageFling(): androidx.compose.foundation.gestures.FlingBehavior =
    LocalPageFling.current ?: androidx.compose.foundation.gestures.ScrollableDefaults.flingBehavior()

/**
 * How every scroller scrolls. Null keeps the platform's own touch scrolling (with [LocalPageFling]); under Liquid
 * Glass the phone provides Glassé's `glassScroll`, the Glassé demo's own scroller: the content follows the finger
 * from where it went down, flings, rubber-bands and bounces exactly as the demo's lists do. A scroller that takes it
 * turns its own touch scrolling off (`userScrollEnabled = nativeScroll()`), see [pageScroll].
 */
val LocalPageScroll = staticCompositionLocalOf<(@Composable (androidx.compose.foundation.gestures.ScrollableState, Boolean, androidx.compose.foundation.interaction.MutableInteractionSource?) -> androidx.compose.ui.Modifier)?> { null }

/** False when [LocalPageScroll] scrolls the page (pass as a lazy list's `userScrollEnabled`). */
@Composable
fun nativeScroll(): Boolean = LocalPageScroll.current == null

/**
 * A lazy list or grid scrolled by [LocalPageScroll]: put it last on the list's modifier and pass
 * `userScrollEnabled = nativeScroll()`. [drags] gets a DragInteraction for each drag.
 */
@Composable
fun androidx.compose.ui.Modifier.pageScroll(
    state: androidx.compose.foundation.gestures.ScrollableState,
    horizontal: Boolean = false,
    drags: androidx.compose.foundation.interaction.MutableInteractionSource? = null,
): androidx.compose.ui.Modifier = LocalPageScroll.current?.let { this.then(it(state, horizontal, drags)) } ?: this

/** `verticalScroll` through [LocalPageScroll], or the platform's with [pageFling]. */
@Composable
fun androidx.compose.ui.Modifier.pageVerticalScroll(state: androidx.compose.foundation.ScrollState): androidx.compose.ui.Modifier {
    val page = LocalPageScroll.current ?: return this.verticalScroll(state, flingBehavior = pageFling())
    return this.then(page(state, false, null)).verticalScroll(state, enabled = false)
}

/** `horizontalScroll` through [LocalPageScroll], or the platform's with [pageFling]. */
@Composable
fun androidx.compose.ui.Modifier.pageHorizontalScroll(state: androidx.compose.foundation.ScrollState): androidx.compose.ui.Modifier {
    val page = LocalPageScroll.current ?: return this.horizontalScroll(state, flingBehavior = pageFling())
    return this.then(page(state, true, null)).horizontalScroll(state, enabled = false)
}
