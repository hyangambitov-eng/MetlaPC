package com.pclab.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pclab.data.models.TableRow
import com.pclab.viewmodel.AppViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TableEditorScreen(viewModel: AppViewModel, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsState()
    var manualColumn by remember { mutableIntStateOf(-1) }
    var manualText by remember { mutableStateOf("") }
    var templateColumn by remember { mutableIntStateOf(-1) }
    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            viewModel.saveCurrentRow(uri)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = "Редактор таблицы", color = Color.White) },
                navigationIcon = { TextButton(onClick = onBack) { Text(text = "Назад", color = Color.White) } },
                actions = { TextButton(onClick = viewModel::newFile) { Text(text = "Новый файл", color = Color.White) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Black)
            )
        },
        containerColor = Color.Black
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            Text(
                text = "Файл: ${state.currentTableName.ifBlank { "не выбран" }}",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Text(text = "Строк сохранено: ${state.currentTable.rows.size}", color = Color.Gray)
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                repeat(6) { column ->
                    EditorCell(
                        column = column,
                        text = state.currentRow.cells[column],
                        templateExpanded = templateColumn == column,
                        templates = state.templates[column].orEmpty().map { it.text },
                        onCellClick = {
                            if (column == 1 || column == 5) {
                                manualColumn = column
                                manualText = state.currentRow.cells[column]
                            } else {
                                templateColumn = column
                            }
                        },
                        onDismissTemplates = { templateColumn = -1 },
                        onTemplateSelected = { value ->
                            viewModel.selectTemplate(column, value)
                            templateColumn = -1
                        }
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = {
                    if (state.lastSaveUri == null) {
                        createDocumentLauncher.launch(state.defaultFileName)
                    } else {
                        viewModel.saveCurrentRow()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (state.saveSuccess) Color(0xFF2E7D32) else Color(0xFF1A73E8)
                )
            ) {
                Text(text = if (state.saveSuccess) "✓ Сохранено" else "Сохранить строку", color = Color.White)
            }
            Spacer(modifier = Modifier.height(16.dp))
            MiniTable(rows = state.currentTable.rows)
        }
    }

    if (manualColumn >= 0) {
        AlertDialog(
            onDismissRequest = { manualColumn = -1 },
            title = { Text(text = "Столбец ${manualColumn + 1}") },
            text = {
                OutlinedTextField(
                    value = manualText,
                    onValueChange = { manualText = it },
                    label = { Text(text = "Ручной ввод") },
                    singleLine = false
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.updateCell(manualColumn, manualText)
                    manualColumn = -1
                }) { Text(text = "ОК") }
            },
            dismissButton = { TextButton(onClick = { manualColumn = -1 }) { Text(text = "Отмена") } }
        )
    }
}

@Composable
private fun EditorCell(
    column: Int,
    text: String,
    templateExpanded: Boolean,
    templates: List<String>,
    onCellClick: () -> Unit,
    onDismissTemplates: () -> Unit,
    onTemplateSelected: (String) -> Unit
) {
    Box {
        Card(
            modifier = Modifier
                .width(150.dp)
                .height(64.dp)
                .clickable(onClick = onCellClick),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF333333)),
            border = BorderStroke(if (column == 1 || column == 5) 2.dp else 1.dp, if (column == 1 || column == 5) Color(0xFFFFC107) else Color(0xFF1A73E8)),
            shape = RoundedCornerShape(10.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize().padding(8.dp), contentAlignment = Alignment.Center) {
                Text(
                    text = text.ifBlank { "Столбец ${column + 1}" },
                    color = if (text.isBlank()) Color.Gray else Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        DropdownMenu(expanded = templateExpanded, onDismissRequest = onDismissTemplates) {
            templates.forEach { template ->
                DropdownMenuItem(text = { Text(text = template) }, onClick = { onTemplateSelected(template) })
            }
        }
    }
}

@Composable
private fun MiniTable(rows: List<TableRow>) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Text(text = "Сохраненные строки", color = Color.White, fontWeight = FontWeight.Bold)
        }
        items(rows) { row ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF1A1A1A), RoundedCornerShape(8.dp))
                    .horizontalScroll(rememberScrollState())
                    .padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                row.cells.forEachIndexed { index, cell ->
                    Text(
                        text = cell.ifBlank { "—" },
                        color = Color.White,
                        modifier = Modifier.width(130.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (index < row.cells.lastIndex) {
                        Text(text = ";", color = Color.Gray)
                    }
                }
            }
        }
    }
}
