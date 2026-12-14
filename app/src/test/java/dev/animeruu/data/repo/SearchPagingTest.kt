package dev.animeruu.data.repo

import dev.animeruu.domain.Anime
import dev.animeruu.domain.Page
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchPagingTest {

    private fun anime(id: String, vararg genres: String) = Anime(id = id, title = id, genres = genres.toList())

    private fun page(items: List<Anime>, p: Int, hasNext: Boolean) =
        Page(items, p, hasNext, if (hasNext) p + 1 else null)

    @Test fun skipsEmptyFilteredPagesAndKeepsNextPageCorrect() = runTest {
        var fetched = 0
        val result = accumulateFilteredPages(
            startPage = 0,
            fetch = { p ->
                fetched++
                when (p) {
                    0 -> page(listOf(anime("a", "Drama")), 0, hasNext = true)
                    1 -> page(listOf(anime("b", "Action"), anime("c", "Action")), 1, hasNext = true)
                    else -> page(emptyList(), 2, hasNext = false)
                }
            },
            keep = { it.genres.any { g -> g.equals("Action", ignoreCase = true) } },
        )

        assertEquals(listOf("b", "c"), result.items.map { it.id })
        assertEquals(2, fetched)              // berhenti begitu ada hasil
        assertEquals(1, result.page)          // halaman tempat hasil ditemukan
        assertTrue(result.hasNext)
        assertEquals(2, result.nextPage)
    }

    @Test fun returnsEmptyOnlyAfterLastPage() = runTest {
        var fetched = 0
        val result = accumulateFilteredPages(
            startPage = 0,
            fetch = { p ->
                fetched++
                page(listOf(anime("x$p", "Comedy")), p, hasNext = p < 2)
            },
            keep = { it.genres.contains("Action") },
        )

        assertEquals(0, result.items.size)
        assertEquals(3, fetched)
        assertFalse(result.hasNext)
        assertNull(result.nextPage)
        assertEquals(2, result.page)
    }

    @Test fun maxPagesGuardKeepsHasNextSoUiCanContinue() = runTest {
        var fetched = 0
        val result = accumulateFilteredPages(
            startPage = 0,
            maxPages = 2,
            fetch = { p ->
                fetched++
                page(listOf(anime("x$p", "Comedy")), p, hasNext = true)
            },
            keep = { false },
        )

        assertEquals(2, fetched)
        assertEquals(0, result.items.size)
        assertTrue(result.hasNext)
        assertEquals(2, result.nextPage)
    }

    @Test fun budgetStopsChainAcrossCallsAndCanBeReset() {
        val budget = PagingBudget(maxPages = 3)
        budget.consume(2)
        assertFalse(budget.exhausted)
        assertEquals(1, budget.left)
        budget.consume(1)
        assertTrue(budget.exhausted)
        assertEquals(0, budget.left)
        budget.reset()
        assertFalse(budget.exhausted)
        assertEquals(3, budget.left)
    }

    @Test fun autoContinueStopsAtSamePageOrExhaustedBudget() {
        assertTrue(canAutoContinue(nextPage = 2, currentPage = 1, budgetLeft = 5))
        assertFalse(canAutoContinue(nextPage = 1, currentPage = 1, budgetLeft = 5))
        assertFalse(canAutoContinue(nextPage = 2, currentPage = 1, budgetLeft = 0))
        assertFalse(canAutoContinue(nextPage = null, currentPage = 1, budgetLeft = 5))
        // Batch manual tidak boleh auto-chain.
        assertFalse(canAutoContinue(nextPage = 2, currentPage = 1, budgetLeft = 5, allowAuto = false))
    }

    @Test fun safeNextPageRejectsVisitedAndCyclePages() {
        val visited = setOf(1, 2)
        assertEquals(3, safeNextPage(3, currentPage = 2, responsePage = 2, visited = visited))
        assertEquals(null, safeNextPage(2, currentPage = 2, responsePage = 2, visited = visited))
        assertEquals(null, safeNextPage(1, currentPage = 2, responsePage = 2, visited = visited))
        assertEquals(null, safeNextPage(null, currentPage = 2, responsePage = 2, visited = visited))
    }
}
