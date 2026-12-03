package com.pimenta.bestv.workbrowse.domain

import com.pimenta.bestv.domain.model.ContentSource
import com.pimenta.bestv.domain.model.PageDomainModel
import com.pimenta.bestv.domain.model.WorkDomainModel
import com.pimenta.bestv.workbrowse.domain.model.BrowseCategoryKey
import com.pimenta.bestv.workbrowse.domain.model.BrowseSectionDomainModel
import com.pimenta.bestv.workbrowse.domain.model.GenreDomainModel
import com.pimenta.bestv.workbrowse.domain.model.tvShowBrowseCategories
import com.pimenta.bestv.workbrowse.domain.repository.GenreRepository
import com.pimenta.bestv.workbrowse.domain.repository.TvShowRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

private val TV_SHOW_PAGE =
    PageDomainModel(
        page = 1,
        totalPages = 1,
        results =
        listOf(
            WorkDomainModel(
                id = 2,
                title = "Test show",
                originalTitle = "Test show",
                source = ContentSource.TMDB,
                type = WorkDomainModel.Type.TV_SHOW,
            ),
        ),
    )

private val EMPTY_PAGE = PageDomainModel<WorkDomainModel>(page = 1, totalPages = 0, results = emptyList())
private val TV_SHOW_GENRE =
    GenreDomainModel(
        id = 10759,
        name = "Action & Adventure",
        source = GenreDomainModel.Source.TV_SHOW,
    )

class GetTvShowBrowseDataUseCaseTest {
    private val tvShowRepository: TvShowRepository = mock()
    private val genreRepository: GenreRepository = mock()
    private val useCase = GetTvShowBrowseDataUseCase(tvShowRepository, genreRepository)

    @Test
    fun `loads first page of each tv category and tv genre`() = runTest {
        stubSuccessfulRequests()

        val sections = useCase()

        org.mockito.kotlin.verify(tvShowRepository).getAiringTodayTvShows(FIRST_PAGE)
        org.mockito.kotlin.verify(tvShowRepository).getOnTheAirTvShows(FIRST_PAGE)
        org.mockito.kotlin.verify(tvShowRepository).getTopRatedTvShows(FIRST_PAGE)
        org.mockito.kotlin.verify(tvShowRepository).getPopularTvShows(FIRST_PAGE)
        org.mockito.kotlin.verify(genreRepository).getTvShowGenres()
        org.mockito.kotlin.verify(tvShowRepository).getTvShowByGenre(TV_SHOW_GENRE.id, FIRST_PAGE)
        assertEquals(
            tvShowBrowseCategories,
            sections.filterIsInstance<BrowseSectionDomainModel.TopContent>().map { it.category },
        )
        assertEquals(
            listOf(TV_SHOW_GENRE),
            sections.filterIsInstance<BrowseSectionDomainModel.GenreContent>().map { it.genre },
        )
    }

    @Test
    fun `partial tv category failure does not fail browse operation`() = runTest {
        stubSuccessfulRequests()
        whenever(tvShowRepository.getPopularTvShows(FIRST_PAGE))
            .thenThrow(RuntimeException("Popular shows unavailable"))

        val sections = useCase()

        assertTrue(
            sections.any {
                it is BrowseSectionDomainModel.TopContent && it.category == BrowseCategoryKey.AIRING_TODAY_TV_SHOWS
            },
        )
        assertTrue(
            sections.none {
                it is BrowseSectionDomainModel.TopContent && it.category == BrowseCategoryKey.POPULAR_TV_SHOWS
            },
        )
    }

    @Test
    fun `all tv groups failing reports failure`() = runTest {
        stubCategoryFailures()
        whenever(genreRepository.getTvShowGenres()).thenThrow(RuntimeException("TV genres unavailable"))

        val error = runCatching { useCase() }.exceptionOrNull()

        assertTrue(error is RuntimeException)
    }

    @Test
    fun `successful empty tv responses count as a successful browse load`() = runTest {
        stubEmptyCategoryResponses()
        whenever(genreRepository.getTvShowGenres()).thenReturn(emptyList())

        val sections = useCase()

        assertEquals(
            tvShowBrowseCategories,
            sections.filterIsInstance<BrowseSectionDomainModel.TopContent>().map { it.category },
        )
        assertTrue(sections.all { it.works.isEmpty() })
    }

    @Test
    fun `category cancellation propagates`() = runTest {
        stubSuccessfulRequests()
        whenever(tvShowRepository.getPopularTvShows(FIRST_PAGE)).thenThrow(CancellationException())

        val error = runCatching { useCase() }.exceptionOrNull()

        assertTrue(error is CancellationException)
    }

    @Test
    fun `genre discovery cancellation propagates`() = runTest {
        stubSuccessfulRequests()
        whenever(genreRepository.getTvShowGenres()).thenThrow(CancellationException())

        val error = runCatching { useCase() }.exceptionOrNull()

        assertTrue(error is CancellationException)
    }

    private suspend fun stubSuccessfulRequests() {
        whenever(tvShowRepository.getAiringTodayTvShows(FIRST_PAGE)).thenReturn(TV_SHOW_PAGE)
        whenever(tvShowRepository.getOnTheAirTvShows(FIRST_PAGE)).thenReturn(TV_SHOW_PAGE)
        whenever(tvShowRepository.getTopRatedTvShows(FIRST_PAGE)).thenReturn(TV_SHOW_PAGE)
        whenever(tvShowRepository.getPopularTvShows(FIRST_PAGE)).thenReturn(TV_SHOW_PAGE)
        whenever(genreRepository.getTvShowGenres()).thenReturn(listOf(TV_SHOW_GENRE))
        whenever(tvShowRepository.getTvShowByGenre(TV_SHOW_GENRE.id, FIRST_PAGE)).thenReturn(TV_SHOW_PAGE)
    }

    private suspend fun stubCategoryFailures() {
        whenever(tvShowRepository.getAiringTodayTvShows(FIRST_PAGE)).thenThrow(RuntimeException("Unavailable"))
        whenever(tvShowRepository.getOnTheAirTvShows(FIRST_PAGE)).thenThrow(RuntimeException("Unavailable"))
        whenever(tvShowRepository.getTopRatedTvShows(FIRST_PAGE)).thenThrow(RuntimeException("Unavailable"))
        whenever(tvShowRepository.getPopularTvShows(FIRST_PAGE)).thenThrow(RuntimeException("Unavailable"))
    }

    private suspend fun stubEmptyCategoryResponses() {
        whenever(tvShowRepository.getAiringTodayTvShows(FIRST_PAGE)).thenReturn(EMPTY_PAGE)
        whenever(tvShowRepository.getOnTheAirTvShows(FIRST_PAGE)).thenReturn(EMPTY_PAGE)
        whenever(tvShowRepository.getTopRatedTvShows(FIRST_PAGE)).thenReturn(EMPTY_PAGE)
        whenever(tvShowRepository.getPopularTvShows(FIRST_PAGE)).thenReturn(EMPTY_PAGE)
    }

    private companion object {
        const val FIRST_PAGE = 1
    }
}
