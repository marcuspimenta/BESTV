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

package com.pimenta.bestv.workdetail.presentation.ui.compose

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRestorer
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import androidx.tv.material3.MaterialTheme
import com.pimenta.bestv.workdetail.presentation.ui.compose.tv.TVCastRow
import com.pimenta.bestv.workdetail.presentation.ui.compose.tv.TVReviewRow
import com.pimenta.bestv.workdetail.presentation.ui.compose.tv.TVVideoRow
import com.pimenta.bestv.workdetail.presentation.ui.compose.tv.TVWorkDetailsHeader
import com.pimenta.bestv.presentation.model.CastViewModel
import com.pimenta.bestv.presentation.model.WorkType
import com.pimenta.bestv.presentation.model.WorkViewModel
import com.pimenta.bestv.presentation.ui.compose.tv.TVBackgroundScreen
import com.pimenta.bestv.presentation.ui.compose.LazyContentTypes
import com.pimenta.bestv.presentation.ui.compose.tv.TVErrorBanner
import com.pimenta.bestv.presentation.ui.compose.tv.TVErrorScreen
import com.pimenta.bestv.presentation.ui.compose.tv.TVLoading
import com.pimenta.bestv.presentation.ui.compose.tv.TVWorksRow
import com.pimenta.bestv.workdetail.resources.Res
import com.pimenta.bestv.workdetail.presentation.model.ErrorType
import com.pimenta.bestv.workdetail.presentation.model.VideoViewModel
import com.pimenta.bestv.workdetail.presentation.model.WorkDetailsEffect.Navigate
import com.pimenta.bestv.workdetail.presentation.model.WorkDetailsEvent.ActionButtonClicked
import com.pimenta.bestv.workdetail.presentation.model.WorkDetailsEvent.CastClicked
import com.pimenta.bestv.workdetail.presentation.model.WorkDetailsEvent.ClearScrollIndex
import com.pimenta.bestv.workdetail.presentation.model.WorkDetailsEvent.DismissError
import com.pimenta.bestv.workdetail.presentation.model.WorkDetailsEvent.LoadMoreRecommendations
import com.pimenta.bestv.workdetail.presentation.model.WorkDetailsEvent.LoadMoreReviews
import com.pimenta.bestv.workdetail.presentation.model.WorkDetailsEvent.LoadMoreSimilar
import com.pimenta.bestv.workdetail.presentation.model.WorkDetailsEvent.RetryLoad
import com.pimenta.bestv.workdetail.presentation.model.WorkDetailsEvent.VideoClicked
import com.pimenta.bestv.workdetail.presentation.model.WorkDetailsEvent.WorkClicked
import com.pimenta.bestv.workdetail.presentation.model.WorkDetailsState
import com.pimenta.bestv.workdetail.presentation.model.WorkDetailsState.ActionButton
import com.pimenta.bestv.workdetail.presentation.model.WorkDetailsState.Content.Casts
import com.pimenta.bestv.workdetail.presentation.model.WorkDetailsState.Content.Header
import com.pimenta.bestv.workdetail.presentation.model.WorkDetailsState.Content.RecommendedWorks
import com.pimenta.bestv.workdetail.presentation.model.WorkDetailsState.Content.Reviews
import com.pimenta.bestv.workdetail.presentation.model.WorkDetailsState.Content.SimilarWorks
import com.pimenta.bestv.workdetail.presentation.model.WorkDetailsState.Content.Videos
import com.pimenta.bestv.workdetail.presentation.model.WorkDetailsState.State.Error
import com.pimenta.bestv.workdetail.presentation.model.WorkDetailsState.State.Loaded
import com.pimenta.bestv.workdetail.presentation.model.WorkDetailsState.State.Loading
import com.pimenta.bestv.workdetail.presentation.viewmodel.WorkDetailsViewModel
import kotlinx.coroutines.flow.collectLatest
import com.pimenta.bestv.workdetail.resources.recommended
import com.pimenta.bestv.workdetail.resources.similar

