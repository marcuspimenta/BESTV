package com.pimenta.bestv.workbrowse.domain

import com.pimenta.bestv.domain.model.PageDomainModel
import com.pimenta.bestv.domain.model.WorkDomainModel
import com.pimenta.bestv.workbrowse.domain.model.BrowseCategoryKey
import com.pimenta.bestv.workbrowse.domain.model.BrowseCategoryKey.FAVORITES_MOVIES
import com.pimenta.bestv.workbrowse.domain.model.BrowseCategoryKey.NOW_PLAYING_MOVIES
import com.pimenta.bestv.workbrowse.domain.model.BrowseCategoryKey.POPULAR_MOVIES
import com.pimenta.bestv.workbrowse.domain.model.BrowseCategoryKey.TOP_RATED_MOVIES
import com.pimenta.bestv.workbrowse.domain.model.BrowseCategoryKey.UP_COMING_MOVIES
import com.pimenta.bestv.workbrowse.domain.model.BrowseSectionDomainModel
import com.pimenta.bestv.workbrowse.domain.model.GenreDomainModel
import com.pimenta.bestv.workbrowse.domain.model.movieBrowseCategories
import com.pimenta.bestv.workbrowse.domain.repository.GenreRepository
import com.pimenta.bestv.workbrowse.domain.repository.MovieRepository

class GetBrowseDataUseCase(
    private val movieRepository: MovieRepository,
    private val genreRepository: GenreRepository,
) {
    suspend operator fun invoke(): List<BrowseSectionDomainModel> =
        loadBrowseSections(
            categories = movieBrowseCategories,
            getGenres = { genreRepository.getMovieGenres() },
            loadWorksByCategory = ::loadMoviesByCategory,
            loadWorksByGenre = ::loadMoviesByGenre,
        )

    private suspend fun loadMoviesByCategory(category: BrowseCategoryKey): PageDomainModel<WorkDomainModel> =
        when (category) {
            NOW_PLAYING_MOVIES -> movieRepository.getNowPlayingMovies(FIRST_PAGE)
            POPULAR_MOVIES -> movieRepository.getPopularMovies(FIRST_PAGE)
            TOP_RATED_MOVIES -> movieRepository.getTopRatedMovies(FIRST_PAGE)
            UP_COMING_MOVIES -> movieRepository.getUpComingMovies(FIRST_PAGE)
            FAVORITES_MOVIES -> error("Favorites are observed separately from the local database.")
            else -> error("Category $category is not a movie browse category.")
        }

    private suspend fun loadMoviesByGenre(genre: GenreDomainModel): PageDomainModel<WorkDomainModel> =
        movieRepository.getMoviesByGenre(genre.id, FIRST_PAGE)

    private companion object {
        const val FIRST_PAGE = 1
    }
}
