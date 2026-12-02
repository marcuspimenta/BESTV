/*
 * Copyright (C) 2018 Marcus Pimenta
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file except
 * in compliance with the License. You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software distributed under the License
 * is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express
 * or implied. See the License for the specific language governing permissions and limitations under
 * the License.
 */

package com.pimenta.bestv.castdetail.presentation.viewmodel

import app.cash.turbine.test
import com.pimenta.bestv.castdetail.domain.GetCastDetailsUseCase
import com.pimenta.bestv.castdetail.presentation.model.CastDetailsEffect
import com.pimenta.bestv.castdetail.presentation.model.CastDetailsEvent
import com.pimenta.bestv.castdetail.presentation.model.CastDetailsState
import com.pimenta.bestv.domain.model.ContentSource
import com.pimenta.bestv.domain.model.CastDomainModel
import com.pimenta.bestv.domain.model.WorkDomainModel
import com.pimenta.bestv.presentation.model.CastViewModel
import com.pimenta.bestv.presentation.model.WorkType
import com.pimenta.bestv.presentation.model.WorkViewModel
import com.pimenta.bestv.presentation.platform.Resource
import com.pimenta.bestv.presentation.route.WorkDetailsDestination
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.kotlin.doSuspendableAnswer
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private val CAST =
    CastViewModel(
        id = 1,
        name = "John Doe",
        character = "Hero",
        birthday = "1990-01-01",
        source = "tmdb",
        deathDay = "",
        biography = "An actor biography",
        thumbnailUrl = "https://example.com/photo.jpg",
    )

private val CAST_DETAILS =
    CastDomainModel(
        id = 1,
        name = "John Doe",
        character = "Hero",
        birthday = "1990-01-01",
        deathDay = null,
        biography = "An actor biography",
        profilePath = "/photo.jpg",
    )

private val MOVIE_LIST =
    listOf(
        WorkDomainModel(
            id = 1,
            title = "Movie 1",
            originalLanguage = "en",
            overview = "Movie 1 overview",
            source = ContentSource.TMDB,
            backdropPath = "/backdrop1.jpg",
            posterPath = "/poster1.jpg",
            originalTitle = "Movie 1",
            releaseDate = "2023-01-01",
            type = WorkDomainModel.Type.MOVIE,
            voteAverage = 7.5f,
        ),
        WorkDomainModel(
            id = 2,
            title = "Movie 2",
            originalLanguage = "en",
            overview = "Movie 2 overview",
            source = ContentSource.TMDB,
            backdropPath = "/backdrop2.jpg",
            posterPath = "/poster2.jpg",
            originalTitle = "Movie 2",
            releaseDate = "2023-02-01",
            type = WorkDomainModel.Type.MOVIE,
            voteAverage = 8.0f,
        ),
    )

private val TV_SHOW_LIST =
    listOf(
        WorkDomainModel(
            id = 3,
            title = "TV Show 1",
            originalLanguage = "en",
            overview = "TV Show 1 overview",
            source = ContentSource.TMDB,
            backdropPath = "/backdrop3.jpg",
            posterPath = "/poster3.jpg",
            originalTitle = "TV Show 1",
            releaseDate = "2023-03-01",
            type = WorkDomainModel.Type.TV_SHOW,
            voteAverage = 8.5f,
        ),
    )

