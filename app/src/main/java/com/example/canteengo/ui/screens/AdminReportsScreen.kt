
package com.example.canteengo.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.canteengo.ui.theme.CanteenGoTheme
import com.example.canteengo.data.Order
import com.example.canteengo.data.OrderStatus
import com.example.canteengo.data.php
import androidx.compose.foundation.text.selection.SelectionContainer

private val ReportsPeach = Color(0xFFFFF0DC)
private val ReportsLightPeach = Color(0xFFFFE2C2)
private val ReportsOrange = Color(0xFFE87524)
private val ReportsDarkOrange = Color(0xFFB95319)
private val ReportsBrown = Color(0xFF60391F)
private val ReportsMutedBrown = Color(0xFF8A674F)
private val ReportsCream = Color(0xFFFFFAF4)

private data class TopSellingItem(
    val name: String,
    val category: String,
    val quantity: Int,
    val sales: String
)

@Composable
fun AdminReportsScreen(
    onNavigate: (String) -> Unit = {},
    orders: List<Order> = emptyList(),
    isDemo: Boolean = true,
    report: String = "",
    onReport: (String) -> Unit = {},
    integrationsEnabled: Boolean = false,
    integrationOutput: String = "",
    onIntegration: (String) -> Unit = {},
    onDailyReport: (String, String) -> Unit = { _, _ -> }
) {
    var selectedPeriod by remember {
        mutableStateOf(if (isDemo) "Daily" else "All recorded")
    }

    val demoTopSellingItems = remember {
        listOf(
            TopSellingItem(
                "Chicken Rice",
                "Meals",
                45,
                "₱4,500"
            ),
            TopSellingItem(
                "Iced Coffee",
                "Drinks",
                38,
                "₱2,280"
            ),
            TopSellingItem(
                "Pancit Canton",
                "Meals",
                30,
                "₱2,100"
            ),
            TopSellingItem(
                "French Fries",
                "Snacks",
                25,
                "₱1,250"
            )
        )
    }

    val completed = orders.filter { it.status == OrderStatus.COMPLETED }
    val collectedValue = php(completed.sumOf { it.totalCentavos })
    val topSellingItems = if (isDemo) demoTopSellingItems else completed.flatMap { it.items }
        .groupBy { it.food.id }.values.sortedByDescending { lines -> lines.sumOf { it.quantity } }
        .take(4).map { lines ->
            TopSellingItem(lines.first().food.name, lines.first().food.category,
                lines.sumOf { it.quantity }, php(lines.sumOf { it.totalCentavos }))
        }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ReportsPeach)
    ) {

        // SCROLLABLE CONTENT
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {

            // HEADER
            Column(
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    "CanteenGo Management",
                    color = ReportsMutedBrown,
                    style = MaterialTheme.typography.bodyMedium
                )

                Text(
                    "Reports Overview",
                    color = ReportsBrown,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    "Monitor sales, orders, and popular food items.",
                    color = ReportsMutedBrown
                )
            }

            // PERIOD FILTER
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                (if (isDemo) listOf("Daily", "Weekly", "Monthly") else listOf("All recorded")).forEach { period ->
                    FilterChip(
                        selected = selectedPeriod == period,
                        onClick = { selectedPeriod = period },
                        modifier = Modifier.weight(1f),
                        label = {
                            Text(
                                period,
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ReportsLightPeach,
                            selectedLabelColor = ReportsDarkOrange
                        )
                    )
                }
            }

            // SALES AND ORDER SUMMARY
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Performance Summary",
                    color = ReportsBrown,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleLarge
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ReportsSummaryCard(
                        title = if (isDemo) "Total Sales" else "Collected value",
                        value = if (!isDemo) collectedValue else when (selectedPeriod) {
                            "Weekly" -> "₱48,250"
                            "Monthly" -> "₱185,600"
                            else -> "₱12,500"
                        },
                        icon = {
                            Icon(
                                Icons.Outlined.TrendingUp,
                                contentDescription = null,
                                tint = ReportsDarkOrange
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )

                    ReportsSummaryCard(
                        title = "Total Orders",
                        value = if (!isDemo) orders.size.toString() else when (selectedPeriod) {
                            "Weekly" -> "720"
                            "Monthly" -> "2,840"
                            else -> "185"
                        },
                        icon = {
                            Icon(
                                Icons.Outlined.ShoppingBag,
                                contentDescription = null,
                                tint = ReportsDarkOrange
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ReportsSummaryCard(
                        title = "Completed",
                        value = if (!isDemo) completed.size.toString() else when (selectedPeriod) {
                            "Weekly" -> "610"
                            "Monthly" -> "2,400"
                            else -> "150"
                        },
                        icon = {
                            Icon(
                                Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = Color(0xFF477849)
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )

                    ReportsSummaryCard(
                        title = if (isDemo) "Cancelled" else "Awaiting pickup",
                        value = if (!isDemo) (orders.size - completed.size).toString() else when (selectedPeriod) {
                            "Weekly" -> "35"
                            "Monthly" -> "120"
                            else -> "10"
                        },
                        icon = {
                            Icon(
                                Icons.Outlined.Cancel,
                                contentDescription = null,
                                tint = Color(0xFFB84235)
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // SALES CHART
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    if (isDemo) "Sales Summary" else "Order activity",
                    color = ReportsBrown,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleLarge
                )

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = ReportsCream
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            if (!isDemo) "Collected order value" else when (selectedPeriod) {
                                "Weekly" -> "Weekly Sales"
                                "Monthly" -> "Monthly Sales"
                                else -> "Today's Sales"
                            },
                            color = ReportsBrown,
                            fontWeight = FontWeight.SemiBold
                        )

                        Text(
                            if (!isDemo) collectedValue else when (selectedPeriod) {
                                "Weekly" -> "₱48,250"
                                "Monthly" -> "₱185,600"
                                else -> "₱12,500"
                            },
                            color = ReportsDarkOrange,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )

                        val chartValues = if (!isDemo) {
                            val counts = OrderStatus.entries.map { status -> orders.count { it.status == status } }
                            val maximum = counts.maxOrNull()?.coerceAtLeast(1) ?: 1
                            counts.map { it * 100 / maximum }
                        } else when (selectedPeriod) {
                            "Weekly" -> listOf(35, 55, 45, 75, 60, 90, 70)
                            "Monthly" -> listOf(45, 65, 55, 80, 70, 95, 85)
                            else -> listOf(30, 55, 40, 75, 60, 90, 68)
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(125.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            chartValues.forEachIndexed { index, value ->
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Bottom
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height((value * 1.05f).dp)
                                            .background(
                                                if (index == chartValues.lastIndex) {
                                                    ReportsDarkOrange
                                                } else {
                                                    ReportsLightPeach
                                                },
                                                RoundedCornerShape(
                                                    topStart = 6.dp,
                                                    topEnd = 6.dp
                                                )
                                            )
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            val labels = if (!isDemo) listOf("Placed", "Preparing", "Ready", "Collected") else when (selectedPeriod) {
                                "Weekly" -> listOf(
                                    "Mon", "Tue", "Wed", "Thu",
                                    "Fri", "Sat", "Sun"
                                )
                                "Monthly" -> listOf(
                                    "W1", "W2", "W3", "W4",
                                    "W5", "W6", "W7"
                                )
                                else -> listOf(
                                    "8AM", "9AM", "10AM", "11AM",
                                    "12PM", "1PM", "2PM"
                                )
                            }

                            labels.forEach { label ->
                                Text(
                                    label,
                                    color = ReportsMutedBrown,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }

                        Text(
                            if (isDemo) "Sample sales data for display purposes." else "Bars show recorded orders by status. Use daily summaries for payment-date sales.",
                            color = ReportsMutedBrown,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }

            // TOP SELLING ITEMS
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Top Selling Items",
                    color = ReportsBrown,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleLarge
                )

                topSellingItems.forEachIndexed { index, item ->
                    TopSellingItemCard(
                        rank = index + 1,
                        item = item
                    )
                }
            }

            if (!isDemo) {
                Text("Order report exports", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("json", "csv", "xml").forEach { format ->
                        OutlinedButton(onClick = { onReport(format) }, modifier = Modifier.weight(1f)) {
                            Text(format.uppercase())
                        }
                    }
                }
                if (report.isNotBlank()) SelectionContainer {
                    Text(report, modifier = Modifier.heightIn(max = 300.dp).verticalScroll(rememberScrollState()))
                }
            }
            if (integrationsEnabled) IntegrationPanel(integrationOutput, onIntegration, onDailyReport)
            Spacer(Modifier.height(8.dp))
        }

        // BOTTOM NAVIGATION
        AdminReportsBottomNavigation(
            onNavigate = onNavigate
        )
    }
}

// SUMMARY CARD
@Composable
private fun ReportsSummaryCard(
    title: String,
    value: String,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = ReportsCream
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            icon()

            Text(
                title,
                color = ReportsMutedBrown,
                style = MaterialTheme.typography.labelSmall
            )

            Text(
                value,
                color = ReportsDarkOrange,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// TOP SELLING ITEM CARD
@Composable
private fun TopSellingItemCard(
    rank: Int,
    item: TopSellingItem
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = ReportsCream
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                modifier = Modifier.size(38.dp),
                shape = RoundedCornerShape(12.dp),
                color = ReportsLightPeach
            ) {
                Box(
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "#$rank",
                        color = ReportsDarkOrange,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    item.name,
                    color = ReportsBrown,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    "${item.category} • ${item.quantity} orders",
                    color = ReportsMutedBrown,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Text(
                item.sales,
                color = ReportsDarkOrange,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

// BOTTOM NAVIGATION
@Composable
fun AdminReportsBottomNavigation(
    onNavigate: (String) -> Unit
) {
    NavigationBar(
        containerColor = Color(0xFFFFFAF4),
        tonalElevation = 0.dp,
        modifier = Modifier.height(64.dp)
    ) {
        NavigationBarItem(
            selected = false,
            onClick = { onNavigate("Dashboard") },
            icon = {
                Icon(
                    Icons.Outlined.Home,
                    contentDescription = "Home"
                )
            },
            label = { Text("Home") },
            colors = adminReportsNavigationColors()
        )

        NavigationBarItem(
            selected = false,
            onClick = { onNavigate("Menu") },
            icon = {
                Icon(
                    Icons.Outlined.Restaurant,
                    contentDescription = "Menu"
                )
            },
            label = { Text("Menu") },
            colors = adminReportsNavigationColors()
        )

        NavigationBarItem(
            selected = false,
            onClick = { onNavigate("Orders") },
            icon = {
                Icon(
                    Icons.Outlined.ReceiptLong,
                    contentDescription = "Orders"
                )
            },
            label = { Text("Orders") },
            colors = adminReportsNavigationColors()
        )

        NavigationBarItem(
            selected = false,
            onClick = { onNavigate("Staff") },
            icon = {
                Icon(
                    Icons.Outlined.Person,
                    contentDescription = "Staff"
                )
            },
            label = { Text("Staff") },
            colors = adminReportsNavigationColors()
        )

        NavigationBarItem(
            selected = false,
            onClick = { onNavigate("Stalls") },
            icon = {
                Icon(
                    Icons.Outlined.Storefront,
                    contentDescription = "Stalls"
                )
            },
            label = { Text("Stalls") },
            colors = adminReportsNavigationColors()
        )

        NavigationBarItem(
            selected = true,
            onClick = { onNavigate("Reports") },
            icon = {
                Icon(
                    Icons.Outlined.BarChart,
                    contentDescription = "Reports"
                )
            },
            label = { Text("Reports") },
            colors = adminReportsNavigationColors()
        )
    }
}

@Composable
private fun adminReportsNavigationColors() =
    NavigationBarItemDefaults.colors(
        selectedIconColor = ReportsDarkOrange,
        selectedTextColor = ReportsDarkOrange,
        indicatorColor = ReportsLightPeach,
        unselectedIconColor = ReportsBrown,
        unselectedTextColor = ReportsBrown
    )

// PREVIEW
@Preview(
    name = "Admin Reports",
    showBackground = true,
    widthDp = 393,
    heightDp = 852
)
@Composable
private fun AdminReportsPreview() {
    CanteenGoTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = ReportsPeach
        ) {
            AdminReportsScreen()
        }
    }
}
