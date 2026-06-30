package com.pclab.data.models

import java.util.UUID

data class TableData(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val rows: List<TableRow> = listOf(),
    val lastModified: Long = System.currentTimeMillis()
)

data class TableRow(
    val cells: List<String> = List(6) { "" } // Всегда шесть ячеек таблицы.
)
