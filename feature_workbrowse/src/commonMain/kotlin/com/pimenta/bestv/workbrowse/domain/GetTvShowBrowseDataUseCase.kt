package com.pimenta.bestv.workbrowse.domain

import com.pimenta.bestv.domain.model.PageDomainModel
import com.pimenta.bestv.domain.model.WorkDomainModel
import com.pimenta.bestv.workbrowse.domain.model.BrowseCategoryKey
import com.pimenta.bestv.workbrowse.domain.model.BrowseCategoryKey.AIRING_TODAY_TV_SHOWS
import com.pimenta.bestv.workbrowse.domain.model.BrowseCategoryKey.ON_THE_AIR_TV_SHOWS
import com.pimenta.bestv.workbrowse.domain.model.BrowseCategoryKey.POPULAR_TV_SHOWS
import com.pimenta.bestv.workbrowse.domain.model.BrowseCategoryKey.TOP_RATED_TV_SHOWS
import com.pimenta.bestv.workbrowse.domain.model.BrowseSectionDomainModel
import com.pimenta.bestv.workbrowse.domain.model.GenreDomainModel
import com.pimenta.bestv.workbrowse.domain.model.tvShowBrowseCategories
import com.pimenta.bestv.workbrowse.domain.repository.GenreRepository
import com.pimenta.bestv.workbrowse.domain.repository.TvShowRepository

class GetTvShowBrowseDataUseCase(
    private val tvShowRepository: TvShowRepository,
    private val genreRepository: GenreRepository,
) {
    suspend operator fun invoke(): List<BrowseSectionDomainModel> =
        loadBrowseSections(
            categories = tvShowBrowseCategories,
            getGenres = { genreRepository.getTvShowGenres() },
            loadWorksByCategory = ::loadTvShowsByCategory,
            loadWorksByGenre = ::loadTvShowsByGenre,
        )

    private suspend fun loadTvShowsByCategory(category: BrowseCategoryKey): PageDomainModel<WorkDomainModel> =
        when (category) {
            AIRING_TODAY_TV_SHOWS -> tvShowRepository.getAiringTodayTvShows(FIRST_PAGE)
            ON_THE_AIR_TV_SHOWS -> tvShowRepository.getOnTheAirTvShows(FIRST_PAGE)
            POPULAR_TV_SHOWS -> tvShowRepository.getPopularTvShows(FIRST_PAGE)
            TOP_RATED_TV_SHOWS -> tvShowRepository.getTopRatedTvShows(FIRST_PAGE)
            else -> error("Category $category is not a TV browse category.")
        }

    private suspend fun loadTvShowsByGenre(genre: GenreDomainModel): PageDomainModel<WorkDomainModel> =
        tvShowRepository.getTvShowByGenre(genre.id, FIRST_PAGE)

    private companion object {
        const val FIRST_PAGE = 1
    }
}
