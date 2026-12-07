package com.example.expensedashboard

import android.content.res.Configuration
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.tooling.preview.Preview
import com.example.expensedashboard.ui.theme.ExpenseDashboardTheme
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.UUID

private const val TAG = "SreypovExpense"
private const val KHR_PER_USD = 4000.0

// ---------------------------------------------------------------------------
// Model (same fields and types every later lab uses)
// ---------------------------------------------------------------------------

data class Expense(
    val id: String,          // UUID.randomUUID().toString()
    val amount: Double,
    val currency: String,    // "KHR" or "USD"
    val category: String,
    val date: LocalDate,
    val remark: String? = null
)

/** Totals mix USD and KHR, so convert everything to USD before adding. */
fun Expense.amountInUsd(): Double =
    if (currency == "KHR") amount / KHR_PER_USD else amount

/** n days ago, but never earlier than the 1st of this month, so samples count in this month's total. */
private fun daysAgo(n: Long): LocalDate {
    val today = LocalDate.now()
    val monthStart = today.withDayOfMonth(1)
    val date = today.minusDays(n)
    return if (date.isBefore(monthStart)) monthStart else date
}

/** My Lab 3 sample expenses, now with String ids and LocalDate dates. */
fun sampleExpenses(): List<Expense> = listOf(
    Expense(UUID.randomUUID().toString(), 3.50, "USD", "Food", daysAgo(0), "Hot Pot with Friends"),
    Expense(UUID.randomUUID().toString(), 8.00, "USD", "Study", daysAgo(1), "Android Programming Book"),
    Expense(UUID.randomUUID().toString(), 2.75, "USD", "Transport", daysAgo(2), "PassApp Tuk Tuk"),
    Expense(UUID.randomUUID().toString(), 1.25, "USD", "Drink", daysAgo(3), "Brown Coffee"),
    Expense(UUID.randomUUID().toString(), 4.00, "USD", "Entertainment", daysAgo(4), "Cinema Ticket"),
    Expense(UUID.randomUUID().toString(), 8000.0, "KHR", "Food", daysAgo(5), "Num Pang"),
    Expense(UUID.randomUUID().toString(), 6.50, "USD", "Shopping", daysAgo(6), "AEON Mall"),
    Expense(UUID.randomUUID().toString(), 3.00, "USD", "Transport", daysAgo(7), "Grab Ride"),
    Expense(UUID.randomUUID().toString(), 4000.0, "KHR", "Drink", daysAgo(8), "Iced Coffee"),
    Expense(UUID.randomUUID().toString(), 2.50, "USD", "Food", daysAgo(9), "Bay Sach Chrouk")
)

// ---------------------------------------------------------------------------
// Activity
// ---------------------------------------------------------------------------

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.d(TAG, "onCreate")
        enableEdgeToEdge()
        setContent {
            ExpenseDashboardTheme {
                ExpenseApp()
            }
        }
    }

    override fun onStart() { super.onStart(); Log.d(TAG, "onStart") }
    override fun onResume() { super.onResume(); Log.d(TAG, "onResume") }
    override fun onPause() { super.onPause(); Log.d(TAG, "onPause") }
    override fun onStop() { super.onStop(); Log.d(TAG, "onStop") }
    override fun onDestroy() { super.onDestroy(); Log.d(TAG, "onDestroy") }
}

// ---------------------------------------------------------------------------
// Stateful caller: owns the list and handles the events
// ---------------------------------------------------------------------------

@Composable
fun ExpenseApp() {
    val expenses = remember { mutableStateListOf<Expense>().apply { addAll(sampleExpenses()) } }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val deletedMessage = stringResource(R.string.expense_deleted)
    val undoLabel = stringResource(R.string.undo)
    val sampleRemark = stringResource(R.string.sample_remark)

    DashboardScreen(
        expenses = expenses,
        snackbarHostState = snackbarHostState,
        onAddExpense = {
            val expense = Expense(
                id = UUID.randomUUID().toString(),
                amount = listOf(1.00, 1.50, 2.50, 3.00).random(),
                currency = "USD",
                category = listOf("Food", "Drink", "Transport").random(),
                date = LocalDate.now(),
                remark = sampleRemark
            )
            expenses.add(0, expense)
            Log.d(TAG, "Added expense ${expense.id}: ${expense.amount} ${expense.currency} (${expense.category})")
        },
        onDeleteExpense = { expense ->
            val index = expenses.indexOf(expense)
            if (index >= 0) {
                expenses.removeAt(index)
                Log.d(TAG, "Deleted expense ${expense.id}: ${expense.amount} ${expense.currency} (${expense.category})")

                scope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    val result = snackbarHostState.showSnackbar(
                        message = deletedMessage,
                        actionLabel = undoLabel,
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        expenses.add(index.coerceAtMost(expenses.size), expense)
                        Log.d(TAG, "Undo delete ${expense.id}")
                    }
                }
            }
        }
    )
}

