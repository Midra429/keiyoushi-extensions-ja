package eu.kanade.tachiyomi.extension.ja.bookwalkerjp

import eu.kanade.tachiyomi.source.model.MangasPage
import eu.kanade.tachiyomi.source.model.SManga
import keiyoushi.lib.coverbackground.withCoverBackground
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element

const val DOMAIN = "bookwalker.jp"

internal fun categoryListingUrl(baseUrl: String, order: String, page: Int): HttpUrl = "$baseUrl/category/2/".toHttpUrl().newBuilder()
    .addQueryParameter("order", order)
    .addQueryParameter("detail", "1")
    .addQueryParameter("page", page.toString())
    .build()

// Episode (wa=1) search results still use the old tile layout.
internal fun Document.toMangasPage(): MangasPage {
    val mangas = select(".t-c-list-main-content .t-c-general-card, .o-tile--series").map {
        val link = it.selectFirst("a.t-o-heading-book-title__link, .o-tile-ttl a")!!
        SManga.create().apply {
            title = link.text()
            thumbnail_url = it.listingCoverUrl()
            val href = link.absUrl("href").toHttpUrl().pathSegments
            url = if (href.first() == "series") href[1] else href[0]
        }
    }
    return MangasPage(mangas, hasNextPage())
}

internal fun Document.hasNextPage(): Boolean = selectFirst("a[data-action-label=pager_next], a[data-action-label=次のページへ]:not(.o-pager-box-btn_hidden)") != null

internal fun Element.listingCoverUrl(): String? {
    val img = selectFirst("img.t-o-thumbnail__img, .o-tile-book-img img") ?: return null
    val attr = listOf("data-lazy-src", "data-original").firstOrNull { img.attr(it).isNotEmpty() } ?: return null
    return img.absUrl(attr).takeIf(String::isNotEmpty).withCoverBackground()
}
