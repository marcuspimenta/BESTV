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

package com.pimenta.bestv.workbrowse.presentation.viewmodel

import com.pimenta.bestv.domain.model.WorkDomainModel
import com.pimenta.bestv.presentation.model.WorkType
import com.pimenta.bestv.presentation.model.WorkViewModel
import com.pimenta.bestv.presentation.platform.ContentSourceLabelProvider
import com.pimenta.bestv.workbrowse.domain.model.BrowseSectionDomainModel
import com.pimenta.bestv.workbrowse.presentation.mapper.toViewModels
import com.pimenta.bestv.workbrowse.presentation.model.ContentSection
import com.pimenta.bestv.workbrowse.presentation.model.TopWorkTypeViewModel
import com.pimenta.bestv.workbrowse.presentation.model.WorkBrowseState
import com.pimenta.bestv.workbrowse.presentation.model.WorkBrowseState.Section.Favorites
import com.pimenta.bestv.workbrowse.presentation.model.WorkBrowseState.Section.Movies
import com.pimenta.bestv.workbrowse.presentation.model.WorkBrowseState.Section.Search
import com.pimenta.bestv.workbrowse.presentation.model.WorkBrowseState.Section.TvShows
import com.pimenta.bestv.workbrowse.presentation.model.WorkBrowseState.State.Loaded
import com.pimenta.bestv.workbrowse.presentation.model.TvShowsLoadState

internal fun WorkBrowseState.withBrowseSections(
    movieDetails: List<BrowseSectionDomainModel>,
    favorites: List<WorkViewModel>,
    resource: ContentSourceLabelProvider,
): WorkBrowseState {
    val favoriteIds = favorites.mapTo(mutableSetOf()) { it.type to it.id }
    val movieSections = movieDetails.withFavoriteFlags(favoriteIds).toViewModels(resource)
    val favoriteSections = favorites.toFavoriteSections()
    val previous = state as? Loaded
    val previousTvShows = previous?.sections?.filterIsInstance<TvShows>()?.firstOrNull()
    val tvShows = previousTvShows ?: TvShows(emptyList(), TvShowsLoadState.NotLoaded)
    val sections = buildList {
        add(Search)
        if (movieSections.isNotEmpty()) add(Movies(movieSections))
        add(tvShows)
        if (favoriteSections.isNotEmpty()) add(Favorites(favoriteSections))
    }
    val previousSelection = previous?.sections?.getOrNull(previous.selectedSectionIndex)
    val selectedSectionIndex = when (previousSelection) {
        is Movies -> sections.indexOfFirst { it is Movies }
        is TvShows -> sections.indexOfFirst { it is TvShows }
        is Favorites -> sections.indexOfFirst { it is Favorites }
        Search -> sections.indexOfFirst { it is Search }
        null -> -1
    }.takeIf { it >= 0 } ?: sections.indexOfFirst { it is Movies }.takeIf { it >= 0 } ?: 0
    return copy(
        state = Loaded(
            workSelected = previous?.workSelected,
            selectedSectionIndex = selectedSectionIndex,
            sections = sections,
        ),
    )
}

internal fun WorkBrowseState.withTvShowSections(
    details: List<BrowseSectionDomainModel>,
    resource: ContentSourceLabelProvider,
): WorkBrowseState {
    val favoriteIds = latestFavorites.mapTo(mutableSetOf()) { it.type to it.id }
    val tvShowSections = details.withFavoriteFlags(favoriteIds).toViewModels(resource)
    val loaded = state as? Loaded ?: return this
    return copy(
        state = loaded.copy(
            sections = loaded.sections.map { section ->
                if (section is TvShows) section.copy(content = tvShowSections, loadState = TvShowsLoadState.Loaded)
                else section
            },
        ),
    )
}

internal fun WorkBrowseState.withTvShowsLoadState(loadState: TvShowsLoadState): WorkBrowseState {
    val loaded = state as? Loaded ?: return this
    return copy(
        state = loaded.copy(
            sections = loaded.sections.map { section ->
                if (section is TvShows) section.copy(loadState = loadState) else section
            },
        ),
    )
}

internal fun WorkBrowseState.withFavorites(favorites: List<WorkViewModel>): WorkBrowseState {
    val favoriteIds = favorites.mapTo(mutableSetOf()) { it.type to it.id }
    val favoriteSections = favorites.toFavoriteSections()
    val loaded = state as? Loaded
    val updatedState = loaded?.let { current ->
        val sections = current.sections.mapNotNull { section ->
            when (section) {
                is Movies -> section.copy(content = section.content.withFavoriteFlagsInPresentation(favoriteIds))
                is TvShows -> section.copy(content = section.content.withFavoriteFlagsInPresentation(favoriteIds))
                is Favorites -> null
                Search -> Search
            }
        } + listOfNotNull(Favorites(favoriteSections).takeIf { favoriteSections.isNotEmpty() })
        current.copy(
            selectedSectionIndex = current.selectedSectionIndex.coerceAtMost(sections.lastIndex),
            sections = sections,
        )
    } ?: state
    return copy(latestFavorites = favorites, state = updatedState)
}

private fun List<WorkViewModel>.toFavoriteSections(): List<ContentSection> {
    if (isEmpty()) return emptyList()
    return listOf(
        ContentSection.TopContent(
            type = TopWorkTypeViewModel.FAVORITES_MOVIES,
            works = map { it.copy(isFavorite = true) },
        ),
    )
}

private fun List<BrowseSectionDomainModel>.withFavoriteFlags(
    favoriteIds: Set<Pair<WorkType, Int>>,
) = map { section ->
    when (section) {
        is BrowseSectionDomainModel.TopContent -> section.copy(works = section.works.withFavoriteStatus(favoriteIds))
        is BrowseSectionDomainModel.GenreContent -> section.copy(works = section.works.withFavoriteStatus(favoriteIds))
    }
}

private fun List<WorkDomainModel>.withFavoriteStatus(
    favoriteIds: Set<Pair<WorkType, Int>>,
) = map { work ->
    work.copy(isFavorite = (work.type.toWorkType() to work.id) in favoriteIds)
}

private fun List<ContentSection>.withFavoriteFlagsInPresentation(
    favoriteIds: Set<Pair<WorkType, Int>>,
) = map { section ->
    when (section) {
        is ContentSection.TopContent -> section.copy(works = section.works.withFavoriteWorkFlags(favoriteIds))
        is ContentSection.Genre -> section.copy(works = section.works.withFavoriteWorkFlags(favoriteIds))
    }
}

private fun List<WorkViewModel>.withFavoriteWorkFlags(
    favoriteIds: Set<Pair<WorkType, Int>>,
) = map { work ->
    work.copy(isFavorite = (work.type to work.id) in favoriteIds)
}

private fun WorkDomainModel.Type.toWorkType() =
    when (this) {
        WorkDomainModel.Type.MOVIE -> WorkType.MOVIE
        WorkDomainModel.Type.TV_SHOW -> WorkType.TV_SHOW
    }
