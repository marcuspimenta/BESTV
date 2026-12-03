package com.pimenta.bestv.workbrowse.domain

import com.pimenta.bestv.domain.model.ContentSource
import com.pimenta.bestv.domain.model.PageDomainModel
import com.pimenta.bestv.domain.model.WorkDomainModel
import com.pimenta.bestv.workbrowse.domain.model.BrowseCategoryKey
import com.pimenta.bestv.workbrowse.domain.model.BrowseSectionDomainModel
import com.pimenta.bestv.workbrowse.domain.model.GenreDomainModel
import com.pimenta.bestv.workbrowse.domain.model.movieBrowseCategories
import com.pimenta.bestv.workbrowse.domain.repository.GenreRepository
import com.pimenta.bestv.workbrowse.domain.repository.MovieRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

private val MOVIE_PAGE =
    PageDomainModel(
        page = 1,
        totalPages = 5,
        results =
        listOf(
            WorkDomainModel(
                id = 1,
                title = "Batman",
                originalTitle = "Batman",
                originalLanguage = "en",
                overview = "A superhero movie",
                source = ContentSource.TMDB,
                backdropPath = "/backdrop.jpg",
                posterPath = "/poster.jpg",
                releaseDate = "2023-01-01",
                type = WorkDomainModel.Type.MOVIE,
                voteAverage = 8.0f,
            ),
        ),
    )

private val EMPTY_PAGE = PageDomainModel<WorkDomainModel>(page = 1, totalPages = 0, results = emptyList())
private val MOVIE_GENRE = GenreDomainModel(id = 28, name = "Action", source = GenreDomainModel.Source.MOVIE)

class GetBrowseDataUseCaseTest {
    private val movieRepository: MovieRepository = mock()
    private val genreRepository: GenreRepository = mock()
    private val useCase = GetBrowseDataUseCase(movieRepository, genreRepository)

    @Test
    fun `loads first page of each movie category and movie genre`() = runTest {
        stubSuccessfulRequests()

        val sections = useCase()

        org.mockito.kotlin.verify(movieRepository).getNowPlayingMovies(FIRST_PAGE)
        org.mockito.kotlin.verify(movieRepository).getPopularMovies(FIRST_PAGE)
        org.mockito.kotlin.verify(movieRepository).getTopRatedMovies(FIRST_PAGE)
        org.mockito.kotlin.verify(movieRepository).getUpComingMovies(FIRST_PAGE)
        org.mockito.kotlin.verify(genreRepository).getMovieGenres()
        org.mockito.kotlin.verify(movieRepository).getMoviesByGenre(MOVIE_GENRE.id, FIRST_PAGE)
        assertEquals(
            movieBrowseCategories,
            sections.filterIsInstance<BrowseSectionDomainModel.TopContent>().map { it.category },
        )
        assertEquals(
            listOf(MOVIE_GENRE),
            sections.filterIsInstance<BrowseSectionDomainModel.GenreContent>().map { it.genre },
        )
    }

    @Test
    fun `partial movie category failure does not fail browse operation`() = runTest {
        stubSuccessfulRequests()
        whenever(movieRepository.getPopularMovies(FIRST_PAGE))
            .thenThrow(RuntimeException("Popular movies unavailable"))

        val sections = useCase()

        assertTrue(
            sections.any {
                it is BrowseSectionDomainModel.TopContent && it.category == BrowseCategoryKey.NOW_PLAYING_MOVIES
            },
        )
        assertTrue(
            sections.none {
                it is BrowseSectionDomainModel.TopContent && it.category == BrowseCategoryKey.POPULAR_MOVIES
            },
        )
    }

    @Test
    fun `all movie groups failing reports failure`() = runTest {
        stubCategoryFailures()
        whenever(genreRepository.getMovieGenres()).thenThrow(RuntimeException("Movie genres unavailable"))

        val error = runCatching { useCase() }.exceptionOrNull()

        assertTrue(error is RuntimeException)
    }

    @Test
    fun `successful empty movie responses count as a successful browse load`() = runTest {
        stubEmptyCategoryResponses()
        whenever(genreRepository.getMovieGenres()).thenReturn(emptyList())

        val sections = useCase()

        assertEquals(
            movieBrowseCategories,
            sections.filterIsInstance<BrowseSectionDomainModel.TopContent>().map { it.category },
        )
        assertTrue(sections.all { it.works.isEmpty() })
    }

    @Test
    fun `category cancellation propagates`() = runTest {
        stubSuccessfulRequests()
        whenever(movieRepository.getPopularMovies(FIRST_PAGE)).thenThrow(CancellationException())

        val error = runCatching { useCase() }.exceptionOrNull()

        assertTrue(error is CancellationException)
    }

    @Test
    fun `genre discovery cancellation propagates`() = runTest {
        stubSuccessfulRequests()
        whenever(genreRepository.getMovieGenres()).thenThrow(CancellationException())

        val error = runCatching { useCase() }.exceptionOrNull()

        assertTrue(error is CancellationException)
    }

    private suspend fun stubSuccessfulRequests() {
        whenever(movieRepository.getNowPlayingMovies(FIRST_PAGE)).thenReturn(MOVIE_PAGE)
        whenever(movieRepository.getPopularMovies(FIRST_PAGE)).thenReturn(MOVIE_PAGE)
        whenever(movieRepository.getTopRatedMovies(FIRST_PAGE)).thenReturn(MOVIE_PAGE)
        whenever(movieRepository.getUpComingMovies(FIRST_PAGE)).thenReturn(MOVIE_PAGE)
        whenever(genreRepository.getMovieGenres()).thenReturn(listOf(MOVIE_GENRE))
        whenever(movieRepository.getMoviesByGenre(MOVIE_GENRE.id, FIRST_PAGE)).thenReturn(MOVIE_PAGE)
    }

    private suspend fun stubCategoryFailures() {
        whenever(movieRepository.getNowPlayingMovies(FIRST_PAGE)).thenThrow(RuntimeException("Unavailable"))
        whenever(movieRepository.getPopularMovies(FIRST_PAGE)).thenThrow(RuntimeException("Unavailable"))
        whenever(movieRepository.getTopRatedMovies(FIRST_PAGE)).thenThrow(RuntimeException("Unavailable"))
        whenever(movieRepository.getUpComingMovies(FIRST_PAGE)).thenThrow(RuntimeException("Unavailable"))
    }

    private suspend fun stubEmptyCategoryResponses() {
        whenever(movieRepository.getNowPlayingMovies(FIRST_PAGE)).thenReturn(EMPTY_PAGE)
        whenever(movieRepository.getPopularMovies(FIRST_PAGE)).thenReturn(EMPTY_PAGE)
        whenever(movieRepository.getTopRatedMovies(FIRST_PAGE)).thenReturn(EMPTY_PAGE)
        whenever(movieRepository.getUpComingMovies(FIRST_PAGE)).thenReturn(EMPTY_PAGE)
    }

    private companion object {
        const val FIRST_PAGE = 1
    }
}
