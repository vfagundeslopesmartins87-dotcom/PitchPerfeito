package com.example.ui.database

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.Pitch
import com.example.model.PitchSortColumn
import com.example.model.filterAndSortPitches
import com.example.ui.PitchListUiState
import com.example.ui.theme.MonoMetricsStyle

@Composable
fun DatabaseScreen(
    pitchesState: PitchListUiState,
    searchQuery: String,
    selectedCategory: String,
    favoritesOnly: Boolean,
    sortColumn: PitchSortColumn,
    sortAscending: Boolean,
    onSearchChange: (String) -> Unit,
    onSelectCategory: (String) -> Unit,
    onToggleFavoritesOnly: () -> Unit,
    onToggleSort: (PitchSortColumn) -> Unit,
    onOpenPitch: (String) -> Unit,
    onToggleFavorite: (Pitch) -> Unit,
    onCreatePitch: (Pitch, (Boolean, String?) -> Unit) -> Unit,
    onUpdatePitch: (String, Pitch, (Boolean, String?) -> Unit) -> Unit,
    onDeletePitch: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var pitchToEdit by remember { mutableStateOf<Pitch?>(null) }
    var pitchToDelete by remember { mutableStateOf<Pitch?>(null) }
    var compactCardMode by rememberSaveable { mutableStateOf(false) }

    val allPitches = (pitchesState as? PitchListUiState.Success)?.pitches.orEmpty()
    val filteredPitches = remember(
        allPitches,
        searchQuery,
        selectedCategory,
        favoritesOnly,
        sortColumn,
        sortAscending,
    ) {
        filterAndSortPitches(
            pitches = allPitches,
            searchQuery = searchQuery,
            selectedCategory = selectedCategory,
            favoritesOnly = favoritesOnly,
            sortColumn = sortColumn,
            sortAscending = sortAscending,
        )
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 980.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Header & Primary Create Action
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "Banco de Registros",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${filteredPitches.size} de ${allPitches.size} registros",
                            style = MonoMetricsStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Button(
                        onClick = { showCreateDialog = true },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("database_create_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Novo registro",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }

            // Search Bar
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = {
                        Text("Buscar por título, categoria, formato, tom ou gancho...")
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "Buscar",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onSearchChange("") },
                                modifier = Modifier.testTag("database_clear_search_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Limpar busca",
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = CircleShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("database_search_input"),
                )
            }

            // Category Filter Chips & Layout Mode Toggle
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LazyRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(Pitch.FILTER_OPTIONS) { category ->
                            val selected = selectedCategory == category
                            Surface(
                                shape = CircleShape,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                border = if (selected) null else BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { onSelectCategory(category) }
                                    .minimumInteractiveComponentSize()
                                    .testTag("database_filter_$category"),
                            ) {
                                Text(
                                    text = category,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                )
                            }
                        }

                        item {
                            Surface(
                                shape = CircleShape,
                                color = if (favoritesOnly) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                border = if (favoritesOnly) null else BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable(onClick = onToggleFavoritesOnly)
                                    .minimumInteractiveComponentSize()
                                    .testTag("database_filter_favorites"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = if (favoritesOnly) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                        contentDescription = null,
                                        tint = if (favoritesOnly) {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = "Favoritos",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (favoritesOnly) {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        IconButton(
                            onClick = { compactCardMode = !compactCardMode },
                            modifier = Modifier.testTag("database_view_mode_toggle"),
                        ) {
                            Icon(
                                imageVector = if (compactCardMode) {
                                    Icons.Outlined.TableChart
                                } else {
                                    Icons.Outlined.ViewAgenda
                                },
                                contentDescription = if (compactCardMode) {
                                    "Alternar para tabela"
                                } else {
                                    "Alternar para cartões"
                                },
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            when (pitchesState) {
                is PitchListUiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                is PitchListUiState.Error -> {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                            ),
                        ) {
                            Text(
                                text = pitchesState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(16.dp),
                            )
                        }
                    }
                }
                is PitchListUiState.Success -> {
                    if (filteredPitches.isEmpty()) {
                        item {
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                ),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text(
                                        text = if (allPitches.isEmpty()) {
                                            "Nenhum registro no banco de dados"
                                        } else {
                                            "Nenhum registro corresponde aos filtros"
                                        },
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = if (allPitches.isEmpty()) {
                                            "Crie um novo registro manualmente usando o botão acima ou responda o questionário com IA."
                                        } else {
                                            "Limpe a busca ou troque a categoria selecionada para ver todos os registros."
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    if (searchQuery.isNotEmpty() || selectedCategory != "Todos" || favoritesOnly) {
                                        TextButton(
                                            onClick = {
                                                onSearchChange("")
                                                onSelectCategory("Todos")
                                                if (favoritesOnly) onToggleFavoritesOnly()
                                            }
                                        ) {
                                            Text("Limpar filtros")
                                        }
                                    }
                                }
                            }
                        }
                    } else if (compactCardMode) {
                        items(filteredPitches, key = { it.id }) { pitch ->
                            ResponsiveRecordCard(
                                pitch = pitch,
                                onOpen = { onOpenPitch(pitch.id) },
                                onToggleFavorite = { onToggleFavorite(pitch) },
                                onEdit = { pitchToEdit = pitch },
                                onDelete = { pitchToDelete = pitch },
                            )
                        }
                    } else {
                        item {
                            ResponsiveDataTable(
                                pitches = filteredPitches,
                                sortColumn = sortColumn,
                                sortAscending = sortAscending,
                                onToggleSort = onToggleSort,
                                onOpen = onOpenPitch,
                                onToggleFavorite = onToggleFavorite,
                                onEdit = { pitchToEdit = it },
                                onDelete = { pitchToDelete = it },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        PitchCrudFormDialog(
            initialPitch = null,
            onDismiss = { showCreateDialog = false },
            onSubmit = { newPitch, onComplete ->
                onCreatePitch(newPitch) { success, err ->
                    onComplete(success, err)
                }
            },
        )
    }

    val editing = pitchToEdit
    if (editing != null) {
        PitchCrudFormDialog(
            initialPitch = editing,
            onDismiss = { pitchToEdit = null },
            onSubmit = { updatedPitch, onComplete ->
                onUpdatePitch(editing.id, updatedPitch) { success, err ->
                    onComplete(success, err)
                }
            },
        )
    }

    val deleting = pitchToDelete
    if (deleting != null) {
        AlertDialog(
            onDismissRequest = { pitchToDelete = null },
            title = {
                Text(
                    text = "Confirmar exclusão",
                    style = MaterialTheme.typography.headlineLarge,
                )
            },
            text = {
                Text(
                    text = "Deseja excluir permanentemente o registro \"${deleting.title}\"? Esta ação não pode ser desfeita.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val id = deleting.id
                        pitchToDelete = null
                        onDeletePitch(id)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                    modifier = Modifier.testTag("confirm_delete_button"),
                ) {
                    Text("Excluir")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pitchToDelete = null },
                    modifier = Modifier.testTag("cancel_delete_button"),
                ) {
                    Text("Cancelar")
                }
            },
        )
    }
}

@Composable
private fun ResponsiveDataTable(
    pitches: List<Pitch>,
    sortColumn: PitchSortColumn,
    sortAscending: Boolean,
    onToggleSort: (PitchSortColumn) -> Unit,
    onOpen: (String) -> Unit,
    onToggleFavorite: (Pitch) -> Unit,
    onEdit: (Pitch) -> Unit,
    onDelete: (Pitch) -> Unit,
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("database_responsive_table"),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val isWide = maxWidth >= 680.dp
            val tableScrollState = rememberScrollState()
            val tableModifier = if (isWide) {
                Modifier.fillMaxWidth()
            } else {
                Modifier
                    .horizontalScroll(tableScrollState)
                    .width(804.dp)
            }

            Column(modifier = tableModifier) {
                // Table Header Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SortableHeaderCell(
                        label = "Título",
                        active = sortColumn == PitchSortColumn.TITLE,
                        ascending = sortAscending,
                        onClick = { onToggleSort(PitchSortColumn.TITLE) },
                        modifier = (if (isWide) Modifier.weight(2.2f) else Modifier.width(200.dp))
                            .testTag("sort_header_TITLE"),
                    )
                    SortableHeaderCell(
                        label = "Categoria",
                        active = sortColumn == PitchSortColumn.CATEGORY,
                        ascending = sortAscending,
                        onClick = { onToggleSort(PitchSortColumn.CATEGORY) },
                        modifier = (if (isWide) Modifier.weight(1.1f) else Modifier.width(110.dp))
                            .testTag("sort_header_CATEGORY"),
                    )
                    Text(
                        text = "Formato",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = if (isWide) Modifier.weight(1.2f) else Modifier.width(120.dp),
                    )
                    SortableHeaderCell(
                        label = "Duração",
                        active = sortColumn == PitchSortColumn.DURATION,
                        ascending = sortAscending,
                        onClick = { onToggleSort(PitchSortColumn.DURATION) },
                        modifier = (if (isWide) Modifier.weight(0.8f) else Modifier.width(84.dp))
                            .testTag("sort_header_DURATION"),
                    )
                    Text(
                        text = "Tom",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = if (isWide) Modifier.weight(1.1f) else Modifier.width(110.dp),
                    )
                    Text(
                        text = "Ações",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(148.dp),
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                pitches.forEachIndexed { index, pitch ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpen(pitch.id) }
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .testTag("table_row_${pitch.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = if (isWide) Modifier.weight(2.2f) else Modifier.width(200.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            IconButton(
                                onClick = { onToggleFavorite(pitch) },
                                modifier = Modifier
                                    .size(40.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("row_favorite_${pitch.id}"),
                            ) {
                                Icon(
                                    imageVector = if (pitch.favorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                    contentDescription = if (pitch.favorite) "Favorito" else "Favoritar",
                                    tint = if (pitch.favorite) {
                                        MaterialTheme.colorScheme.secondary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            Text(
                                text = pitch.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(end = 8.dp),
                            )
                        }

                        Box(
                            modifier = if (isWide) Modifier.weight(1.1f) else Modifier.width(110.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceVariant,
                            ) {
                                Text(
                                    text = pitch.audience,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }

                        Text(
                            text = pitch.format,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = (if (isWide) Modifier.weight(1.2f) else Modifier.width(120.dp))
                                .padding(end = 8.dp),
                        )

                        Text(
                            text = pitch.durationLabel,
                            style = MonoMetricsStyle,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            modifier = if (isWide) Modifier.weight(0.8f) else Modifier.width(84.dp),
                        )

                        Text(
                            text = pitch.tone,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = (if (isWide) Modifier.weight(1.1f) else Modifier.width(110.dp))
                                .padding(end = 8.dp),
                        )

                        Row(
                            modifier = Modifier.width(148.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(
                                onClick = { onOpen(pitch.id) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("row_view_${pitch.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Visibility,
                                    contentDescription = "Visualizar",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            IconButton(
                                onClick = { onEdit(pitch) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("row_edit_${pitch.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = "Editar",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            IconButton(
                                onClick = { onDelete(pitch) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("row_delete_${pitch.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Excluir",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }

                    if (index < pitches.lastIndex) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SortableHeaderCell(
    label: String,
    active: Boolean,
    ascending: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (active) {
            Icon(
                imageVector = if (ascending) Icons.Filled.ArrowUpward else Icons.Filled.ArrowDownward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(14.dp),
            )
        }
    }
}

@Composable
private fun ResponsiveRecordCard(
    pitch: Pitch,
    onOpen: () -> Unit,
    onToggleFavorite: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onOpen)
            .testTag("record_card_${pitch.id}"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = pitch.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = pitch.durationLabel,
                    style = MonoMetricsStyle,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    Text(
                        text = pitch.audience,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                Text(
                    text = "${pitch.format} • ${pitch.tone}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Text(
                text = "\"${pitch.hookText}\"",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("card_favorite_${pitch.id}"),
                ) {
                    Icon(
                        imageVector = if (pitch.favorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                        contentDescription = "Favoritar",
                        tint = if (pitch.favorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("card_edit_${pitch.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Editar")
                    }
                    TextButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error,
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("card_delete_${pitch.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Excluir")
                    }
                }
            }
        }
    }
}
