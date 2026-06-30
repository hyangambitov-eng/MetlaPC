package com.pclab

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.pclab.ui.screens.MainScreen
import com.pclab.ui.screens.SavedTablesScreen
import com.pclab.ui.screens.TableEditorScreen
import com.pclab.ui.screens.TemplateEditorScreen
import com.pclab.ui.theme.PCLabTheme
import com.pclab.viewmodel.AppViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            PCLabTheme {
                AppNavigation(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun AppNavigation(viewModel: AppViewModel) {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = "main") {
        composable("main") {
            MainScreen(
                onCreateTable = {
                    viewModel.newFile()
                    navController.navigate("table_editor")
                },
                onSavedTables = { navController.navigate("saved_tables") },
                onTemplateEditor = { navController.navigate("template_editor") }
            )
        }
        composable("table_editor") {
            TableEditorScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable("saved_tables") {
            SavedTablesScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onOpen = { id ->
                    viewModel.openSavedTable(id)
                    navController.navigate("table_editor")
                }
            )
        }
        composable("template_editor") {
            TemplateEditorScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
