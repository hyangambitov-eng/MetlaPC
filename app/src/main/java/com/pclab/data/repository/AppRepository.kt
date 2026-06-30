package com.pclab.data.repository

import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.net.Uri
import android.provider.OpenableColumns
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.pclab.data.models.TableData
import com.pclab.data.models.TableRow
import com.pclab.data.models.Template
import java.io.File
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.nio.charset.StandardCharsets

data class TableMeta(
    val id: String,
    val name: String,
    val lastModified: Long,
    val rowCount: Int
)

class AppRepository(private val context: Context) {
    private val gson = Gson()
    private val preferences = context.getSharedPreferences("pclab_preferences", Context.MODE_PRIVATE)
    private val tablesDir = File(context.filesDir, "tables")
    private val templatesFile = File(context.filesDir, "templates.json")
    private val indexFile = File(tablesDir, "index.json")

    init {
        if (!tablesDir.exists()) {
            tablesDir.mkdirs()
        }
    }

    fun tableToCsv(table: TableData): String {
        return "\uFEFF" + csvHeader() + "\n" + rowsToCsv(table.rows)
    }

    fun rowsToCsv(rows: List<TableRow>): String {
        return rows.joinToString("\n") { row ->
            normalizeCells(row.cells).joinToString(";") { cell -> sanitizeCsvCell(cell) }
        }
    }

    fun parseCsv(csv: String): TableData {
        val cleaned = csv.removePrefix("\uFEFF").trimEnd('\n', '\r')
        if (cleaned.isBlank()) {
            return TableData()
        }
        val lines = cleaned.lines().filter { it.isNotBlank() }
        val rows = lines.drop(1).map { line ->
            TableRow(line.split(";").let { cells -> normalizeCells(cells) })
        }
        return TableData(rows = rows)
    }

    fun loadTemplates(): Map<Int, List<Template>> {
        if (!templatesFile.exists()) {
            saveTemplates(defaultTemplates())
        }
        val type = object : TypeToken<Map<Int, List<Template>>>() {}.type
        val loaded: Map<Int, List<Template>> = templatesFile.reader(StandardCharsets.UTF_8).use { reader ->
            gson.fromJson(reader, type)
        }
        return loaded.mapValues { entry -> entry.value.sortedByDescending { template -> template.priority } }
    }

    fun addTemplate(column: Int, text: String) {
        val templates = loadTemplates().toMutableMap()
        val current = templates[column].orEmpty()
        val nextPriority = (current.maxOfOrNull { it.priority } ?: 0) + 1
        templates[column] = listOf(Template(text = text, priority = nextPriority)) + current
        saveTemplates(templates)
    }

    fun deleteTemplate(column: Int, template: Template) {
        val templates = loadTemplates().toMutableMap()
        templates[column] = templates[column].orEmpty().filterNot { it.text == template.text }
        saveTemplates(templates)
    }

    fun promoteTemplate(column: Int, text: String) {
        val templates = loadTemplates().toMutableMap()
        val current = templates[column].orEmpty()
        val nextPriority = (current.maxOfOrNull { it.priority } ?: 0) + 1
        templates[column] = current.map { template ->
            if (template.text == text) template.copy(priority = nextPriority) else template
        }.sortedByDescending { it.priority }
        saveTemplates(templates)
    }

    fun loadTableIndex(): List<TableMeta> {
        if (!indexFile.exists()) {
            return emptyList()
        }
        val type = object : TypeToken<List<TableMeta>>() {}.type
        val tables: List<TableMeta> = indexFile.reader(StandardCharsets.UTF_8).use { reader ->
            gson.fromJson(reader, type)
        }
        return tables.sortedByDescending { it.lastModified }
    }

    fun saveLocalTable(table: TableData): TableData {
        val normalized = table.copy(lastModified = System.currentTimeMillis())
        File(tablesDir, "${normalized.id}.csv").writeText(tableToCsv(normalized), StandardCharsets.UTF_8)
        val meta = TableMeta(
            id = normalized.id,
            name = normalized.name.ifBlank { "таблица.csv" },
            lastModified = normalized.lastModified,
            rowCount = normalized.rows.size
        )
        val updatedIndex = (loadTableIndex().filterNot { it.id == meta.id } + meta)
            .sortedByDescending { it.lastModified }
        indexFile.writeText(gson.toJson(updatedIndex), StandardCharsets.UTF_8)
        return normalized
    }

