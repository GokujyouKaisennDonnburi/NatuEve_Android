package org.natuportal.natueve.ui.eventlist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.selection.triStateToggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.natuportal.natueve.R
import org.natuportal.natueve.domain.event.EventStatusFilter
import org.natuportal.natueve.domain.event.Tag
import org.natuportal.natueve.domain.region.RegionNodeStatus

/** 地域を選ぶシート（Web の RegionFilterModal に当たる）。地方→都道府県→市区町村のツリーで選ぶ。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegionFilterSheet(state: RegionSheetUiState, actions: EventListActions, modifier: Modifier = Modifier) {
    ModalBottomSheet(
        onDismissRequest = actions::onRegionSheetDismiss,
        sheetState = rememberFullSheetState(),
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        FilterSheetContent(
            title = stringResource(R.string.event_list_region),
            onClear = actions::onRegionClear,
            onApply = actions::onRegionApply,
        ) {
            LazyColumn(modifier = Modifier.weight(1f, fill = false)) {
                items(
                    items = state.rows,
                    key = { row -> "${row.kind}:${row.prefectureName.orEmpty()}:${row.name}" },
                ) { row ->
                    RegionRow(row = row, actions = actions)
                }
            }
        }
    }
}

@Composable
private fun RegionRow(row: RegionRowUiModel, actions: EventListActions, modifier: Modifier = Modifier) {
    val depth = row.kind.ordinal
    val toggle = {
        when (row.kind) {
            RegionRowKind.REGION -> actions.onRegionToggle(row.name)
            RegionRowKind.PREFECTURE -> actions.onPrefectureToggle(row.name)
            RegionRowKind.CITY -> actions.onCityToggle(row.prefectureName.orEmpty(), row.name)
        }
    }
    // 北海道は地方と都道府県が同じ名前なので、地方の行は「（地方）」を付けて読み上げる（Web と同じ）
    val accessibleName = if (row.kind == RegionRowKind.REGION) {
        stringResource(R.string.filter_region_area, row.name)
    } else {
        row.name
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(start = 8.dp + 24.dp * depth, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .triStateToggleable(state = row.status.toToggleableState(), role = Role.Checkbox, onClick = toggle)
                .semantics { contentDescription = accessibleName },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TriStateCheckbox(state = row.status.toToggleableState(), onClick = null)
            Text(
                text = row.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (row.kind == RegionRowKind.REGION) FontWeight.Bold else FontWeight.Normal,
                modifier = Modifier.padding(start = 12.dp),
            )
        }
        if (row.kind != RegionRowKind.CITY) {
            val onExpand = {
                if (row.kind == RegionRowKind.REGION) {
                    actions.onRegionExpandToggle(row.name)
                } else {
                    actions.onPrefectureExpandToggle(row.name)
                }
            }
            IconButton(onClick = onExpand) {
                Icon(
                    painter = painterResource(
                        if (row.isExpanded) R.drawable.ic_expand_less else R.drawable.ic_expand_more,
                    ),
                    contentDescription = stringResource(
                        if (row.isExpanded) R.string.filter_region_collapse else R.string.filter_region_expand,
                        accessibleName,
                    ),
                )
            }
        }
    }
}

private fun RegionNodeStatus.toToggleableState(): ToggleableState = when (this) {
    RegionNodeStatus.CHECKED -> ToggleableState.On
    RegionNodeStatus.INDETERMINATE -> ToggleableState.Indeterminate
    RegionNodeStatus.UNCHECKED -> ToggleableState.Off
}

/** 「絞り込み」シート（Web の FilterModal に当たる）。タグと開催状況を選ぶ。 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ConditionFilterSheet(state: ConditionSheetUiState, actions: EventListActions, modifier: Modifier = Modifier) {
    ModalBottomSheet(
        onDismissRequest = actions::onConditionSheetDismiss,
        sheetState = rememberFullSheetState(),
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        FilterSheetContent(
            title = stringResource(R.string.event_list_condition),
            onClear = actions::onConditionClear,
            onApply = actions::onConditionApply,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SectionTitle(text = stringResource(R.string.filter_tags))
                TagFilterSection(state = state, actions = actions)
                SectionTitle(text = stringResource(R.string.filter_status), modifier = Modifier.padding(top = 8.dp))
                StatusFilterSection(statuses = state.draft.statuses, onStatusToggle = actions::onStatusToggle)
            }
        }
    }
}

// タグ: 検索欄と候補、選んだタグ、よく使うタグ（Web の TagFilter に当たる）
@Composable
private fun TagFilterSection(state: ConditionSheetUiState, actions: EventListActions, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!state.hasTags) {
            Text(
                text = stringResource(R.string.filter_tags_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@Column
        }
        OutlinedTextField(
            value = state.tagQuery,
            onValueChange = actions::onTagQueryChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { SingleLinePlaceholder(text = stringResource(R.string.filter_tags_search_placeholder)) },
            leadingIcon = { Icon(painter = painterResource(R.drawable.ic_search), contentDescription = null) },
            singleLine = true,
        )
        if (state.tagQuery.isNotBlank()) {
            if (state.tagSuggestions.isEmpty()) {
                Text(
                    text = stringResource(R.string.filter_tags_no_match),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                TagChips(tags = state.tagSuggestions, selectedIds = state.draft.tagIds, onToggle = actions::onTagToggle)
            }
        }
        TagChips(tags = state.otherSelectedTags, selectedIds = state.draft.tagIds, onToggle = actions::onTagToggle)
        if (state.frequentTags.isNotEmpty()) {
            Text(
                text = stringResource(R.string.filter_tags_frequent),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TagChips(tags = state.frequentTags, selectedIds = state.draft.tagIds, onToggle = actions::onTagToggle)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TagChips(
    tags: List<Tag>,
    selectedIds: Set<String>,
    onToggle: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (tags.isEmpty()) return
    FlowRow(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        tags.forEach { tag ->
            FilterChip(
                selected = tag.id in selectedIds,
                onClick = { onToggle(tag.id) },
                label = { Text(text = tag.name) },
            )
        }
    }
}

@Composable
private fun StatusFilterSection(
    statuses: Set<EventStatusFilter>,
    onStatusToggle: (EventStatusFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        EventStatusFilter.entries.forEach { status ->
            val checked = status in statuses
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .toggleable(
                        value = checked,
                        role = Role.Checkbox,
                        onValueChange = { onStatusToggle(status) },
                    ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(checked = checked, onCheckedChange = null)
                Text(
                    text = status.text(),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(start = 12.dp),
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

/** シートの共通の形。見出し、中身、下に「クリア」と「絞り込み」。 */
@Composable
private fun FilterSheetContent(
    title: String,
    onClear: () -> Unit,
    onApply: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
        )
        content()
        HorizontalDivider(modifier = Modifier.padding(top = 8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onClear) { Text(text = stringResource(R.string.filter_sheet_clear)) }
            Button(onClick = onApply, colors = brandButtonColors()) {
                Text(text = stringResource(R.string.filter_sheet_apply))
            }
        }
    }
}

// 途中の高さで止めず、開いたら全部出す
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun rememberFullSheetState(): SheetState = rememberBottomSheetState(
    initialValue = SheetValue.Hidden,
    enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
)
