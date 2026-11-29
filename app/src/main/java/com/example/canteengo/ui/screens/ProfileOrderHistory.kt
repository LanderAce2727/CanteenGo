
package com.example.canteengo.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.canteengo.ui.theme.CanteenGoTheme

private val HistoryPeach = Color(0xFFFFF0DC)
private val HistoryLightPeach = Color(0xFFFFE2C2)
private val HistoryOrange = Color(0xFFE87524)
private val HistoryDarkOrange = Color(0xFFB95319)
private val HistoryBrown = Color(0xFF60391F)
private val HistoryMutedBrown = Color(0xFF8A674F)
private val HistoryCream = Color(0xFFFFFAF4)
private val HistoryGreen = Color(0xFF367747)
private val HistoryGreenBg = Color(0xFFE2F1E1)
private val HistoryRed = Color(0xFFB94C43)
private val HistoryRedBg = Color(0xFFFCE5E2)

private data class HistoryOrder(
    val orderId: String,
    val items: List<String>,
    val quantity: Int,
    val total: Double,
    val date: String,
    val paymentMethod: String,
    val status: String
)

@Composable
fun ProfileOrderHistoryScreen(
    onBack: () -> Unit = {}
) {
    var selectedFilter by remember { mutableStateOf("All") }
    var selectedOrder by remember { mutableStateOf<HistoryOrder?>(null) }

    // Sample order history
    val orders = remember {
        listOf(
            HistoryOrder(
                orderId = "#1024",
                items = listOf("Chicken Rice Meal", "Iced Tea"),
                quantity = 2,
                total = 130.00,
                date = "November 28, 2026 • 10:20 AM",
                paymentMethod = "Cash",
                status = "Completed"
            ),
            HistoryOrder(
                orderId = "#1020",
                items = listOf("Burger Meal"),
                quantity = 1,
                total = 95.00,
                date = "November 27, 2026 • 12:15 PM",
                paymentMethod = "Online Payment",
                status = "Completed"
            ),
            HistoryOrder(
                orderId = "#1018",
                items = listOf("Siomai Rice", "Bottled Water"),
                quantity = 2,
                total = 85.00,
                date = "November 26, 2026 • 11:45 AM",
                paymentMethod = "Cash",
                status = "Cancelled"
            ),
            HistoryOrder(
                orderId = "#1015",
                items = listOf("Pancake", "Hot Chocolate"),
                quantity = 2,
                total = 110.00,
                date = "November 25, 2026 • 8:10 AM",
                paymentMethod = "Online Payment",
                status = "Completed"
            )
        )
    }

    val filteredOrders = orders.filter {
        selectedFilter == "All" || it.status == selectedFilter
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HistoryPeach)
    ) {

        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.Outlined.ArrowBack,
                    contentDescription = "Back",
                    tint = HistoryBrown
                )
            }

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "My Orders",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = HistoryBrown
                )

                Text(
                    text = "Your order history",
                    style = MaterialTheme.typography.bodySmall,
                    color = HistoryMutedBrown
                )
            }

            Icon(
                imageVector = Icons.Outlined.History,
                contentDescription = null,
                tint = HistoryOrange,
                modifier = Modifier.size(28.dp)
            )
        }

        // Filter tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("All", "Completed", "Cancelled").forEach { filter ->

                val isSelected = selectedFilter == filter

                Box(
                    modifier = Modifier
                        .background(
                            color = if (isSelected)
                                HistoryOrange
                            else
                                HistoryLightPeach,
                            shape = RoundedCornerShape(50.dp)
                        )
                        .clickable {
                            selectedFilter = filter
                        }
                        .padding(horizontal = 15.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = filter,
                        color = if (isSelected)
                            Color.White
                        else
                            HistoryBrown,
                        fontWeight = if (isSelected)
                            FontWeight.SemiBold
                        else
                            FontWeight.Medium,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }

        // History list
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {

            if (filteredOrders.isEmpty()) {

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 90.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.History,
                            contentDescription = null,
                            tint = HistoryMutedBrown,
                            modifier = Modifier.size(64.dp)
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "No order history",
                            fontWeight = FontWeight.SemiBold,
                            color = HistoryBrown
                        )

                        Text(
                            text = "Your past orders will appear here.",
                            color = HistoryMutedBrown,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

            } else {

                filteredOrders.forEach { order ->

                    HistoryOrderCard(
                        order = order,
                        onViewDetails = {
                            selectedOrder = order
                        }
                    )
                }
            }
        }
    }

    // Order details dialog
    selectedOrder?.let { order ->

        AlertDialog(
            onDismissRequest = {
                selectedOrder = null
            },
            containerColor = HistoryCream,
            shape = RoundedCornerShape(24.dp),
            title = {
                Column {
                    Text(
                        text = "Order Details",
                        color = HistoryBrown,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = order.orderId,
                        color = HistoryMutedBrown,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(
                        rememberScrollState()
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {

                    // Status
                    HistoryStatusBadge(order.status)

                    // Items
                    Text(
                        text = "Order Items",
                        fontWeight = FontWeight.SemiBold,
                        color = HistoryBrown
                    )

                    order.items.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = item,
                                color = HistoryBrown
                            )
                        }
                    }

                    HorizontalDivider(color = HistoryLightPeach)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Total Quantity",
                            color = HistoryMutedBrown
                        )

                        Text(
                            text = "${order.quantity} items",
                            color = HistoryBrown,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Total Amount",
                            color = HistoryBrown,
                            fontWeight = FontWeight.SemiBold
                        )

                        Text(
                            text = "₱${"%.2f".format(order.total)}",
                            color = HistoryOrange,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    HorizontalDivider(color = HistoryLightPeach)

                    Text(
                        text = "Payment Method",
                        color = HistoryMutedBrown
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (order.paymentMethod == "Cash")
                                Icons.Outlined.Payments
                            else
                                Icons.Outlined.CreditCard,
                            contentDescription = null,
                            tint = HistoryOrange
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        Text(
                            text = order.paymentMethod,
                            color = HistoryBrown,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Text(
                        text = "Order Date",
                        color = HistoryMutedBrown
                    )

                    Text(
                        text = order.date,
                        color = HistoryBrown
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        selectedOrder = null
                    }
                ) {
                    Text(
                        text = "Close",
                        color = HistoryOrange,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        )
    }
}

@Composable
private fun HistoryOrderCard(
    order: HistoryOrder,
    onViewDetails: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = HistoryCream
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 2.dp
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {

            // Order number and status
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Order ${order.orderId}",
                    color = HistoryBrown,
                    fontWeight = FontWeight.Bold
                )

                HistoryStatusBadge(order.status)
            }

            // Items
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .background(
                            HistoryLightPeach,
                            RoundedCornerShape(14.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ShoppingBag,
                        contentDescription = null,
                        tint = HistoryOrange,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = order.items.first(),
                        color = HistoryBrown,
                        fontWeight = FontWeight.SemiBold
                    )

                    if (order.items.size > 1) {
                        Text(
                            text = "+ ${order.items.size - 1} more item(s)",
                            color = HistoryMutedBrown,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    Text(
                        text = "${order.quantity} items",
                        color = HistoryMutedBrown,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Text(
                    text = "₱${"%.2f".format(order.total)}",
                    color = HistoryOrange,
                    fontWeight = FontWeight.Bold
                )
            }

            // Date
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.CalendarToday,
                    contentDescription = null,
                    tint = HistoryMutedBrown,
                    modifier = Modifier.size(16.dp)
                )

                Spacer(modifier = Modifier.width(6.dp))

                Text(
                    text = order.date,
                    color = HistoryMutedBrown,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            // Payment
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (order.paymentMethod == "Cash")
                        Icons.Outlined.Payments
                    else
                        Icons.Outlined.CreditCard,
                    contentDescription = null,
                    tint = HistoryOrange,
                    modifier = Modifier.size(18.dp)
                )

                Spacer(modifier = Modifier.width(6.dp))

                Text(
                    text = "Payment: ${order.paymentMethod}",
                    color = HistoryBrown,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            HorizontalDivider(
                color = HistoryLightPeach
            )

            // Details button
            OutlinedButton(
                onClick = onViewDetails,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = HistoryOrange
                ),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    HistoryOrange
                )
            ) {
                Icon(
                    imageVector = Icons.Outlined.ReceiptLong,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )

                Spacer(modifier = Modifier.width(6.dp))

                Text(
                    text = "View Order Details",
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun HistoryStatusBadge(
    status: String
) {
    val isCompleted = status == "Completed"

    Box(
        modifier = Modifier
            .background(
                color = if (isCompleted)
                    HistoryGreenBg
                else
                    HistoryRedBg,
                shape = RoundedCornerShape(50.dp)
            )
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = if (isCompleted)
                    Icons.Outlined.CheckCircleOutline
                else
                    Icons.Outlined.Cancel,
                contentDescription = null,
                tint = if (isCompleted)
                    HistoryGreen
                else
                    HistoryRed,
                modifier = Modifier.size(14.dp)
            )

            Text(
                text = status,
                color = if (isCompleted)
                    HistoryGreen
                else
                    HistoryRed,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun ProfileOrderHistoryPreview() {
    CanteenGoTheme {
        ProfileOrderHistoryScreen()
    }
}
