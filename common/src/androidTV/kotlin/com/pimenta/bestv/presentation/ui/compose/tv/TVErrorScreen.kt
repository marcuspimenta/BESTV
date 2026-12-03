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

package com.pimenta.bestv.presentation.ui.compose.tv

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.tv.material3.Button
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.pimenta.bestv.common.R
import com.pimenta.bestv.presentation.theme.BESTVTheme

@Composable
fun TVErrorScreen(
    onRetryClick: () -> Unit,
    modifier: Modifier = Modifier,
    retryButtonFocusRequester: FocusRequester? = null,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(BESTVTheme.scale.s240),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        // Error icon
        Image(
            painter = painterResource(R.drawable.movie),
            contentDescription = null,
            modifier = Modifier
                .size(BESTVTheme.scale.s600),
        )

        Spacer(
            modifier = Modifier
                .height(BESTVTheme.scale.s160),
        )

        // Error message
        Text(
            text = stringResource(R.string.error_fragment_message),
            style = MaterialTheme.typography.bodyLarge,
            color = BESTVTheme.colors.white,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .padding(horizontal = BESTVTheme.scale.s240),
        )

        Spacer(
            modifier = Modifier
                .height(BESTVTheme.scale.s240),
        )

        // Retry button
        Button(
            onClick = onRetryClick,
            modifier = retryButtonFocusRequester?.let { Modifier.focusRequester(it) } ?: Modifier,
        ) {
            Text(text = stringResource(R.string.error_fragment_button))
        }
    }
}

@Preview
@Composable
private fun TVErrorScreenPreview() {
    MaterialTheme {
        TVErrorScreen(
            onRetryClick = {},
        )
    }
}
