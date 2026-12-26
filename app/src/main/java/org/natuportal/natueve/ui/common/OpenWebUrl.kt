package org.natuportal.natueve.ui.common

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.launch
import org.natuportal.natueve.R
import org.natuportal.natueve.domain.resolveSafeWebUrl

/**
 * URL をブラウザなど端末のアプリで開く関数を返す。
 * http / https 以外は開かない。開けるアプリが無いときは [snackbarHostState] で知らせる。
 */
@Composable
internal fun rememberWebUrlOpener(snackbarHostState: SnackbarHostState): (String) -> Unit {
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    val noAppText = stringResource(R.string.no_app_to_open)
    return remember(uriHandler, scope, snackbarHostState, noAppText) {
        { url ->
            val opened = resolveSafeWebUrl(url)?.let { safeUrl ->
                try {
                    uriHandler.openUri(safeUrl)
                    true
                } catch (_: IllegalArgumentException) {
                    // 開けるアプリが無い
                    false
                }
            }
            if (opened != true) scope.launch { snackbarHostState.showSnackbar(noAppText) }
        }
    }
}
