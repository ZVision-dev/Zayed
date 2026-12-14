package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.ExpenseEntity
import com.example.data.ExpenseRepository
import com.example.data.MizanDatabase
import com.example.ui.FeedScope
import com.example.ui.MizanTab
import com.example.ui.MizanViewModel
import com.example.ui.components.ExpenseEditBottomSheet
import com.example.ui.components.MonthAndBudgetDialog
import com.example.ui.screens.CalculatorScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.theme.MizanTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MizanTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    MizanApp()
                }
            }
        }
    }
}

private data class NavDestination(
    val tab: MizanTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String,
)

@Composable
fun MizanApp() {
    val context = LocalContext.current
    val repository = remember(context) {
        val db = MizanDatabase.getInstance(context)
        ExpenseRepository(db.expenseDao())
    }
    val viewModel: MizanViewModel = viewModel(factory = MizanViewModel.Factory(repository))
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(MizanTab.HOME) }
    var showMonthBudgetDialog by rememberSaveable { mutableStateOf(false) }
    var editingExpense by remember { mutableStateOf<ExpenseEntity?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.statusMessage) {
        val message = uiState.statusMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearStatusMessage()
        }
    }

    val destinations = remember {
        listOf(
            NavDestination(
                tab = MizanTab.HOME,
                labelRes = R.string.nav_home,
                selectedIcon = Icons.Filled.Home,
                unselectedIcon = Icons.Outlined.Home,
                tag = "nav_home",
            ),
            NavDestination(
                tab = MizanTab.CALCULATOR,
                labelRes = R.string.nav_calculator,
                selectedIcon = Icons.Filled.Calculate,
                unselectedIcon = Icons.Outlined.Calculate,
                tag = "nav_calculator",
            ),
            NavDestination(
                tab = MizanTab.REPORTS,
                labelRes = R.string.nav_reports,
                selectedIcon = Icons.Filled.PieChart,
                unselectedIcon = Icons.Outlined.PieChart,
                tag = "nav_reports",
            ),
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.surface,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        tonalElevation = 0.dp,
                    ) {
                        destinations.forEach { dest ->
                            val selected = currentTab == dest.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = dest.tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(dest.labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag(dest.tag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        destinations.forEach { dest ->
                            val selected = currentTab == dest.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = dest.tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(dest.labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag(dest.tag),
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 600.dp),
                    ) {
                        when (currentTab) {
                            MizanTab.HOME -> HomeScreen(
                                uiState = uiState,
                                onMonthPillClick = { showMonthBudgetDialog = true },
                                onQuickAmountChange = viewModel::onQuickAmountChange,
                                onQuickTitleChange = viewModel::onQuickTitleChange,
                                onQuickCategoryChange = viewModel::onQuickCategoryChange,
                                onQuickPresetClick = viewModel::addQuickPreset,
                                onSubmitQuickExpense = viewModel::submitQuickExpense,
                                onSelectFilterCategory = viewModel::setFilterCategory,
                                onToggleFeedScope = viewModel::setFeedScope,
                                onExpenseClick = { editingExpense = it },
                            )

                            MizanTab.CALCULATOR -> CalculatorScreen(
                                onLogExpense = { title, amount, category, note ->
                                    viewModel.logExpenseDirectly(title, amount, category, note)
                                    currentTab = MizanTab.HOME
                                },
                                onNavigateHome = { currentTab = MizanTab.HOME },
                            )

                            MizanTab.REPORTS -> ReportsScreen(
                                uiState = uiState,
                                onMonthPillClick = { showMonthBudgetDialog = true },
                                onCategoryInspect = { category ->
                                    viewModel.setFilterCategory(category)
                                    viewModel.setFeedScope(FeedScope.ALL_MONTH)
                                    currentTab = MizanTab.HOME
                                },
                                onNavigateHome = { currentTab = MizanTab.HOME },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showMonthBudgetDialog) {
        MonthAndBudgetDialog(
            selectedYearMonth = uiState.selectedYearMonth,
            currentBudget = uiState.monthlyBudget,
            onShiftMonth = viewModel::shiftMonth,
            onJumpToCurrentMonth = {
                viewModel.selectYearMonth(com.example.util.ArabicFormatters.currentYearMonth())
            },
            onSaveBudget = viewModel::updateMonthlyBudget,
            onDismiss = { showMonthBudgetDialog = false },
        )
    }

    editingExpense?.let { expense ->
        ExpenseEditBottomSheet(
            expense = expense,
            onUpdate = { title, amount, category, note ->
                viewModel.updateExpense(expense, title, amount, category, note)
            },
            onDelete = { viewModel.deleteExpense(expense) },
            onDismiss = { editingExpense = null },
        )
    }
}