@Composable
fun WorkDetailsScreen(
    viewModel: WorkDetailsViewModel,
    navigate: (NavKey) -> Unit,
    openExternalUrl: (String) -> Unit,
    @Suppress("UNUSED_PARAMETER") onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.effects.collectLatest { effect ->
            when (effect) {
                is Navigate -> navigate(effect.destination)
                is com.pimenta.bestv.workdetail.presentation.model.WorkDetailsEffect.OpenExternalUrl -> {
                    openExternalUrl(effect.url)
                }
            }
        }
    }

    TVWorkDetailsContent(
        state = state,
        actionClicked = { viewModel.handleEvent(ActionButtonClicked(it)) },
        onVideoClick = { viewModel.handleEvent(VideoClicked(it)) },
        onCastClick = { viewModel.handleEvent(CastClicked(it)) },
        onWorkClick = { viewModel.handleEvent(WorkClicked(it)) },
        onLoadMoreReviews = { viewModel.handleEvent(LoadMoreReviews) },
        onLoadMoreRecommendations = { viewModel.handleEvent(LoadMoreRecommendations) },
        onLoadMoreSimilar = { viewModel.handleEvent(LoadMoreSimilar) },
        onRetryClicked = { viewModel.handleEvent(RetryLoad) },
        onDismissError = { viewModel.handleEvent(DismissError) },
        onClearScrollIndex = { viewModel.handleEvent(ClearScrollIndex) },
        modifier = modifier,
    )
}

@Composable
private fun TVWorkDetailsContent(
    state: WorkDetailsState,
    actionClicked: (ActionButton) -> Unit,
    onVideoClick: (VideoViewModel) -> Unit,
    onCastClick: (CastViewModel) -> Unit,
    onWorkClick: (WorkViewModel) -> Unit,
    onLoadMoreReviews: () -> Unit,
    onLoadMoreRecommendations: () -> Unit,
    onLoadMoreSimilar: () -> Unit,
    onRetryClicked: () -> Unit,
    onDismissError: () -> Unit,
    onClearScrollIndex: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.fillMaxSize(),
    ) {
        TVBackgroundScreen(
            backdropUrl = state.work.backdropUrl,
        )

        when (val currentState = state.state) {
            is Loading -> {
                TVLoading(
                    modifier = Modifier
                        .align(Alignment.Center),
                )
            }

            is Error -> {
                TVErrorScreen(
                    onRetryClick = onRetryClicked,
                    modifier = Modifier
                        .align(Alignment.Center),
                )
            }

            is Loaded -> {
                TVLoadedWorkDetails(
                    work = state.work,
                    loadedState = currentState,
                    actionClicked = actionClicked,
                    onVideoClick = onVideoClick,
                    onCastClick = onCastClick,
                    onWorkClick = onWorkClick,
                    onLoadMoreReviews = onLoadMoreReviews,
                    onLoadMoreRecommendations = onLoadMoreRecommendations,
                    onLoadMoreSimilar = onLoadMoreSimilar,
                    onDismissError = onDismissError,
                    onClearScrollIndex = onClearScrollIndex,
                    modifier = Modifier
                        .fillMaxSize(),
                )
            }
        }
    }
}

@Composable
internal fun TVLoadedWorkDetails(
    work: WorkViewModel,
    loadedState: Loaded,
    actionClicked: (ActionButton) -> Unit,
    onVideoClick: (VideoViewModel) -> Unit,
    onCastClick: (CastViewModel) -> Unit,
    onWorkClick: (WorkViewModel) -> Unit,
    onLoadMoreReviews: () -> Unit,
    onLoadMoreRecommendations: () -> Unit,
    onLoadMoreSimilar: () -> Unit,
    onDismissError: () -> Unit,
    onClearScrollIndex: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val contentKeys = loadedState.contents.map { it.id }
    val focusRequesters = remember(contentKeys) {
        loadedState.contents.map { FocusRequester() }
    }

    Box(
        modifier = modifier.fillMaxSize(),
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.focusRestorer(),
        ) {
            itemsIndexed(
                items = loadedState.contents,
                key = { _, content -> content.id },
                contentType = { _, content -> content.lazyContentType() },
            ) { index, content ->
                TVWorkDetailsRow(
                    content = content,
                    work = work,
                    focusRequester = focusRequesters[index],
                    actionClicked = actionClicked,
                    onVideoClick = onVideoClick,
                    onCastClick = onCastClick,
                    onWorkClick = onWorkClick,
                    onLoadMoreReviews = onLoadMoreReviews,
                    onLoadMoreRecommendations = onLoadMoreRecommendations,
                    onLoadMoreSimilar = onLoadMoreSimilar,
                )
            }
        }

        TVErrorBanner(
            errorMessage = loadedState.error?.message,
            onDismiss = onDismissError,
            modifier = Modifier
                .align(Alignment.BottomCenter),
        )

        LaunchedEffect(Unit) {
            withFrameNanos { }
            focusRequesters.getOrNull(0)?.requestFocus()
        }

        loadedState.indexOfContentToScroll?.let { targetIndex ->
            LaunchedEffect(targetIndex) {
                listState.animateScrollToItem(targetIndex)
                withFrameNanos { }
                focusRequesters.getOrNull(targetIndex)?.requestFocus()
                onClearScrollIndex()
            }
        }
    }
}

