package org.natuportal.natueve.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

internal val LocalNatuEveColors = staticCompositionLocalOf { LightNatuEveColors }

/** Material 3 の色の役割に当てはまらない、なちゅいべの色。 */
@Suppress("UnusedReceiverParameter")
val MaterialTheme.natuEveColors: NatuEveColors
    @Composable
    @ReadOnlyComposable
    get() = LocalNatuEveColors.current

@Composable
fun NatuEveTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalNatuEveColors provides if (darkTheme) DarkNatuEveColors else LightNatuEveColors,
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
            content = content,
        )
    }
}
