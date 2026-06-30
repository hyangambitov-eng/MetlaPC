package com.pclab.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.unit.dp
import com.pclab.data.models.Template
import com.pclab.viewmodel.AppViewModel

private val TemplateColumns = listOf(0, 2, 3, 4)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TemplateEditorScreen(viewModel: AppViewModel, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsState()
    var selectedColumn by remember { mutableIntStateOf(0) }
    var showDialog by remember { mutableStateOf(false) }
    var newTemplateText by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = "Редактор шаблонов", color = Color.White) },
                navigationIcon = { TextButton(onClick = onBack) { Text(text = "Назад", color = Color.White) } },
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
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TemplateColumns.forEach { column ->
                    FilterChip(
                        selected = selectedColumn == column,
                        onClick = { selectedColumn = column },
                        label = { Text(text = "Столбец ${column + 1}") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFF1A73E8),
                            selectedLabelColor = Color.White,
                            labelColor = Color.White,
                            containerColor = Color(0xFF2A2A2A)
                        )
                    )
                }
            }
            Button(
                onClick = {
                    newTemplateText = ""
                    showDialog = true
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp, bottom = 16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF34A853))
            ) {
                Text(text = "+ Добавить шаблон", color = Color.White, fontWeight = FontWeight.Bold)
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(state.templates[selectedColumn].orEmpty()) { template ->
                    TemplateCard(
                        template = template,
                        onDelete = { viewModel.deleteTemplate(selectedColumn, template) }
                    )
                }
            }
        }
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(text = "Новый шаблон") },
            text = {
                OutlinedTextField(
                    value = newTemplateText,
                    onValueChange = { newTemplateText = it },
                    label = { Text(text = "Текст шаблона") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.addTemplate(selectedColumn, newTemplateText)
                    showDialog = false
                }) { Text(text = "Добавить") }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text(text = "Отмена") } }
        )
    }
}

@Composable
private fun TemplateCard(template: Template, onDelete: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF2A2A2A)),
        shape = RoundedCornerShape(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF2A2A2A))
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = template.text, color = Color.White, modifier = Modifier.weight(1f))
            TextButton(onClick = onDelete) {
                Text(text = "✕", color = Color(0xFFEA4335), fontWeight = FontWeight.Bold)
            }
        }
    }
}