@Composable
private fun TVWorkDetailsRow(
    content: WorkDetailsState.Content,
    work: WorkViewModel,
    focusRequester: FocusRequester,
    actionClicked: (ActionButton) -> Unit,
    onVideoClick: (VideoViewModel) -> Unit,
    onCastClick: (CastViewModel) -> Unit,
    onWorkClick: (WorkViewModel) -> Unit,
    onLoadMoreReviews: () -> Unit,
    onLoadMoreRecommendations: () -> Unit,
    onLoadMoreSimilar: () -> Unit,
) {
    when (content) {
        is Header ->
            TVWorkDetailsHeader(
                work = work,
                header = content,
                actionClicked = actionClicked,
                initialFocusRequester = focusRequester,
            )

        is Casts ->
            TVCastRow(
                casts = content.casts,
                onCastClick = onCastClick,
                initialFocusRequester = focusRequester,
            )

        is RecommendedWorks ->
            TVWorksRow(
                title = stringResource(Res.string.recommended),
                works = content.recommended,
                onWorkClick = onWorkClick,
                isLoadingMore = content.page.isLoadingMore,
                onLoadMore = onLoadMoreRecommendations,
                initialFocusRequester = focusRequester,
            )

        is Reviews ->
            TVReviewRow(
                reviews = content.reviews,
                isLoadingMore = content.page.isLoadingMore,
                onLoadMore = onLoadMoreReviews,
                initialFocusRequester = focusRequester,
            )

        is SimilarWorks ->
            TVWorksRow(
                title = stringResource(Res.string.similar),
                works = content.similar,
                onWorkClick = onWorkClick,
                isLoadingMore = content.page.isLoadingMore,
                onLoadMore = onLoadMoreSimilar,
                initialFocusRequester = focusRequester,
            )

        is Videos ->
            TVVideoRow(
                videos = content.videos,
                onVideoClick = onVideoClick,
                initialFocusRequester = focusRequester,
            )
    }
}

private fun WorkDetailsState.Content.lazyContentType(): String = when (this) {
    is Header -> LazyContentTypes.HEADER
    is Casts -> LazyContentTypes.CASTS
    is RecommendedWorks -> LazyContentTypes.RECOMMENDED
    is Reviews -> LazyContentTypes.REVIEWS
    is SimilarWorks -> LazyContentTypes.SIMILAR
    is Videos -> LazyContentTypes.VIDEOS
}

@Preview
@Composable
private fun WorkDetailsScreenPreview() {
    MaterialTheme {
        TVWorkDetailsContent(
            state = WorkDetailsState(
                work = WorkViewModel(
                    id = 1,
                    overview = "Overview",
                    title = "The Dark Knight",
                    originalTitle = "The Dark Knight",
                    type = WorkType.MOVIE,
                    posterUrl = "",
                    source = "TMDB",
                    originalLanguage = "",
                    backdropUrl = "",
                    releaseDate = "",
                    voteAverage = 0f,
                    isFavorite = false,
                ),
                state = Loaded(
                    indexOfContentToScroll = null,
                    contents = emptyList(),
                    error = null,
                ),
                isBackdropReady = true,
            ),
            actionClicked = {},
            onVideoClick = {},
            onCastClick = {},
            onWorkClick = {},
            onLoadMoreReviews = {},
            onLoadMoreRecommendations = {},
            onLoadMoreSimilar = {},
            onRetryClicked = {},
            onDismissError = {},
            onClearScrollIndex = {},
        )
    }
}

@Preview
@Composable
private fun WorkDetailsScreenWithErrorPreview() {
    MaterialTheme {
        TVWorkDetailsContent(
            state = WorkDetailsState(
                work = WorkViewModel(
                    id = 1,
                    overview = "Overview",
                    title = "The Dark Knight",
                    originalTitle = "The Dark Knight",
                    type = WorkType.MOVIE,
                    posterUrl = "",
                    source = "TMDB",
                    originalLanguage = "",
                    backdropUrl = "",
                    releaseDate = "",
                    voteAverage = 0f,
                    isFavorite = false,
                ),
                state = Loaded(
                    indexOfContentToScroll = null,
                    contents = emptyList(),
                    error = ErrorType.FavoriteError,
                ),
                isBackdropReady = true,
            ),
            actionClicked = {},
            onVideoClick = {},
            onCastClick = {},
            onWorkClick = {},
            onLoadMoreReviews = {},
            onLoadMoreRecommendations = {},
            onLoadMoreSimilar = {},
            onRetryClicked = {},
            onDismissError = {},
            onClearScrollIndex = {},
        )
    }
}
