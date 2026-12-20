package org.natuportal.natueve.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import kotlinx.serialization.Serializable
import org.natuportal.natueve.BuildConfig
import org.natuportal.natueve.R
import org.natuportal.natueve.ui.theme.NatuEveTheme

@Serializable
private data object HomeKey : NavKey

@Composable
fun NatuEveApp() {
    val backStack = rememberNavBackStack(HomeKey)

    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        entryProvider = entryProvider {
            entry<HomeKey> {
                PlaceholderScreen(
                    appName = stringResource(R.string.app_name),
                    flavor = BuildConfig.FLAVOR,
                    buildType = BuildConfig.BUILD_TYPE,
                )
            }
        },
    )
}

@Composable
private fun PlaceholderScreen(
    appName: String,
    flavor: String,
    buildType: String,
    modifier: Modifier = Modifier,
) {
    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = appName,
                style = MaterialTheme.typography.headlineMedium,
            )
            Text(
                text = "$flavor / $buildType",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "起動確認用の仮画面です。",
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun PlaceholderScreenPreview() {
    NatuEveTheme {
        PlaceholderScreen(
            appName = "なちゅいべ stg",
            flavor = "stg",
            buildType = "debug",
        )
    }
}
