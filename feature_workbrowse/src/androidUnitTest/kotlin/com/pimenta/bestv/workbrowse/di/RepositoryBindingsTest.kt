package com.pimenta.bestv.workbrowse.di

import android.app.Application
import io.ktor.client.HttpClient
import com.pimenta.bestv.data.local.datasource.MovieLocalDataSource as SqlDelightMovieLocalDataSource
import com.pimenta.bestv.data.local.datasource.TvShowLocalDataSource as SqlDelightTvShowLocalDataSource
import com.pimenta.bestv.presentation.platform.Resource
import com.pimenta.bestv.workbrowse.data.repository.GenreRepository as GenreRepositoryImpl
import com.pimenta.bestv.workbrowse.data.repository.MovieRepository as MovieRepositoryImpl
import com.pimenta.bestv.workbrowse.data.repository.TvShowRepository as TvShowRepositoryImpl
import com.pimenta.bestv.workbrowse.domain.GetBrowseDataUseCase
import com.pimenta.bestv.workbrowse.domain.GetTvShowBrowseDataUseCase
import com.pimenta.bestv.workbrowse.domain.ObserveFavoritesUseCase
import com.pimenta.bestv.workbrowse.domain.repository.GenreRepository
import com.pimenta.bestv.workbrowse.domain.repository.MovieRepository
import com.pimenta.bestv.workbrowse.domain.repository.TvShowRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertTrue
import org.junit.Test
import org.koin.core.qualifier.named
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.mockito.kotlin.mock

class RepositoryBindingsTest {
    @Test
    fun `domain repository ports resolve to data implementations`() {
        val infrastructure =
            module {
                single<CoroutineDispatcher> { Dispatchers.IO }
                single { mock<HttpClient>() }
                single(named("tmdbFilterLanguage")) { "en-US" }
                single { Resource(mock<Application>()) }
                single { mock<SqlDelightMovieLocalDataSource>() }
                single { mock<SqlDelightTvShowLocalDataSource>() }
            }
        val application = koinApplication { modules(workBrowseModule, infrastructure) }

        assertTrue(application.koin.get<MovieRepository>() is MovieRepositoryImpl)
        assertTrue(application.koin.get<TvShowRepository>() is TvShowRepositoryImpl)
        assertTrue(application.koin.get<GenreRepository>() is GenreRepositoryImpl)
        application.koin.get<GetBrowseDataUseCase>()
        application.koin.get<GetTvShowBrowseDataUseCase>()
        application.koin.get<ObserveFavoritesUseCase>()

        application.close()
    }
}
