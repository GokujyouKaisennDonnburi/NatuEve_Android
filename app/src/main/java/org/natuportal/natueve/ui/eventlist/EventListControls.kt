package org.natuportal.natueve.ui.eventlist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import org.natuportal.natueve.R
import org.natuportal.natueve.domain.event.ConditionFilterLabel
import org.natuportal.natueve.domain.event.EventSort
import org.natuportal.natueve.domain.region.RegionFilterLabel

// 一覧の上の検索欄と、地域・活動レポートあり・絞り込み・並び替えのボタン（Web の EventListControls に当たる）

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EventListControls(uiState: EventListUiState, actions: EventListActions, modifier: Modifier = Modifier) {
    val focusManager = LocalFocusManager.current
    val search = {
        focusManager.clearFocus()
        actions.onSearch()
    }
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 入力欄と検索ボタンは必ず隣り合わせる（Web と同じ）
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = uiState.searchText,
                onValueChange = actions::onSearchTextChange,
                modifier = Modifier.weight(1f),
                placeholder = { SingleLinePlaceholder(text = stringResource(R.string.event_list_search_placeholder)) },
                leadingIcon = { Icon(painter = painterResource(R.drawable.ic_search), contentDescription = null) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { search() }),
            )
            Button(onClick = search) { Text(text = stringResource(R.string.event_list_search)) }
        }
        // 地域・活動レポートあり・絞り込み・並び替え。文字が大きいときは折り返す
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = uiState.regionLabel != RegionFilterLabel.None,
                onClick = actions::onRegionFilterClick,
                label = { Text(text = uiState.regionLabel.text()) },
                trailingIcon = { DropdownIcon() },
            )
            FilterChip(
                selected = uiState.hasReport,
                onClick = actions::onHasReportToggle,
                label = { Text(text = stringResource(R.string.event_list_has_report)) },
                leadingIcon = if (uiState.hasReport) {
                    { Icon(painter = painterResource(R.drawable.ic_check), contentDescription = null) }
                } else {
                    null
                },
            )
            FilterChip(
                selected = uiState.conditionLabel != ConditionFilterLabel.None,
                onClick = actions::onConditionFilterClick,
                label = { Text(text = uiState.conditionLabel.text()) },
                trailingIcon = { DropdownIcon() },
            )
            SortButton(sort = uiState.sort, onSortChange = actions::onSortChange)
        }
    }
}

@Composable
private fun SortButton(sort: EventSort, onSortChange: (EventSort) -> Unit, modifier: Modifier = Modifier) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Box(modifier = modifier) {
        AssistChip(
            onClick = { expanded = true },
            label = { Text(text = stringResource(R.string.event_list_sort)) },
            leadingIcon = { Icon(painter = painterResource(R.drawable.ic_sort), contentDescription = null) },
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            EventSort.entries.forEach { option ->
                DropdownMenuItem(
                    text = { Text(text = option.text()) },
                    onClick = {
                        expanded = false
                        onSortChange(option)
                    },
                    leadingIcon = {
                        if (option == sort) {
                            Icon(painter = painterResource(R.drawable.ic_check), contentDescription = null)
                        } else {
                            Box(modifier = Modifier.size(24.dp))
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun DropdownIcon(modifier: Modifier = Modifier) {
    Icon(painter = painterResource(R.drawable.ic_expand_more), contentDescription = null, modifier = modifier)
}
