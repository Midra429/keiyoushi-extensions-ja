package eu.kanade.tachiyomi.extension.ja.bookwalkerjp

import eu.kanade.tachiyomi.source.model.SChapter
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element

internal class BookChapter(
    val name: String,
    val uuid: String,
    val viewerUrl: String,
) {
    fun toSChapter() = SChapter.create().apply {
        name = this@BookChapter.name
        url = uuid
        memo = buildJsonObject { put("viewerUrl", viewerUrl) }
    }
}

internal fun Document.toStandaloneChapter(details: DetailsResponse, hideLocked: Boolean, hideFree: Boolean): BookChapter? {
    val main = selectFirst("#js-read-check")!!
    val purchasedButton = main.browserReaderLink()
    val freeButton = main.selectFirst(".t-c-read-free-button a")
    val readButton = purchasedButton ?: freeButton
    val trialButton = main.selectFirst(".t-c-read-trial-button a")
    if (hideFree && shouldHideFreeChapter(purchasedButton != null, freeButton != null, details.mangaTitle)) return null
    val prefix = when {
        readButton != null -> ""
        trialButton != null -> "🔒 （試し読み） "
        else -> "🔒 "
    }
    if (hideLocked && prefix.isNotEmpty()) return null
    return BookChapter(
        name = prefix + details.mangaTitle,
        uuid = details.uuid,
        viewerUrl = (readButton ?: trialButton)?.absUrl("href") ?: location(),
    )
}

internal const val SERIES_LIST_ITEM = ".t-c-list-main-content .t-c-tile-card"

internal fun Element.seriesListBookLink(): Element = selectFirst("a.t-o-heading-book-title__link")!!

internal fun Element.toSeriesListChapter(hideLocked: Boolean, hideFree: Boolean): BookChapter? {
    val purchasedButton = browserReaderLink()
    val freeButton = selectFirst(".t-c-read-free-button a")
    val readButton = purchasedButton ?: freeButton
    val trialButton = selectFirst(".t-c-read-trial-button a")
    val link = seriesListBookLink()
    if (hideFree && shouldHideFreeChapter(purchasedButton != null, freeButton != null, link.text())) return null
    val prefix = when {
        readButton != null -> ""
        trialButton != null -> "🔒 （試し読み） "
        else -> "🔒 "
    }
    if (hideLocked && prefix.isNotEmpty()) return null
    return BookChapter(
        name = prefix + link.text(),
        uuid = link.attr("data-uuid"),
        viewerUrl = (readButton ?: trialButton)?.absUrl("href") ?: link.absUrl("href"),
    )
}

private fun Element.browserReaderLink(): Element? {
    val links = select(".t-c-read-button a[href]").filter { it.absUrl("href").toHttpUrlOrNull() != null }
    return links.firstOrNull { it.text().contains("ブラウザ") } ?: links.firstOrNull()
}
