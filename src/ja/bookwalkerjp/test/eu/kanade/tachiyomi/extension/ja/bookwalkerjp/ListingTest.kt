package eu.kanade.tachiyomi.extension.ja.bookwalkerjp

import keiyoushi.lib.coverbackground.withCoverBackground
import org.jsoup.Jsoup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ListingTest {
    private val baseUrl = "https://bookwalker.jp"
    private val cover = "https://rimg.bookwalker.jp/0362942/iaXKeRkK99ebC83k~4GhXA__.jpg"
    private val hashCover = "https://rimg.bookwalker.jp/03bd6a7ac07e4f83324e6b50895cfb2/iaXKeRkK99ebC83k~4GhXA__.jpg"
    private val placeholder = "https://yc.bookwalker.jp/bws/assets/img_loading_dummy-CAcfCgoO-6Gl.png"

    private fun generalCard(href: String, title: String, image: String) = """
        <div class="t-c-rows-shelf__item">
            <article class="t-c-general-card">
                <div class="t-c-general-card__bookcover"><div class="t-c-book-cover-general__thumbnail">
                    <a href="$href" class="t-o-thumbnail"><img class="t-o-thumbnail__img js-lazy-load" src="$placeholder" $image></a>
                </div></div>
                <div class="t-c-general-card__product">
                    <ul class="t-c-product-labels"><li class="t-o-genre-label --manga">マンガ</li></ul>
                    <h3 class="t-o-heading-book-title"><a href="$href" class="t-o-heading-book-title__link --medium" title="$title">$title</a></h3>
                </div>
            </article>
        </div>
    """.trimIndent()

    @Test
    fun `popular and latest URLs explicitly request detailed listings on every page`() {
        for (order in listOf("rank", "release")) {
            for (page in listOf(1, 2)) {
                assertEquals(
                    "$baseUrl/category/2/?order=$order&detail=1&page=$page",
                    categoryListingUrl(baseUrl, order, page).toString(),
                )
            }
        }
    }

    @Test
    fun `detailed listings keep series and book identities titles covers and order`() {
        val document = Jsoup.parse(
            """
            <div class="t-c-list-main-content"><div class="t-c-rows-shelf --list">
                ${generalCard("https://bookwalker.jp/series/116756/list/", "私の百合はお仕事です！", """data-lazy-src="$cover"""")}
                ${generalCard("https://bookwalker.jp/dedea61387-35a3-4d47-bcd4-aad8960fce0e/", "明治かりそめ夫婦は両片恋 1巻", """data-lazy-src="$hashCover"""")}
                ${generalCard("https://bookwalker.jp/series/629799/list/", "特装版 &amp; 通常版", """data-lazy-src="/images/book.jpg"""")}
            </div></div>
            <div class="t-c-list-main-pagination">
                <a href="/category/2/?order=rank&amp;page=2" class="t-c-list-main-pagination__button --next js-pager-pagination-page" data-action-label="pager_next"></a>
            </div>
            """.trimIndent(),
            baseUrl,
        )
        val before = document.outerHtml()
        val result = document.toMangasPage()

        assertEquals(listOf("116756", "dedea61387-35a3-4d47-bcd4-aad8960fce0e", "629799"), result.mangas.map { it.url })
        assertEquals(
            listOf("私の百合はお仕事です！", "明治かりそめ夫婦は両片恋 1巻", "特装版 & 通常版"),
            result.mangas.map { it.title },
        )
        assertEquals(
            listOf(cover, hashCover, "$baseUrl/images/book.jpg").map { it.withCoverBackground() },
            result.mangas.map { it.thumbnail_url },
        )
        assertTrue(result.hasNextPage)
        assertEquals(before, document.outerHtml())
    }

    @Test
    fun `related shelves outside the main list are ignored`() {
        val document = Jsoup.parse(
            """
            <div class="t-c-list-main-content">
                ${generalCard("https://bookwalker.jp/series/13002/list/", "ONE PIECE モノクロ版", """data-lazy-src="$cover"""")}
            </div>
            <div class="t-c-list-related-shelf">
                ${generalCard("https://bookwalker.jp/series/1/list/", "関連作品", """data-lazy-src="$cover"""")}
            </div>
            """.trimIndent(),
            baseUrl,
        )
        val result = document.toMangasPage()
        assertEquals(listOf("13002"), result.mangas.map { it.url })
        assertFalse(result.hasNextPage)
    }

    @Test
    fun `episode search listings keep the old tile layout`() {
        val document = Jsoup.parse(
            """
            <div class="o-tile-list">
                <div class="o-tile--series o-warensai-tile">
                    <div class="o-tile-book-img"><a class="a-thumb-img" href="https://bookwalker.jp/series/302283/">
                        <img class="lazy" src="https://c.bookwalker.jp/louis/sp/img/common/bg-now-loading-sp.png" data-original="https://c.bookwalker.jp/thumbnailImage_5010705.jpg">
                    </a></div>
                    <h2 class="o-tile-ttl"><a href="https://bookwalker.jp/series/302283/">【分冊版】フェアリーテイル・クロニクル</a></h2>
                </div>
            </div>
            <a href="./?word=x&amp;wa=1&amp;page=2" class="o-pager-box-btn " data-action-label="次のページへ"></a>
            """.trimIndent(),
            baseUrl,
        )
        val result = document.toMangasPage()
        val manga = result.mangas.single()
        assertEquals("302283", manga.url)
        assertEquals("【分冊版】フェアリーテイル・クロニクル", manga.title)
        assertEquals("https://c.bookwalker.jp/thumbnailImage_5010705.jpg".withCoverBackground(), manga.thumbnail_url)
        assertTrue(result.hasNextPage)
    }

    @Test
    fun `the last page has no next page`() {
        val document = Jsoup.parse(
            """
            <a href="./?order=title&amp;qser=12466" class="t-c-list-main-pagination__button --first" data-action-label="pager_first"></a>
            <a href="./?order=title&amp;qser=12466" class="t-c-list-main-pagination__button --prev" data-action-label="pager_prev"></a>
            <a class="o-pager-box-btn o-pager-box-btn_hidden" href="?page=3" data-action-label="次のページへ"></a>
            """.trimIndent(),
            baseUrl,
        )
        assertFalse(document.hasNextPage())
    }

    @Test
    fun `a missing thumbnail does not become an image request or the loading placeholder`() {
        for (image in listOf("", """<img class="t-o-thumbnail__img" src="$placeholder">""", """<img class="t-o-thumbnail__img" src="$placeholder" data-lazy-src="">""")) {
            val card = Jsoup.parse("""<article class="t-c-general-card">$image</article>""", baseUrl)
                .selectFirst(".t-c-general-card")!!
            assertNull(card.listingCoverUrl())
        }
    }
}
