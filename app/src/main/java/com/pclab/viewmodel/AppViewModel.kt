package com.pclab.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pclab.data.models.TableData
import com.pclab.data.models.TableRow
import com.pclab.data.models.Template
import com.pclab.data.repository.AppRepository
import com.pclab.data.repository.TableMeta
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AppUiState(
    val currentTable: TableData = TableData(),
    val currentRow: TableRow = TableRow(),
    val templates: Map<Int, List<Template>> = emptyMap(),
    val savedTables: List<TableMeta> = emptyList(),
    val lastSaveUri: Uri? = null,
    val currentTableName: String = "",
    val defaultFileName: String = "",
    val saveSuccess: Boolean = false
)

class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = AppRepository(application.applicationContext)
    private val _uiState = MutableStateFlow(AppUiState())
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    init {
        refreshState()
    }

    fun updateCell(column: Int, value: String) {
        _uiState.update { state ->
            state.copy(currentRow = TableRow(replaceCell(state.currentRow.cells, column, value)))
        }
    }

    fun selectTemplate(column: Int, value: String) {
        repository.promoteTemplate(column, value)
        _uiState.update { state ->
            state.copy(
                currentRow = TableRow(replaceCell(state.currentRow.cells, column, value)),
                templates = repository.loadTemplates()
            )
        }
    }

    fun addTemplate(column: Int, value: String) {
        if (value.isBlank()) return
        repository.addTemplate(column, value.trim())
        _uiState.update { it.copy(templates = repository.loadTemplates()) }
    }

    fun deleteTemplate(column: Int, template: Template) {
        repository.deleteTemplate(column, template)
        _uiState.update { it.copy(templates = repository.loadTemplates()) }
    }

    fun saveCurrentRow(uri: Uri? = _uiState.value.lastSaveUri) {
        val targetUri = uri ?: return
        val row = _uiState.value.currentRow
        val fallbackName = _uiState.value.defaultFileName
        viewModelScope.launch {
            val documentTable = repository.appendRowToDocument(targetUri, row, fallbackName)
            val tableForLocalStorage = _uiState.value.currentTable.copy(
                name = documentTable.name,
                rows = _uiState.value.currentTable.rows + row,
                lastModified = System.currentTimeMillis()
            )
            val savedLocalTable = repository.saveLocalTable(tableForLocalStorage)
            repository.saveLastUri(targetUri)
            repository.saveCurrentTableName(documentTable.name)
            _uiState.update { state ->
                state.copy(
                    currentTable = savedLocalTable,
                    currentRow = TableRow(),
                    savedTables = repository.loadTableIndex(),
                    lastSaveUri = targetUri,
                    currentTableName = documentTable.name,
                    saveSuccess = true
                )
            }
            delay(2_000)
            _uiState.update { it.copy(saveSuccess = false) }
        }
    }

    fun newFile() {
        repository.saveLastUri(null)
        repository.saveCurrentTableName("")
        _uiState.update { state ->
            state.copy(
                currentTable = TableData(),
                currentRow = TableRow(),
                lastSaveUri = null,
                currentTableName = "",
                defaultFileName = buildDefaultFileName(),
                saveSuccess = false
            )
        }
    }

    fun openSavedTable(id: String) {
        val table = repository.loadLocalTable(id) ?: return
        repository.saveCurrentTableName(table.name)
        _uiState.update { state ->
            state.copy(
                currentTable = table,
                currentRow = TableRow(),
                currentTableName = table.name,
                lastSaveUri = null,
                savedTables = repository.loadTableIndex(),
                saveSuccess = false
            )
        }
    }

    fun deleteSavedTable(id: String) {
        repository.deleteLocalTable(id)
        _uiState.update { state -> state.copy(savedTables = repository.loadTableIndex()) }
    }

    fun refreshState() {
        _uiState.update { state ->
            state.copy(
                templates = repository.loadTemplates(),
                savedTables = repository.loadTableIndex(),
                lastSaveUri = repository.loadLastUri(),
                currentTableName = repository.loadCurrentTableName(),
                defaultFileName = buildDefaultFileName()
            )
        }
    }

    private fun replaceCell(cells: List<String>, column: Int, value: String): List<String> {
        return List(6) { index -> if (index == column) value else cells.getOrNull(index).orEmpty() }
    }

    private fun buildDefaultFileName(): String {
        val formatter = SimpleDateFormat("yyyyMMdd", Locale.getDefault())
        return "таблица_${formatter.format(Date())}.csv"
    }
}