    fun loadLocalTable(id: String): TableData? {
        val file = File(tablesDir, "$id.csv")
        if (!file.exists()) {
            return null
        }
        val meta = loadTableIndex().firstOrNull { it.id == id }
        return parseCsv(file.readText(StandardCharsets.UTF_8)).copy(
            id = id,
            name = meta?.name.orEmpty(),
            lastModified = meta?.lastModified ?: file.lastModified()
        )
    }

    fun deleteLocalTable(id: String) {
        File(tablesDir, "$id.csv").delete()
        val updatedIndex = loadTableIndex().filterNot { it.id == id }
        indexFile.writeText(gson.toJson(updatedIndex), StandardCharsets.UTF_8)
    }

    fun appendRowToDocument(uri: Uri, row: TableRow, fallbackName: String): TableData {
        persistUriPermission(uri)
        val existingCsv = context.contentResolver.openInputStream(uri)?.use { inputStream ->
            InputStreamReader(inputStream, StandardCharsets.UTF_8).readText()
        }.orEmpty()
        val parsed = parseCsv(existingCsv)
        val name = queryDisplayName(uri).ifBlank { fallbackName }
        val updated = parsed.copy(
            name = name,
            rows = parsed.rows + row,
            lastModified = System.currentTimeMillis()
        )
        context.contentResolver.openOutputStream(uri, "wt")?.use { outputStream ->
            OutputStreamWriter(outputStream, StandardCharsets.UTF_8).use { writer ->
                writer.write(tableToCsv(updated))
            }
        }
        return updated
    }

    fun saveLastUri(uri: Uri?) {
        preferences.edit().putString("last_save_uri", uri?.toString().orEmpty()).apply()
    }

    fun loadLastUri(): Uri? {
        val value = preferences.getString("last_save_uri", "").orEmpty()
        return if (value.isBlank()) null else Uri.parse(value)
    }

    fun saveCurrentTableName(name: String) {
        preferences.edit().putString("current_table_name", name).apply()
    }

    fun loadCurrentTableName(): String {
        return preferences.getString("current_table_name", "").orEmpty()
    }

    private fun saveTemplates(templates: Map<Int, List<Template>>) {
        templatesFile.writeText(gson.toJson(templates), StandardCharsets.UTF_8)
    }

    private fun defaultTemplates(): Map<Int, List<Template>> {
        return mapOf(
            0 to listOf("Пациент", "Клиент", "Сотрудник", "Гость", "Врач").mapIndexed { index, text -> Template(text, 100 - index) },
            2 to listOf("Норма", "Отклонение", "Критично", "Удовл.", "Хорошо").mapIndexed { index, text -> Template(text, 100 - index) },
            3 to listOf("Назначено", "Выполнено", "Отменено", "Перенесено", "В процессе").mapIndexed { index, text -> Template(text, 100 - index) },
            4 to listOf("Примечание", "Рекомендация", "Заключение", "Диагноз", "Комментарий").mapIndexed { index, text -> Template(text, 100 - index) }
        )
    }

    private fun csvHeader(): String {
        return "Столбец 1;Столбец 2;Столбец 3;Столбец 4;Столбец 5;Столбец 6"
    }

    private fun sanitizeCsvCell(value: String): String {
        return value.replace(";", ",").replace("\r", " ").replace("\n", " ")
    }

    private fun normalizeCells(cells: List<String>): List<String> {
        return List(6) { index -> cells.getOrNull(index).orEmpty() }
    }

    private fun persistUriPermission(uri: Uri) {
        try {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            context.contentResolver.takePersistableUriPermission(uri, flags)
        } catch (_: SecurityException) {
            // SAF иногда уже выдал временное разрешение; это не мешает текущей записи.
        }
    }

    private fun queryDisplayName(uri: Uri): String {
        val cursor: Cursor? = context.contentResolver.query(uri, null, null, null, null)
        return cursor?.use {
            val index = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (index >= 0 && it.moveToFirst()) it.getString(index).orEmpty() else ""
        }.orEmpty()
    }
}
