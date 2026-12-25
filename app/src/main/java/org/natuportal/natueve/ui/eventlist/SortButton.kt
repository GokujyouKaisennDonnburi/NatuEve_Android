package org.natuportal.natueve.ui.eventlist

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import org.natuportal.natueve.R
import org.natuportal.natueve.domain.event.EventSort
import org.natuportal.natueve.ui.theme.NatuEveTextStyles
import org.natuportal.natueve.ui.theme.natuEveColors

/** 並び替えのボタン。[showsLabel] が false のときはアイコンだけの丸いボタンにする（Web と同じ）。 */
@Composable
internal fun SortButton(
    sort: EventSort,
    showsLabel: Boolean,
    onSortChange: (EventSort) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val description = stringResource(R.string.event_list_sort)
    val sortText = sort.text()
    Box(modifier = modifier) {
        Surface(
            onClick = { expanded = true },
            modifier = Modifier.semantics(mergeDescendants = true) {
                contentDescription = description
                stateDescription = sortText
                role = Role.DropdownList
            },
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.natuEveColors.pillContent,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Row(
                modifier = Modifier
                    .heightIn(min = 52.dp)
                    .widthIn(min = 52.dp)
                    .padding(horizontal = if (showsLabel) 17.dp else 0.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_sort),
                    contentDescription = null,
                    modifier = Modifier.size(if (showsLabel) 14.dp else 20.dp),
                )
                if (showsLabel) Text(text = sortText, style = NatuEveTextStyles.pill)
            }
        }
        SortMenu(
            sort = sort,
            expanded = expanded,
            onDismiss = { expanded = false },
            onSelect = {
                expanded = false
                onSortChange(it)
            },
        )
    }
}

@Composable
private fun SortMenu(
    sort: EventSort,
    expanded: Boolean,
    onDismiss: () -> Unit,
    onSelect: (EventSort) -> Unit,
    modifier: Modifier = Modifier,
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss, modifier = modifier) {
        EventSort.entries.forEach { option ->
            DropdownMenuItem(
                text = { Text(text = option.text()) },
                onClick = { onSelect(option) },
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
