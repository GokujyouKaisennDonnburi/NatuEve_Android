package org.natuportal.natueve.ui.comingsoon

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.natuportal.natueve.R
import org.natuportal.natueve.ui.SiteHeader
import org.natuportal.natueve.ui.common.isCompactWidth
import org.natuportal.natueve.ui.theme.NatuEveTextStyles
import org.natuportal.natueve.ui.theme.NatuEveTheme
import org.natuportal.natueve.ui.theme.leafPatternBackground
import org.natuportal.natueve.ui.theme.natuEveColors

/** まだ無い画面の代わりに出す画面（Web の /coming-soon に当たる）。状態もルールも無いので ViewModel は持たない。 */
@Composable
fun ComingSoonScreen(modifier: Modifier = Modifier) {
    val windowInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)
    val insetsPadding = windowInsets.asPaddingValues()
    val windowSize = LocalWindowInfo.current.containerSize
    val density = LocalDensity.current
    val windowWidth = with(density) { windowSize.width.toDp() }
    // Web の 100vh に当たる、システムバーを除いた高さ
    val viewportHeight = with(density) { windowSize.height.toDp() } -
        insetsPadding.calculateTopPadding() - insetsPadding.calculateBottomPadding()
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = { SiteHeader(isCompact = isCompactWidth(windowWidth), windowInsets = windowInsets) },
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = windowInsets,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
                .leafPatternBackground()
                // 低い画面で文字を大きくしても、切れずに読めるようにする
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(windowInsets.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                .padding(start = 16.dp, top = 16.dp, end = 16.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = viewportHeight * CONTENT_HEIGHT_RATIO),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.coming_soon),
                    style = NatuEveTextStyles.comingSoon,
                    color = MaterialTheme.natuEveColors.comingSoon,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { heading() },
                )
            }
        }
    }
}

// Web の min-h-[60vh]
private const val CONTENT_HEIGHT_RATIO = 0.6f

@Preview
@Composable
private fun ComingSoonScreenPreview() {
    NatuEveTheme { ComingSoonScreen() }
}
