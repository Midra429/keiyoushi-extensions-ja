package eu.kanade.tachiyomi.extension.ja.bookwalkerjp

import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SeriesListTest {
    private val listUrl = "https://bookwalker.jp/series/12466/list/?order=title&detail=0&page=1"

    private fun card(uuid: String, title: String, buttons: String): Element = Jsoup.parse(
        """
        <div class="t-c-list-main-content"><div class="t-c-grid-shelf --list --pc">
            <div class="t-c-grid-shelf__item js-list-item"><article class="t-c-tile-card --single">
                <div class="t-c-tile-card__main">
                    <h3 class="t-o-heading-book-title --heading3">
                        <a href="https://bookwalker.jp/de$uuid/" class="t-o-heading-book-title__link --12" data-uuid="$uuid">$title</a>
                    </h3>
                </div>
                <div class="t-c-card-single-action"><div class="t-c-card-single-action__buttons">
                    $buttons
                    <div class="t-c-card-single-action__button --action"><a href="https://bookwalker.jp/cart/">見る</a></div>
                </div></div>
            </article></div>
        </div></div>
        """.trimIndent(),
        listUrl,
    ).selectFirst(SERIES_LIST_ITEM)!!

    @Test
    fun `a trial volume links to the trial reader`() {
        val uuid = "c5ff1afb-0d48-4903-b9d1-9957c2204b44"
        val item = card(
            uuid,
            "私の百合はお仕事です！: 1",
            """<div class="t-c-card-single-action__button --trial"><div class="t-c-read-trial-button">
                <a href="https://bookwalker.jp/de$uuid/?sample=1">試し読み</a>
            </div></div>""",
        )
        val chapter = item.toSeriesListChapter(hideLocked = false, hideFree = true)!!
        assertEquals("🔒 （試し読み） 私の百合はお仕事です！: 1", chapter.name)
        assertEquals(uuid, chapter.uuid)
        assertEquals("https://bookwalker.jp/de$uuid/?sample=1", chapter.viewerUrl)
        assertNull(item.toSeriesListChapter(hideLocked = true, hideFree = true))
    }

    @Test
    fun `a free volume follows the free chapter preference`() {
        val uuid = "147c82e1-ba73-4599-9227-f72d2c3b44cf"
        val item = card(
            uuid,
            "キングダム【期間限定無料】 1",
            """<div class="t-c-card-single-action__button --free"><div class="t-c-read-free-button">
                <a href="https://bookwalker.jp/de$uuid/?sample=2"><span class="t-c-read-free-button__text"><span>無料で</span>読む</span></a>
            </div></div>""",
        )
        assertNull(item.toSeriesListChapter(hideLocked = false, hideFree = true))
        val chapter = item.toSeriesListChapter(hideLocked = true, hideFree = false)!!
        assertEquals("キングダム【期間限定無料】 1", chapter.name)
        assertEquals("https://bookwalker.jp/de$uuid/?sample=2", chapter.viewerUrl)
    }

    @Test
    fun `a purchased volume uses the browser reader`() {
        val uuid = "c189c886-516a-4799-bd7c-b47eaae6fc78"
        val item = card(
            uuid,
            "キングダム 1",
            """<div class="t-c-card-single-action__button --read"><div class="t-c-read-button">
                <a href="bookwalker://reader/open">アプリで読む</a>
                <a href="https://viewer.bookwalker.jp/full-reader">ブラウザで読む</a>
            </div></div>""",
        )
        val chapter = item.toSeriesListChapter(hideLocked = true, hideFree = true)!!
        assertEquals("キングダム 1", chapter.name)
        assertEquals("https://viewer.bookwalker.jp/full-reader", chapter.viewerUrl)
    }

    @Test
    fun `a volume without a reader is locked and keeps its book url`() {
        val uuid = "c189c886-516a-4799-bd7c-b47eaae6fc78"
        val item = card(uuid, "キングダム 1", "")
        assertNull(item.toSeriesListChapter(hideLocked = true, hideFree = true))
        val chapter = item.toSeriesListChapter(hideLocked = false, hideFree = true)!!
        assertEquals("🔒 キングダム 1", chapter.name)
        assertEquals("https://bookwalker.jp/de$uuid/", chapter.viewerUrl)
    }
}
