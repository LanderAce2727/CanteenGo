
package com.example.canteengo.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp

private val StallsPeach = Color(0xFFFFF0DC)
private val StallsLightPeach = Color(0xFFFFE2C2)
private val StallsOrange = Color(0xFFE87524)
private val StallsDarkOrange = Color(0xFFB95319)
private val StallsBrown = Color(0xFF60391F)
private val StallsMutedBrown = Color(0xFF8A674F)
private val StallsCream = Color(0xFFFFFAF4)

private data class AdminStallRegistration(
    val id: String,
    val name: String,
    val owner: String,
    val category: String,
    val contact: String,
    val dateRegistered: String,
    val status: String
)

@Composable
fun AdminStallsScreen(
    onNavigate: (String) -> Unit = {}
) {
    // SAMPLE REGISTRATIONS - UI ONLY
    val registrations = remember {
        mutableStateListOf(
            AdminStallRegistration(
                id = "REG-001",
                name = "Tasty Corner",
                owner = "Maria Santos",
                category = "Meals",
                contact = "09123456789",
                dateRegistered = "December 1, 2026",
                status = "Pending"
            ),
            AdminStallRegistration(
                id = "REG-002",
                name = "Coffee Haven",
                owner = "John Reyes",
                category = "Drinks",
                contact = "09987654321",
                dateRegistered = "December 1, 2026",
                status = "Pending"
            ),
            AdminStallRegistration(
                id = "REG-003",
                name = "Snack Station",
                owner = "Angela Cruz",
                category = "Snacks",
                contact = "09112223344",
                dateRegistered = "November 29, 2026",
                status = "Approved"
            ),
            AdminStallRegistration(
                id = "REG-004",
                name = "Pancit House",
                owner = "Mark Garcia",
                category = "Meals",
                contact = "09223334455",
                dateRegistered = "November 28, 2026",
                status = "Rejected"
            )
        )
    }

    var searchText by remember {
        mutableStateOf("")
    }

    var selectedStatus by remember { mutableStateOf("Pending") }

    val pendingRegistrations = registrations.filter {
        it.status == "Pending" &&
                (
                        it.name.contains(searchText, ignoreCase = true) ||
                                it.owner.contains(searchText, ignoreCase = true)
                        )
    }

    val approvedRegistrations = registrations.filter {
        it.status == "Approved" &&
                (
                        it.name.contains(searchText, ignoreCase = true) ||
                                it.owner.contains(searchText, ignoreCase = true)
                        )
    }

    val rejectedRegistrations = registrations.filter {
        it.status == "Rejected" &&
                (
                        it.name.contains(searchText, ignoreCase = true) ||
                                it.owner.contains(searchText, ignoreCase = true)
                        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StallsPeach)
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
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "CanteenGo Management",
                    color = StallsMutedBrown,
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    "Stall Registrations",
                    color = StallsBrown,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            // STATUS TABS WITH COUNTS
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Pending", "Approved", "Rejected").forEach { status ->
                    FilterChip(
                        selected = selectedStatus == status,
                        onClick = { selectedStatus = status },
                        modifier = Modifier.weight(1f),
                        label = {
                            Text(
                                "$status (${registrations.count { it.status == status }})",
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontSize = 12.sp
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = StallsLightPeach,
                            selectedLabelColor = StallsDarkOrange
                        )
                    )
                }
            }

            // SEARCH
            OutlinedTextField(
                value = searchText,
                onValueChange = { searchText = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search stall or owner...") },
                leadingIcon = {
                    Icon(
                        Icons.Outlined.Storefront,
                        contentDescription = "Search registrations"
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = StallsOrange,
                    unfocusedBorderColor = StallsLightPeach,
                    focusedTextColor = StallsBrown,
                    unfocusedTextColor = StallsBrown
                )
            )

            // ONLY THE SELECTED STATUS IS SHOWN
            fun setStatus(id: String, status: String) {
                val index = registrations.indexOfFirst { it.id == id }
                if (index >= 0) {
                    registrations[index] = registrations[index].copy(status = status)
                }
            }

            val visible = when (selectedStatus) {
                "Approved" -> approvedRegistrations
                "Rejected" -> rejectedRegistrations
                else -> pendingRegistrations
            }

            if (visible.isEmpty()) {
                EmptyStallSection(
                    message = when (selectedStatus) {
                        "Approved" -> "No approved stalls yet."
                        "Rejected" -> "No rejected registrations."
                        else -> "No pending registrations."
                    }
                )
            } else {
                visible.forEach { stall ->
                    if (selectedStatus == "Pending") {
                        PendingStallCard(
                            stall = stall,
                            onApprove = { setStatus(stall.id, "Approved") },
                            onReject = { setStatus(stall.id, "Rejected") }
                        )
                    } else {
                        ReviewedStallCard(stall = stall)
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // PENDING REGISTRATIONS
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Pending Registrations",
                        color = StallsBrown,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )

                    StallCountBadge(
                        count = pendingRegistrations.size,
                        status = "Pending"
                    )
                }

                Text(
                    "Review these applications and choose whether to approve or reject them.",
                    color = StallsMutedBrown,
                    style = MaterialTheme.typography.bodySmall
                )

                if (pendingRegistrations.isEmpty()) {
                    EmptyStallSection(
                        message = "No pending registrations."
                    )
                } else {
                    pendingRegistrations.forEach { stall ->
                        PendingStallCard(
                            stall = stall,
                            onApprove = {
                                val index = registrations.indexOfFirst {
                                    it.id == stall.id
                                }

                                if (index >= 0) {
                                    registrations[index] =
                                        registrations[index].copy(
                                            status = "Approved"
                                        )
                                }
                            },
                            onReject = {
                                val index = registrations.indexOfFirst {
                                    it.id == stall.id
                                }

                                if (index >= 0) {
                                    registrations[index] =
                                        registrations[index].copy(
                                            status = "Rejected"
                                        )
                                }
                            }
                        )
                    }
                }
            }

            HorizontalDivider(color = StallsLightPeach)

            // APPROVED STALLS
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Approved Stalls",
                        color = StallsBrown,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    StallCountBadge(
                        count = approvedRegistrations.size,
                        status = "Approved"
                    )
                }

                Text(
                    "These stall registrations have been approved by the admin.",
                    color = StallsMutedBrown,
                    style = MaterialTheme.typography.titleMedium,
                )

                if (approvedRegistrations.isEmpty()) {
                    EmptyStallSection(
                        message = "No approved stalls yet."
                    )
                } else {
                    approvedRegistrations.forEach { stall ->
                        ReviewedStallCard(stall = stall)
                    }
                }
            }

            HorizontalDivider(color = StallsLightPeach)

            // REJECTED REGISTRATIONS
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Rejected Registrations",
                        color = StallsBrown,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    StallCountBadge(
                        count = rejectedRegistrations.size,
                        status = "Rejected"
                    )
                }

                if (rejectedRegistrations.isEmpty()) {
                    EmptyStallSection(
                        message = "No rejected registrations."
                    )
                } else {
                    rejectedRegistrations.forEach { stall ->
                        ReviewedStallCard(stall = stall)
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
        }

        // BOTTOM NAVIGATION
        AdminStallsBottomNavigation(
            onNavigate = onNavigate
        )
    }
}

