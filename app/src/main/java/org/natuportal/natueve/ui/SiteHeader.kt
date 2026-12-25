package org.natuportal.natueve.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.natuportal.natueve.R
import org.natuportal.natueve.ui.theme.NatuEveTextStyles
import org.natuportal.natueve.ui.theme.NatuEveTheme
import org.natuportal.natueve.ui.theme.natuEveColors

/**
 * 画面の上に固定するヘッダー（Web の SiteHeader に当たる）。
 * メニューは、開く先の画面がまだ無いので付けない。
 *
 * @param isCompact 幅 640dp 未満か。ロゴの大きさと、名前の並べ方が変わる（Web と同じ）。
 */
@Composable
internal fun SiteHeader(isCompact: Boolean, windowInsets: WindowInsets, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.natuEveColors
    Surface(modifier = modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surface) {
        Column {
            Row(
                modifier = Modifier
                    .windowInsetsPadding(windowInsets.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                    .heightIn(min = 56.dp)
                    .padding(horizontal = if (isCompact) 16.dp else 24.dp)
                    // ロゴ・名前・運営をひとまとめに読み上げる
                    .semantics(mergeDescendants = true) {},
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(R.drawable.web_logo),
                    contentDescription = null,
                    tint = colors.logo,
                    modifier = Modifier.size(if (isCompact) 40.dp else 48.dp),
                )
                SiteName(isCompact = isCompact)
            }
            HorizontalDivider(color = colors.headerBorder)
        }
    }
}

@Composable
private fun SiteName(isCompact: Boolean, modifier: Modifier = Modifier) {
    val name = @Composable {
        Text(
            text = stringResource(R.string.site_name),
            style = if (isCompact) NatuEveTextStyles.brandName else NatuEveTextStyles.brandNameWide,
            color = MaterialTheme.natuEveColors.brandName,
        )
    }
    val byline = @Composable {
        Text(
            text = stringResource(R.string.site_byline),
            style = NatuEveTextStyles.brandByline,
            color = MaterialTheme.natuEveColors.brandByline,
        )
    }
    if (isCompact) {
        Column(modifier = modifier) {
            name()
            byline()
        }
    } else {
        Row(
            modifier = modifier,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            name()
            byline()
        }
    }
}

@Preview
@Composable
private fun SiteHeaderPreview() {
    NatuEveTheme { SiteHeader(isCompact = true, windowInsets = WindowInsets()) }
}
