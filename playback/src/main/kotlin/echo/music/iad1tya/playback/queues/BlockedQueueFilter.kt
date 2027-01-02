package echo.music.iad1tya.playback.queues

/**
 * A saved queue with some songs taken out. Every saved position is an index into the old list, so
 * [currentIndex] and [shuffledIndices] are re-pointed at the new one.
 */
data class FilteredSavedQueue<T>(
  val items: List<T>,
  val currentIndex: Int,
  /** False when the saved current song was removed, so its saved position no longer applies. */
  val currentKept: Boolean,
  val shuffledIndices: List<Int>?,
)

fun <T> filterSavedQueue(
  items: List<T>,
  currentIndex: Int,
  shuffledIndices: List<Int>?,
  isRemoved: (T) -> Boolean,
): FilteredSavedQueue<T> {
  val kept = items.indices.filterNot { isRemoved(items[it]) }
  val newIndexOf = kept.withIndex().associate { (new, old) -> old to new }
  val currentKept = currentIndex in newIndexOf

  // A removed current song gives way to the next one that stays, in the order it would have played.
  val playOrder =
    shuffledIndices?.takeIf { it.size == items.size && currentIndex in it } ?: items.indices.toList()
  val from = playOrder.indexOf(currentIndex).coerceAtLeast(0)
  val successor =
    playOrder.drop(from).firstOrNull { it in newIndexOf }
      ?: playOrder.take(from).lastOrNull { it in newIndexOf }

  return FilteredSavedQueue(
    items = kept.map { items[it] },
    currentIndex = successor?.let { newIndexOf[it] } ?: 0,
    currentKept = currentKept,
    shuffledIndices = shuffledIndices?.mapNotNull { newIndexOf[it] },
  )
}

/** Fetches pages until one still has songs after [filter], or there is nothing more to fetch. */
suspend fun <T> nextAllowedPage(
  hasNextPage: () -> Boolean,
  fetch: suspend () -> List<T>,
  filter: (List<T>) -> List<T>,
  maxPages: Int = 50,
): List<T> {
  var fetched = 0
  while (fetched < maxPages && hasNextPage()) {
    val page = filter(fetch())
    if (page.isNotEmpty()) return page
    fetched++
  }
  return emptyList()
}