// SUMMARY CARD
@Composable
private fun StallsSummaryCard(
    title: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = StallsCream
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
                color = StallsMutedBrown,
                style = MaterialTheme.typography.labelSmall
            )

            Text(
                value,
                color = StallsDarkOrange,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// PENDING REGISTRATION CARD
@Composable
private fun PendingStallCard(
    stall: AdminStallRegistration,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = StallsCream
        )
    ) {
        Column(
            modifier = Modifier.padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        stall.name,
                        color = StallsBrown,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )

                    Text(
                        stall.id,
                        color = StallsMutedBrown,
                        style = MaterialTheme.typography.labelSmall
                    )
                }

                StallStatusBadge("Pending")
            }

            HorizontalDivider(color = StallsLightPeach)

            StallInfoRow(
                label = "Owner",
                value = stall.owner
            )

            StallInfoRow(
                label = "Food Category",
                value = stall.category
            )

            StallInfoRow(
                label = "Contact Number",
                value = stall.contact
            )

            StallInfoRow(
                label = "Date Registered",
                value = stall.dateRegistered
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onReject,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = Color(0xFFB84235)
                    ),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        Color(0xFFB84235)
                    )
                ) {
                    Icon(
                        Icons.Outlined.Cancel,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )

                    Spacer(Modifier.width(5.dp))

                    Text("Reject")
                }

                Button(
                    onClick = onApprove,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StallsOrange
                    )
                ) {
                    Icon(
                        Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )

                    Spacer(Modifier.width(5.dp))

                    Text("Approve")
                }
            }
        }
    }
}

