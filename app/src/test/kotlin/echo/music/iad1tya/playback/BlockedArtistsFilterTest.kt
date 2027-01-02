package echo.music.iad1tya.playback

import echo.music.iad1tya.extensions.toMediaItem
import echo.music.iad1tya.models.MediaMetadata
import echo.music.iad1tya.playback.queues.Queue
import echo.music.iad1tya.playback.queues.filterBlockedArtists
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BlockedArtistsFilterTest {
  private fun song(id: String, artistId: String, artistName: String = artistId) =
    MediaMetadata(
        id = id,
        title = id,
        artists = listOf(MediaMetadata.Artist(artistId, artistName)),
        duration = 180,
      )
      .toMediaItem()

  private val items = listOf(song("1", "ok"), song("2", "bad"), song("3", "local", "Bad Name"))
  private val blocked = setOf("bad||Other", "gone||Bad Name")

  @Test
  fun songsAreBlockedByArtistIdOrName() {
    assertEquals(listOf("1"), items.filterBlockedArtists(blocked).map { it.mediaId })
  }

  @Test
  fun thePickedSongStays() {
    val result = items.filterBlockedArtists(blocked, keepMediaId = "2")

    assertEquals(listOf("1", "2"), result.map { it.mediaId })
  }

  @Test
  fun aRemovedSelectionStartsTheNextAllowedSongFromTheBeginning() {
    val status = Queue.Status(null, listOf(items[1], items[0]), 0, 500L)

    val result = status.filterBlockedArtists(blocked)

    assertEquals(0, result.mediaItemIndex)
    assertEquals(0L, result.position)
  }
}