/**
 * Unit tests for CastDetailsViewModel following MVI architecture with Coroutines
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
@OptIn(ExperimentalCoroutinesApi::class)
class CastDetailsViewModelTest {
    private val testDispatcher = StandardTestDispatcher()

    private val getCastDetailsUseCase: GetCastDetailsUseCase = mock()
    private val resource: Resource = mock()
    private lateinit var viewModel: CastDetailsViewModel

    private fun TestScope.startInitialContent() {
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { viewModel.state.collect { } }
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        whenever(resource.labelFor(ContentSource.TMDB)).thenReturn("tmdb")
        viewModel = CastDetailsViewModel(
            castId = CAST.id,
            getCastDetailsUseCase = getCastDetailsUseCase,
            resource = resource,
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state should be Loading`() {
        val initialState = viewModel.state.value
        assertTrue(initialState is CastDetailsState.Loading)
    }

    @Test
    fun `loadData should update state with loaded data`() =
        runTest(testDispatcher) {
            val result = Triple(CAST_DETAILS, MOVIE_LIST, TV_SHOW_LIST)

            whenever(getCastDetailsUseCase(CAST.id)).thenReturn(result)

            startInitialContent()
            advanceUntilIdle()

            val state = viewModel.state.value
            assertTrue(state is CastDetailsState.Loaded)
            val loadedState = state as CastDetailsState.Loaded
            assertEquals("John Doe", loadedState.cast.name)
            assertEquals(2, loadedState.movies.size)
            assertEquals(1, loadedState.tvShows.size)
        }

    @Test
    fun `loadData should transition from Loading to Loaded state`() =
        runTest(testDispatcher) {
            val result = Triple(CAST_DETAILS, emptyList<WorkDomainModel>(), emptyList<WorkDomainModel>())

            whenever(getCastDetailsUseCase(CAST.id)).thenReturn(result)

            viewModel.state.test {
                val initialState = awaitItem()
                assertTrue(initialState is CastDetailsState.Loading)

                startInitialContent()
                advanceUntilIdle()

                // Check state after loading completes
                val finalState = awaitItem()
                assertTrue(finalState is CastDetailsState.Loaded)
            }
        }

    @Test
    fun `loadData should propagate cancellation without displaying an error`() =
        runTest(testDispatcher) {
            whenever(getCastDetailsUseCase(CAST.id)).thenThrow(CancellationException())

            startInitialContent()
            advanceUntilIdle()

            assertTrue(viewModel.state.value is CastDetailsState.Loading)
        }

    @Test
    fun `loadData should handle error`() =
        runTest(testDispatcher) {
            val exception = RuntimeException("Network error")
            whenever(getCastDetailsUseCase(CAST.id)).thenThrow(exception)

            startInitialContent()
            advanceUntilIdle()

            val state = viewModel.state.value
            assertTrue(state is CastDetailsState.Error)
        }

    @Test
    fun `retryLoad should reload cast details after an error`() =
        runTest(testDispatcher) {
            val result = Triple(CAST_DETAILS, MOVIE_LIST, TV_SHOW_LIST)
            val retryResult = CompletableDeferred<Triple<CastDomainModel, List<WorkDomainModel>?, List<WorkDomainModel>?>>()
            var requestCount = 0
            whenever(getCastDetailsUseCase(CAST.id)).doSuspendableAnswer {
                if (requestCount++ == 0) throw RuntimeException("Network error")
                retryResult.await()
            }

            startInitialContent()
            advanceUntilIdle()
            assertTrue(viewModel.state.value is CastDetailsState.Error)

            viewModel.handleEvent(CastDetailsEvent.RetryLoad)
            advanceUntilIdle()
            assertTrue(viewModel.state.value is CastDetailsState.Error)

            retryResult.complete(result)
            advanceUntilIdle()

            assertTrue(viewModel.state.value is CastDetailsState.Loaded)
        }

    @Test
    fun `workClicked should emit OpenIntent effect with transition`() =
        runTest(testDispatcher) {
            val clickedWork = WorkViewModel(
                id = 2,
                originalLanguage = "en",
                overview = "A movie overview",
                source = "tmdb",
                backdropUrl = "https://example.com/backdrop.jpg",
                posterUrl = "https://example.com/poster.jpg",
                title = "Another Movie",
                originalTitle = "Another Movie",
                releaseDate = "2023-01-01",
                type = WorkType.MOVIE,
                voteAverage = 7.5f,
            )

            viewModel.effects.test {
                viewModel.handleEvent(CastDetailsEvent.WorkClicked(clickedWork))
                advanceUntilIdle()

                val effect = awaitItem()
                assertTrue(effect is CastDetailsEffect.Navigate)
                val actualDestination = (effect as CastDetailsEffect.Navigate).destination as WorkDetailsDestination
                assertEquals(clickedWork, actualDestination.work)
            }
        }

    @Test
    fun `loadData with only movies should update movies list`() =
        runTest(testDispatcher) {
            val result = Triple(CAST_DETAILS, MOVIE_LIST, null)

            whenever(getCastDetailsUseCase(CAST.id)).thenReturn(result)

            startInitialContent()
            advanceUntilIdle()

            val state = viewModel.state.value
            assertTrue(state is CastDetailsState.Loaded)
            val loadedState = state as CastDetailsState.Loaded
            assertEquals(2, loadedState.movies.size)
            assertTrue(loadedState.tvShows.isEmpty())
        }

    @Test
    fun `loadData with only tv shows should update tv shows list`() =
        runTest(testDispatcher) {
            val result = Triple(CAST_DETAILS, null, TV_SHOW_LIST)

            whenever(getCastDetailsUseCase(CAST.id)).thenReturn(result)

            startInitialContent()
            advanceUntilIdle()

            val state = viewModel.state.value
            assertTrue(state is CastDetailsState.Loaded)
            val loadedState = state as CastDetailsState.Loaded
            assertTrue(loadedState.movies.isEmpty())
            assertEquals(1, loadedState.tvShows.size)
        }
}
