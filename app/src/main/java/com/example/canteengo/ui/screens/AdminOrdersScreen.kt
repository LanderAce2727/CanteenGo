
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
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.canteengo.ui.theme.CanteenGoTheme

private val OrdersPeach = Color(0xFFFFF0DC)
private val OrdersLightPeach = Color(0xFFFFE2C2)
private val OrdersOrange = Color(0xFFE87524)
private val OrdersDarkOrange = Color(0xFFB95319)
private val OrdersBrown = Color(0xFF60391F)
private val OrdersMutedBrown = Color(0xFF8A674F)
private val OrdersCream = Color(0xFFFFFAF4)

private data class AdminSampleOrder(
    val id: String,
    val customer: String,
    val items: String,
    val quantity: Int,
    val total: String,
    val date: String,
    val time: String,
    val status: String,
    val payment: String
)

@Composable
fun AdminOrdersScreen(
    onNavigate: (String) -> Unit = {}
) {

    // SAMPLE ORDERS - UI ONLY
    val orders = remember {
        listOf(
            AdminSampleOrder(
                id = "ORD-1001",
                customer = "Maria Santos",
                items = "Chicken Meal, Iced Coffee",
                quantity = 2,
                total = "₱130.00",
                date = "December 2, 2026",
                time = "10:15 AM",
                status = "Pending",
                payment = "Cash"
            ),
            AdminSampleOrder(
                id = "ORD-1002",
                customer = "John Reyes",
                items = "Special Pancit, Siomai Rice",
                quantity = 2,
                total = "₱105.00",
                date = "December 2, 2026",
                time = "10:20 AM",
                status = "Preparing",
                payment = "GCash"
            ),
            AdminSampleOrder(
                id = "ORD-1003",
                customer = "Angela Cruz",
                items = "Chicken Meal",
                quantity = 1,
                total = "₱85.00",
                date = "December 2, 2026",
                time = "10:25 AM",
                status = "Ready",
                payment = "Cash"
            ),
            AdminSampleOrder(
                id = "ORD-1004",
                customer = "Mark Dela Cruz",
                items = "Iced Coffee, Siomai Rice",
                quantity = 2,
                total = "₱90.00",
                date = "December 2, 2026",
                time = "10:30 AM",
                status = "Completed",
                payment = "GCash"
            ),
            AdminSampleOrder(
                id = "ORD-1005",
                customer = "Sofia Garcia",
                items = "Special Pancit",
                quantity = 1,
                total = "₱60.00",
                date = "December 2, 2026",
                time = "10:35 AM",
                status = "Pending",
                payment = "Cash"
            )
        )
    }

    var searchText by rememberSaveable {
        mutableStateOf("")
    }

    var selectedFilter by rememberSaveable {
        mutableStateOf("All")
    }

    var selectedOrder by remember {
        mutableStateOf<AdminSampleOrder?>(null)
    }

    val filters = listOf(
        "All",
        "Pending",
        "Preparing",
        "Ready",
        "Completed"
    )

    val filteredOrders = orders.filter { order ->
        val matchesSearch =
            order.id.contains(searchText, ignoreCase = true) ||
                    order.customer.contains(searchText, ignoreCase = true)

        val matchesFilter =
            selectedFilter == "All" ||
                    order.status == selectedFilter

        matchesSearch && matchesFilter
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OrdersPeach)
    ) {

        // SCROLLABLE CONTENT
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            // HEADER
            Column(
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    "CanteenGo Management",
                    color = OrdersMutedBrown,
                    style = MaterialTheme.typography.bodyMedium
                )

                Text(
                    "Order Management",
                    color = OrdersBrown,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    "View and monitor all customer orders.",
                    color = OrdersMutedBrown
                )
            }

            // SUMMARY CARDS
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Order Overview",
                    color = OrdersBrown,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OrdersSummaryCard(
                        title = "Total Orders",
                        value = orders.size.toString(),
                        modifier = Modifier.weight(1f)
                    )

                    OrdersSummaryCard(
                        title = "Pending",
                        value = orders.count {
                            it.status == "Pending"
                        }.toString(),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OrdersSummaryCard(
                        title = "Preparing",
                        value = orders.count {
                            it.status == "Preparing"
                        }.toString(),
                        modifier = Modifier.weight(1f)
                    )

                    OrdersSummaryCard(
                        title = "Ready",
                        value = orders.count {
                            it.status == "Ready"
                        }.toString(),
                        modifier = Modifier.weight(1f)
                    )

                    OrdersSummaryCard(
                        title = "Completed",
                        value = orders.count {
                            it.status == "Completed"
                        }.toString(),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // SEARCH BAR
            OutlinedTextField(
                value = searchText,
                onValueChange = {
                    searchText = it
                },
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text("Search order ID or customer...")
                },
                leadingIcon = {
                    Icon(
                        Icons.Outlined.Search,
                        contentDescription = "Search"
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = OrdersOrange,
                    unfocusedBorderColor = OrdersLightPeach
                )
            )

            // ORDER FILTERS
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Filter Orders",
                    color = OrdersBrown,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    modifier = Modifier.horizontalScroll(
                        rememberScrollState()
                    ),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    filters.forEach { filter ->
                        FilterChip(
                            selected = selectedFilter == filter,
                            onClick = {
                                selectedFilter = filter
                            },
                            label = {
                                Text(filter)
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = OrdersLightPeach,
                                selectedLabelColor = OrdersDarkOrange
                            )
                        )
                    }
                }
            }

            // ORDER LIST HEADER
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Customer Orders",
                    color = OrdersBrown,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    "${filteredOrders.size} orders",
                    color = OrdersMutedBrown,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            // ORDER LIST
            if (filteredOrders.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = OrdersCream
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Outlined.ReceiptLong,
                            contentDescription = null,
                            tint = OrdersMutedBrown,
                            modifier = Modifier.size(36.dp)
                        )

                        Text(
                            "No orders found",
                            color = OrdersBrown,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            "Try changing your search or filter.",
                            color = OrdersMutedBrown,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            } else {
                filteredOrders.forEach { order ->
                    AdminOrderManagementCard(
                        order = order,
                        onViewDetails = {
                            selectedOrder = order
                        }
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
        }

        // BOTTOM NAVIGATION
        AdminOrdersBottomNavigation(
            onNavigate = onNavigate
        )
    }

    // ORDER DETAILS MODAL
    selectedOrder?.let { order ->
        AlertDialog(
            onDismissRequest = {
                selectedOrder = null
            },
            title = {
                Text(
                    "Order Details",
                    color = OrdersBrown,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(
                        rememberScrollState()
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OrderDetailRow("Order ID", order.id)
                    OrderDetailRow("Customer", order.customer)
                    OrderDetailRow("Items", order.items)
                    OrderDetailRow("Quantity", "${order.quantity} item(s)")
                    OrderDetailRow("Total Amount", order.total)
                    OrderDetailRow("Date", order.date)
                    OrderDetailRow("Time", order.time)
                    OrderDetailRow("Payment Method", order.payment)

                    HorizontalDivider(color = OrdersLightPeach)

                    Text(
                        "Order Status",
                        color = OrdersMutedBrown,
                        style = MaterialTheme.typography.labelMedium
                    )

                    OrderStatusBadge(order.status)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        selectedOrder = null
                    }
                ) {
                    Text(
                        "Close",
                        color = OrdersDarkOrange
                    )
                }
            },
            containerColor = OrdersCream
        )
    }
}