// APPROVED / REJECTED CARD
@Composable
private fun ReviewedStallCard(
    stall: AdminStallRegistration
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = StallsCream
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        stall.name,
                        color = StallsBrown,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )

                    Text(
                        stall.id,
                        color = StallsMutedBrown,
                        style = MaterialTheme.typography.labelSmall
                    )
                }

                StallStatusBadge(stall.status)
            }

            HorizontalDivider(color = StallsLightPeach)

            StallInfoRow(
                label = "Owner",
                value = stall.owner
            )

            StallInfoRow(
                label = "Category",
                value = stall.category
            )
        }
    }
}

// STALL INFORMATION ROW
@Composable
private fun StallInfoRow(
    label: String,
    value: String
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            label,
            color = StallsMutedBrown,
            style = MaterialTheme.typography.labelSmall
        )

        Text(
            value,
            color = StallsBrown,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

// STATUS BADGE
@Composable
private fun StallStatusBadge(status: String) {
    val backgroundColor = when (status) {
        "Approved" -> Color(0xFFE3F1DF)
        "Pending" -> Color(0xFFFFE7C2)
        "Rejected" -> Color(0xFFFFE0DC)
        else -> StallsLightPeach
    }

    val textColor = when (status) {
        "Approved" -> Color(0xFF477849)
        "Pending" -> Color(0xFF9A5B13)
        "Rejected" -> Color(0xFFB84235)
        else -> StallsDarkOrange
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

// COUNT BADGE
@Composable
private fun StallCountBadge(
    count: Int,
    status: String
) {
    val color = when (status) {
        "Approved" -> Color(0xFF477849)
        "Rejected" -> Color(0xFFB84235)
        else -> Color(0xFF9A5B13)
    }

    val background = when (status) {
        "Approved" -> Color(0xFFE3F1DF)
        "Rejected" -> Color(0xFFFFE0DC)
        else -> Color(0xFFFFE7C2)
    }

    Surface(
        shape = RoundedCornerShape(50.dp),
        color = background
    ) {
        Text(
            count.toString(),
            modifier = Modifier.padding(
                horizontal = 11.dp,
                vertical = 5.dp
            ),
            color = color,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.labelMedium
        )
    }
}

// EMPTY SECTION
@Composable
private fun EmptyStallSection(
    message: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = StallsCream
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                Icons.Outlined.Storefront,
                contentDescription = null,
                tint = StallsMutedBrown,
                modifier = Modifier.size(30.dp)
            )

            Spacer(Modifier.height(8.dp))

            Text(
                message,
                color = StallsMutedBrown,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

// BOTTOM NAVIGATION
@Composable
fun AdminStallsBottomNavigation(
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
            colors = adminStallsNavigationColors()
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
            colors = adminStallsNavigationColors()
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
            colors = adminStallsNavigationColors()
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
            colors = adminStallsNavigationColors()
        )

        NavigationBarItem(
            selected = true,
            onClick = { onNavigate("Stalls") },
            icon = {
                Icon(
                    Icons.Outlined.Storefront,
                    contentDescription = "Stalls"
                )
            },
            label = { Text("Stalls") },
            colors = adminStallsNavigationColors()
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
            colors = adminStallsNavigationColors()
        )
    }
}

@Composable
private fun adminStallsNavigationColors() =
    NavigationBarItemDefaults.colors(
        selectedIconColor = StallsDarkOrange,
        selectedTextColor = StallsDarkOrange,
        indicatorColor = StallsLightPeach,
        unselectedIconColor = StallsBrown,
        unselectedTextColor = StallsBrown
    )

// PREVIEW
@Preview(
    name = "Admin Stall Registrations",
    showBackground = true,
    widthDp = 393,
    heightDp = 852
)
@Composable
private fun AdminStallsPreview() {
    CanteenGoTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = StallsPeach
        ) {
            AdminStallsScreen()
        }
    }
}