// ---------------------------------------------------------------------------
// Stateless screen: gets the list and the events as parameters
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    expenses: List<Expense>,
    snackbarHostState: SnackbarHostState,
    onAddExpense: () -> Unit,
    onDeleteExpense: (Expense) -> Unit,
    modifier: Modifier = Modifier
) {
    // Plain vals: recomputed from the list on every change, no second state.
    val thisMonth = YearMonth.now()
    val monthTotal = expenses
        .filter { YearMonth.from(it.date) == thisMonth }
        .sumOf { it.amountInUsd() }
    val categoryTotals = expenses
        .groupBy { it.category }
        .map { (category, items) -> category to items.sumOf { it.amountInUsd() } }
        .sortedByDescending { it.second }

    // Changes much less often than the list, so derivedStateOf.
    val isEmpty by remember(expenses) { derivedStateOf { expenses.isEmpty() } }

    val screenPadding = dimensionResource(R.dimen.screen_padding)

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.dashboard_title)) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        },
        floatingActionButton = {
            // D5: add-expense entry = FAB
            FloatingActionButton(onClick = onAddExpense) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.add_expense))
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(
                start = screenPadding,
                top = screenPadding,
                end = screenPadding,
                bottom = dimensionResource(R.dimen.list_bottom_padding)
            ),
            verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.item_spacing))
        ) {
            item { TotalCard(monthTotal) }
            item { CategoryCard(categoryTotals) }
            item {
                Text(
                    text = stringResource(R.string.recent_expenses),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = dimensionResource(R.dimen.item_spacing))
                )
            }
            if (isEmpty) {
                item { EmptyMessage() }
            } else {
                items(expenses, key = { it.id }) { expense ->
                    ExpenseRow(expense = expense, onDelete = { onDeleteExpense(expense) })
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Sections
// ---------------------------------------------------------------------------

@Composable
fun TotalCard(totalUsd: Double) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        )
    ) {
        Column(modifier = Modifier.padding(dimensionResource(R.dimen.card_padding))) {
            Text(
                text = stringResource(R.string.month_total),
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(dimensionResource(R.dimen.small_spacing)))
            Text(
                text = stringResource(R.string.amount_usd, totalUsd),
                style = MaterialTheme.typography.displaySmall
            )
        }
    }
}

@Composable
fun CategoryCard(categoryTotals: List<Pair<String, Double>>) {
    val maxTotal = categoryTotals.maxOfOrNull { it.second } ?: 0.0

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(dimensionResource(R.dimen.card_padding))) {
            Text(
                text = stringResource(R.string.spending_by_category),
                style = MaterialTheme.typography.titleMedium
            )
            categoryTotals.forEach { (category, total) ->
                Spacer(modifier = Modifier.height(dimensionResource(R.dimen.item_spacing)))
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = category,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = stringResource(R.string.amount_usd, total),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Spacer(modifier = Modifier.height(dimensionResource(R.dimen.small_spacing)))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(dimensionResource(R.dimen.bar_height))
                        .clip(MaterialTheme.shapes.small)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(if (maxTotal > 0) (total / maxTotal).toFloat() else 0f)
                            .clip(MaterialTheme.shapes.small)
                            .background(MaterialTheme.colorScheme.primary)
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyMessage() {
    Card(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.no_expenses),
            style = MaterialTheme.typography.bodyLarge.copy(fontStyle = FontStyle.Italic),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(dimensionResource(R.dimen.card_padding))
        )
    }
}

@Composable
fun ExpenseRow(expense: Expense, onDelete: () -> Unit) {
    val dateFormatter = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM) }

    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = dimensionResource(R.dimen.card_padding),
                    top = dimensionResource(R.dimen.item_spacing),
                    bottom = dimensionResource(R.dimen.item_spacing)
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Leading circle with the category's first letter
            Box(
                modifier = Modifier
                    .size(dimensionResource(R.dimen.row_icon_size))
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = expense.category.take(1),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }

            Spacer(modifier = Modifier.width(dimensionResource(R.dimen.item_spacing)))

            Column(modifier = Modifier.weight(1f)) {
                Text(text = expense.category, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = expense.date.format(dateFormatter),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                expense.remark?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = formatAmount(expense.amount, expense.currency),
                style = MaterialTheme.typography.titleMedium
            )

            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = stringResource(R.string.delete_expense),
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
fun formatAmount(amount: Double, currency: String): String =
    if (currency == "KHR") stringResource(R.string.amount_khr, amount)
    else stringResource(R.string.amount_usd, amount)

// ---------------------------------------------------------------------------
// Previews
// ---------------------------------------------------------------------------

@Preview(name = "Light", showBackground = true)
@Preview(name = "Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun DashboardPreview() {
    ExpenseDashboardTheme(dynamicColor = false) {
        DashboardScreen(
            expenses = sampleExpenses(),
            snackbarHostState = remember { SnackbarHostState() },
            onAddExpense = {},
            onDeleteExpense = {}
        )
    }
}

@Preview(name = "Empty", showBackground = true)
@Composable
fun EmptyDashboardPreview() {
    ExpenseDashboardTheme(dynamicColor = false) {
        DashboardScreen(
            expenses = emptyList(),
            snackbarHostState = remember { SnackbarHostState() },
            onAddExpense = {},
            onDeleteExpense = {}
        )
    }
}

@Preview(name = "Khmer", showBackground = true, locale = "km")
@Composable
fun KhmerDashboardPreview() {
    ExpenseDashboardTheme(dynamicColor = false) {
        DashboardScreen(
            expenses = sampleExpenses(),
            snackbarHostState = remember { SnackbarHostState() },
            onAddExpense = {},
            onDeleteExpense = {}
        )
    }
}