// SUMMARY CARD
@Composable
private fun OrdersSummaryCard(
    title: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = OrdersCream
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                title,
                color = OrdersMutedBrown,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1
            )

            Text(
                value,
                color = OrdersDarkOrange,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// ORDER CARD
@Composable
private fun AdminOrderManagementCard(
    order: AdminSampleOrder,
    onViewDetails: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = OrdersCream
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        order.id,
                        color = OrdersDarkOrange,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )

                    Text(
                        order.customer,
                        color = OrdersBrown,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                OrderStatusBadge(order.status)
            }

            HorizontalDivider(color = OrdersLightPeach)

            Text(
                "Order Items",
                color = OrdersMutedBrown,
                style = MaterialTheme.typography.labelMedium
            )

            Text(
                order.items,
                color = OrdersBrown,
                style = MaterialTheme.typography.bodyMedium
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "${order.quantity} item(s)",
                    color = OrdersMutedBrown,
                    style = MaterialTheme.typography.bodySmall
                )

                Text(
                    order.total,
                    color = OrdersDarkOrange,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        order.date,
                        color = OrdersMutedBrown,
                        style = MaterialTheme.typography.bodySmall
                    )

                    Text(
                        order.time,
                        color = OrdersMutedBrown,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                OutlinedButton(
                    onClick = onViewDetails,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(
                        horizontal = 12.dp,
                        vertical = 6.dp
                    )
                ) {
                    Icon(
                        Icons.Outlined.Visibility,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )

                    Spacer(Modifier.width(5.dp))

                    Text("View Details")
                }
            }
        }
    }
}

