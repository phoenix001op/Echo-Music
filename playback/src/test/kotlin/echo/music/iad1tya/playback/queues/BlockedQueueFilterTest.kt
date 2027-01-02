package echo.music.iad1tya.playback.queues

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class BlockedQueueFilterTest {
  private val items = listOf("a", "x", "b", "c")
  private val blocked = { item: String -> item == "x" }

  @Test
  fun restoreKeepsTheSameSongSelected() {
    val result = filterSavedQueue(items, 2, null, blocked)

    assertEquals(listOf("a", "b", "c"), result.items)
    assertEquals(1, result.currentIndex)
    assertEquals(true, result.currentKept)
  }

  @Test
  fun removedCurrentSongGivesWayToTheNextOne() {
    val result = filterSavedQueue(items, 1, null, blocked)

    assertEquals(1, result.currentIndex)
    assertEquals(false, result.currentKept)
  }

  @Test
  fun removedCurrentSongFollowsTheShuffleOrder() {
    val result = filterSavedQueue(items, 1, listOf(2, 1, 3, 0), blocked)

    assertEquals(listOf(1, 2, 0), result.shuffledIndices)
    assertEquals(2, result.currentIndex)
  }

  @Test
  fun nothingLeftGivesAnEmptyQueue() {
    val result = filterSavedQueue(listOf("x"), 0, listOf(0), blocked)

    assertEquals(emptyList<String>(), result.items)
    assertEquals(0, result.currentIndex)
  }

  @Test
  fun fullyBlockedPagesAreSkipped() = runBlocking {
    val pages = ArrayDeque(listOf(listOf("x"), listOf("x"), listOf("x", "a")))

    val page =
      nextAllowedPage(
        hasNextPage = { pages.isNotEmpty() },
        fetch = { pages.removeFirst() },
        filter = { songs -> songs.filterNot(blocked) },
      )

    assertEquals(listOf("a"), page)
  }

  @Test
  fun endlessBlockedQueueStopsAtTheLimit() = runBlocking {
    var fetches = 0

    val page =
      nextAllowedPage(
        hasNextPage = { true },
        fetch = {
          fetches++
          listOf("x")
        },
        filter = { songs -> songs.filterNot(blocked) },
        maxPages = 3,
      )

    assertEquals(emptyList<String>(), page)
    assertEquals(3, fetches)
  }
}
