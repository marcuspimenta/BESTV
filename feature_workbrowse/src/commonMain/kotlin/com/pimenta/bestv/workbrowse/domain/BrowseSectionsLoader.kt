package com.pimenta.bestv.workbrowse.domain

import com.pimenta.bestv.domain.extension.asyncCatching
import com.pimenta.bestv.domain.model.PageDomainModel
import com.pimenta.bestv.domain.model.WorkDomainModel
import com.pimenta.bestv.workbrowse.domain.model.BrowseCategoryKey
import com.pimenta.bestv.workbrowse.domain.model.BrowseSectionDomainModel
import com.pimenta.bestv.workbrowse.domain.model.GenreDomainModel
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

internal suspend fun loadBrowseSections(
    categories: List<BrowseCategoryKey>,
    getGenres: suspend () -> List<GenreDomainModel>?,
    loadWorksByCategory: suspend (BrowseCategoryKey) -> PageDomainModel<WorkDomainModel>,
    loadWorksByGenre: suspend (GenreDomainModel) -> PageDomainModel<WorkDomainModel>,
): List<BrowseSectionDomainModel> = coroutineScope {
    val categorySections = asyncCatching {
        categories
            .map { category ->
                this@coroutineScope.asyncCatching { category to loadWorksByCategory(category) }
            }.awaitAll()
            .successfulValuesOrThrow()
            .map { (category, page) ->
                BrowseSectionDomainModel.TopContent(category, page.results.orEmpty())
            }
    }
    val genreSections = asyncCatching {
        getGenres()
            .orEmpty()
            .map { genre ->
                this@coroutineScope.asyncCatching { genre to loadWorksByGenre(genre) }
            }.awaitAll()
            .successfulValuesOrThrow()
            .map { (genre, page) ->
                BrowseSectionDomainModel.GenreContent(genre, page.results.orEmpty())
            }
    }

    val results = awaitAll(categorySections, genreSections)
    if (results.all { it.isFailure }) results.first().getOrThrow()

    results.flatMap { it.getOrNull().orEmpty() }
}

private fun <T> List<Result<T>>.successfulValuesOrThrow(): List<T> {
    if (isNotEmpty() && all { it.isFailure }) first().getOrThrow()
    return mapNotNull { it.getOrNull() }
}