// STATUS BADGE
@Composable
private fun OrderStatusBadge(status: String) {
    val backgroundColor = when (status) {
        "Pending" -> Color(0xFFFFE7C2)
        "Preparing" -> Color(0xFFE2E9FF)
        "Ready" -> Color(0xFFDDF1E0)
        "Completed" -> Color(0xFFE8E4DF)
        else -> OrdersLightPeach
    }

    val textColor = when (status) {
        "Pending" -> Color(0xFF9A5B13)
        "Preparing" -> Color(0xFF405A9C)
        "Ready" -> Color(0xFF397449)
        "Completed" -> Color(0xFF665B50)
        else -> OrdersDarkOrange
    }

    Surface(
        shape = RoundedCornerShape(50.dp),
        color = backgroundColor
    ) {
        Text(
            status,
            modifier = Modifier.padding(
                horizontal = 10.dp,
                vertical = 6.dp
            ),
            color = textColor,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold
        )
    }
}

// DETAIL ROW
@Composable
private fun OrderDetailRow(
    label: String,
    value: String
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            label,
            color = OrdersMutedBrown,
            style = MaterialTheme.typography.labelSmall
        )

        Text(
            value,
            color = OrdersBrown,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
    }
}

// BOTTOM NAVIGATION

@Composable
fun AdminOrdersBottomNavigation(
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
            colors = adminOrdersNavigationColors()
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
            colors = adminOrdersNavigationColors()
        )

        NavigationBarItem(
            selected = true,
            onClick = { onNavigate("Orders") },
            icon = {
                Icon(
                    Icons.Outlined.ReceiptLong,
                    contentDescription = "Orders"
                )
            },
            label = { Text("Orders") },
            colors = adminOrdersNavigationColors()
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
            colors = adminOrdersNavigationColors()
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
            colors = adminOrdersNavigationColors()
        )

        NavigationBarItem(
            selected = false,
            onClick = { onNavigate("Reports") },
            icon = {
                Icon(
                    Icons.Outlined.BarChart,
                    contentDescription = "Reports"
                )
            },
            label = { Text("Reports") },
            colors = adminOrdersNavigationColors()
        )
    }
}

@Composable
private fun adminOrdersNavigationColors() =
    NavigationBarItemDefaults.colors(
        selectedIconColor = Color(0xFFB95319),
        selectedTextColor = Color(0xFFB95319),
        indicatorColor = Color(0xFFFFE2C2),
        unselectedIconColor = Color(0xFF8A674F),
        unselectedTextColor = Color(0xFF8A674F)
    )


// PREVIEW
@Preview(
    name = "Admin Orders Management",
    showBackground = true,
    widthDp = 393,
    heightDp = 852
)
@Composable
private fun AdminOrdersPreview() {
    CanteenGoTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = OrdersPeach
        ) {
            AdminOrdersScreen()
        }
    }
}
