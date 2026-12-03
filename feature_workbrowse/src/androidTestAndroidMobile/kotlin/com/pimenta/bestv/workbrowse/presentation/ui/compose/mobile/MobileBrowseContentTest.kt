package com.pimenta.bestv.workbrowse.presentation.ui.compose.mobile

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.pimenta.bestv.common.R
import com.pimenta.bestv.presentation.theme.BESTVTheme
import com.pimenta.bestv.workbrowse.presentation.model.TvShowsLoadState
import com.pimenta.bestv.workbrowse.presentation.model.WorkBrowseState
import com.pimenta.bestv.workbrowse.presentation.model.WorkBrowseState.Section.Search
import com.pimenta.bestv.workbrowse.presentation.model.WorkBrowseState.Section.TvShows
import com.pimenta.bestv.workbrowse.presentation.model.WorkBrowseState.State.Loaded
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MobileBrowseContentTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun tvShowsErrorRetryInvokesTheSectionRetryCallback() {
        var retryCount = 0
        composeTestRule.setContent {
            BESTVTheme {
                MobileBrowseContent(
                    state = WorkBrowseState(
                        state = Loaded(
                            workSelected = null,
                            selectedSectionIndex = 1,
                            sections = listOf(
                                Search,
                                TvShows(emptyList(), TvShowsLoadState.Error),
                            ),
                        ),
                    ),
                    onWorkClick = {},
                    onRetry = {},
                    onRetryTvShows = { retryCount++ },
                    onSplashAnimationFinished = {},
                )
            }
        }

        val retryButton = InstrumentationRegistry.getInstrumentation().targetContext
            .getString(R.string.error_fragment_button)
        composeTestRule.onNodeWithText(retryButton).performClick()

        composeTestRule.runOnIdle { assertEquals(1, retryCount) }
    }
}
