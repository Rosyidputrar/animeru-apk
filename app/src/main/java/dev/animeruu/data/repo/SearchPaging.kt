package dev.animeruu.data.repo

import dev.animeruu.domain.Anime
import dev.animeruu.domain.Page

/**
 * Ambil halaman demi halaman sampai ada item yang lolos [keep] atau server menyatakan
 * tidak ada halaman berikutnya. `page`/`nextPage` yang dikembalikan menunjuk ke halaman
 * server terakhir yang benar-benar diambil, bukan halaman yang dilewati, supaya pemanggil
 * bisa melanjutkan dari halaman yang benar dan tidak menampilkan empty-state palsu.
 *
 * [maxPages] membatasi jumlah permintaan berurutan (jaring pengaman bila server selalu
 * mengembalikan halaman kosong). Bila batas tercapai dan masih ada halaman berikutnya,
 * hasil kosong tetap membawa `hasNext`/`nextPage` sehingga UI bisa meminta lagi.
 */
/**
 * Budget total halaman untuk satu pencarian (bukan per panggilan). Auto-load halaman
 * kosong berhenti setelah budget habis; UI menampilkan tombol "Muat lagi" agar pengguna
 * yang benar-benar ingin melanjutkan bisa meminta satu batch baru.
 */
internal const val AUTO_PAGE_BUDGET = 24

internal class PagingBudget(val maxPages: Int = AUTO_PAGE_BUDGET) {
    var used: Int = 0
        private set
    val left: Int get() = (maxPages - used).coerceAtLeast(0)
    val exhausted: Boolean get() = left == 0
    fun consume(pages: Int) { used += pages.coerceAtLeast(1) }
    fun reset() { used = 0 }
}

/** Lanjut otomatis hanya bila ada halaman baru, bukan halaman yang sama, dan budget tersisa. */
internal fun canAutoContinue(nextPage: Int?, currentPage: Int, budgetLeft: Int, allowAuto: Boolean = true): Boolean =
    allowAuto && nextPage != null && nextPage != currentPage && budgetLeft > 0

/**
 * `nextPage` aman: bukan halaman yang baru diambil, bukan halaman saat ini, dan belum pernah
 * sukses (mencegah loop server). Null berarti pagination berhenti.
 */
internal fun safeNextPage(rawNext: Int?, currentPage: Int, responsePage: Int, visited: Set<Int>): Int? =
    rawNext?.takeIf { it != responsePage && it != currentPage && it !in visited }

internal suspend fun accumulateFilteredPages(
    startPage: Int,
    maxPages: Int = 8,
    fetch: suspend (Int) -> Page<Anime>,
    keep: (Anime) -> Boolean,
): Page<Anime> {
    require(maxPages > 0) { "maxPages harus > 0" }
    var page = startPage
    var stale = false
    val out = LinkedHashMap<String, Anime>()
    var hasNext = false
    var nextPage: Int? = null
    var fetched = 0
    while (fetched < maxPages) {
        val r = fetch(page)
        stale = stale || r.stale
        r.items.forEach { if (keep(it)) out[it.id] = it }
        hasNext = r.hasNext
        nextPage = r.nextPage ?: if (hasNext) page + 1 else null
        fetched++
        if (out.isNotEmpty() || !hasNext) break
        val next = nextPage ?: break
        page = next
    }
    return Page(out.values.toList(), page, hasNext, nextPage, stale)
}
