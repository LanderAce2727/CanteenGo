
package com.example.canteengo.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.Search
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
import androidx.compose.material.icons.outlined.ArrowDropDown


private val StaffPeach = Color(0xFFFFF0DC)
private val StaffLightPeach = Color(0xFFFFE2C2)
private val StaffOrange = Color(0xFFE87524)
private val StaffDarkOrange = Color(0xFFB95319)
private val StaffBrown = Color(0xFF60391F)
private val StaffMutedBrown = Color(0xFF8A674F)
private val StaffCream = Color(0xFFFFFAF4)

private data class AdminStaffMember(
    val id: String,
    val name: String,
    val role: String,
    val email: String,
    val phone: String,
    val isActive: Boolean
)

@Composable
fun AdminStaffScreen(
    onNavigate: (String) -> Unit = {}
) {

    // SAMPLE STAFF MEMBERS - UI ONLY
    val staffMembers = remember {
        mutableStateListOf(
            AdminStaffMember(
                id = "STF-001",
                name = "Alex Santos",
                role = "Cashier",
                email = "alex@example.com",
                phone = "09123456789",
                isActive = true
            ),
            AdminStaffMember(
                id = "STF-002",
                name = "Jamie Reyes",
                role = "Food Handler",
                email = "jamie@example.com",
                phone = "09987654321",
                isActive = true
            ),
            AdminStaffMember(
                id = "STF-003",
                name = "Taylor Cruz",
                role = "Kitchen Staff",
                email = "taylor@example.com",
                phone = "09112223344",
                isActive = false
            )
        )
    }

    var searchText by rememberSaveable {
        mutableStateOf("")
    }

    var selectedFilter by rememberSaveable {
        mutableStateOf("All")
    }

    var showDialog by rememberSaveable {
        mutableStateOf(false)
    }

    var editingStaffId by rememberSaveable {
        mutableStateOf<String?>(null)
    }

    var deleteStaffId by rememberSaveable {
        mutableStateOf<String?>(null)
    }

    var staffName by rememberSaveable {
        mutableStateOf("")
    }

    var staffRole by rememberSaveable {
        mutableStateOf("Cashier")
    }

    var staffEmail by rememberSaveable {
        mutableStateOf("")
    }

    var staffPhone by rememberSaveable {
        mutableStateOf("")
    }

    var staffActive by rememberSaveable {
        mutableStateOf(true)
    }

    val roles = listOf(
        "Cashier",
        "Food Handler",
        "Kitchen Staff",
        "Service Crew"
    )

    val filters = listOf(
        "All",
        "Active",
        "Inactive"
    )

    val filteredStaff = staffMembers.filter { staff ->
        val matchesSearch =
            staff.name.contains(searchText, ignoreCase = true) ||
                    staff.id.contains(searchText, ignoreCase = true) ||
                    staff.role.contains(searchText, ignoreCase = true)

        val matchesFilter = when (selectedFilter) {
            "Active" -> staff.isActive
            "Inactive" -> !staff.isActive
            else -> true
        }

        matchesSearch && matchesFilter
    }

    fun openAddDialog() {
        editingStaffId = null
        staffName = ""
        staffRole = "Cashier"
        staffEmail = ""
        staffPhone = ""
        staffActive = true
        showDialog = true
    }

    fun openEditDialog(staff: AdminStaffMember) {
        editingStaffId = staff.id
        staffName = staff.name
        staffRole = staff.role
        staffEmail = staff.email
        staffPhone = staff.phone
        staffActive = staff.isActive
        showDialog = true
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StaffPeach)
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
                    color = StaffMutedBrown,
                    style = MaterialTheme.typography.bodyMedium
                )

                Text(
                    "Staff Management",
                    color = StaffBrown,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    "Manage your canteen staff members.",
                    color = StaffMutedBrown
                )
            }

            // SUMMARY CARDS
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Staff Overview",
                    color = StaffBrown,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StaffSummaryCard(
                        title = "Total Staff",
                        value = staffMembers.size.toString(),
                        modifier = Modifier.weight(1f)
                    )

                    StaffSummaryCard(
                        title = "Active",
                        value = staffMembers.count {
                            it.isActive
                        }.toString(),
                        modifier = Modifier.weight(1f)
                    )

                    StaffSummaryCard(
                        title = "Inactive",
                        value = staffMembers.count {
                            !it.isActive
                        }.toString(),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // ADD STAFF BUTTON
            Button(
                onClick = {
                    openAddDialog()
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = StaffOrange
                )
            ) {
                Icon(
                    Icons.Outlined.Add,
                    contentDescription = null
                )

                Spacer(Modifier.width(8.dp))

                Text("Add New Staff")
            }

            // SEARCH
            OutlinedTextField(
                value = searchText,
                onValueChange = {
                    searchText = it
                },
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text("Search staff name, ID, or role...")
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
                    focusedBorderColor = StaffOrange,
                    unfocusedBorderColor = StaffLightPeach
                )
            )

            // FILTERS
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Filter Staff",
                    color = StaffBrown,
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
                                selectedContainerColor = StaffLightPeach,
                                selectedLabelColor = StaffDarkOrange
                            )
                        )
                    }
                }
            }

            // STAFF LIST HEADER
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Staff Members",
                    color = StaffBrown,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    "${filteredStaff.size} members",
                    color = StaffMutedBrown,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            // STAFF LIST
            if (filteredStaff.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = StaffCream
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
                            Icons.Outlined.Person,
                            contentDescription = null,
                            tint = StaffMutedBrown,
                            modifier = Modifier.size(36.dp)
                        )

                        Text(
                            "No staff members found.",
                            color = StaffBrown,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            "Try changing your search or filter.",
                            color = StaffMutedBrown,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            } else {
                filteredStaff.forEach { staff ->
                    AdminStaffCard(
                        staff = staff,
                        onEdit = {
                            openEditDialog(staff)
                        },
                        onDelete = {
                            deleteStaffId = staff.id
                        }
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
        }

        // BOTTOM NAVIGATION
        AdminStaffBottomNavigation(
            onNavigate = onNavigate
        )
    }

    // ADD / EDIT STAFF DIALOG
    if (showDialog) {
        AlertDialog(
            onDismissRequest = {
                showDialog = false
            },
            title = {
                Text(
                    if (editingStaffId == null) {
                        "Add New Staff"
                    } else {
                        "Edit Staff"
                    },
                    color = StaffBrown,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(
                        rememberScrollState()
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {

                    OutlinedTextField(
                        value = staffName,
                        onValueChange = {
                            staffName = it
                        },
                        label = {
                            Text("Full Name")
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )


// ROLE DROPDOWN
                    var roleExpanded by remember {
                        mutableStateOf(false)
                    }

                    Box(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = staffRole,
                            onValueChange = {},
                            readOnly = true,
                            label = {
                                Text("Staff Role")
                            },
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.ArrowDropDown,
                                    contentDescription = "Select staff role"
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = StaffOrange,
                                unfocusedBorderColor = StaffLightPeach
                            )
                        )

                        // Invisible clickable layer to open the dropdown
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .padding(end = 40.dp)
                        ) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Transparent),
                                color = Color.Transparent,
                                onClick = {
                                    roleExpanded = true
                                }
                            ) {}
                        }

                        DropdownMenu(
                            expanded = roleExpanded,
                            onDismissRequest = {
                                roleExpanded = false
                            },
                            modifier = Modifier.background(StaffCream)
                        ) {
                            roles.forEach { role ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            role,
                                            color = StaffBrown
                                        )
                                    },
                                    onClick = {
                                        staffRole = role
                                        roleExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = staffEmail,
                        onValueChange = {
                            staffEmail = it
                        },
                        label = {
                            Text("Email Address")
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = staffPhone,
                        onValueChange = {
                            staffPhone = it.filter { char ->
                                char.isDigit()
                            }.take(11)
                        },
                        label = {
                            Text("Phone Number")
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    HorizontalDivider(color = StaffLightPeach)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                "Staff Status",
                                color = StaffBrown,
                                fontWeight = FontWeight.SemiBold
                            )

                            Text(
                                if (staffActive) "Active" else "Inactive",
                                color = StaffMutedBrown,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        Switch(
                            checked = staffActive,
                            onCheckedChange = {
                                staffActive = it
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = StaffCream,
                                checkedTrackColor = StaffOrange,
                                uncheckedThumbColor = StaffCream,
                                uncheckedTrackColor = StaffMutedBrown
                            )
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (
                            staffName.isNotBlank() &&
                            staffEmail.isNotBlank()
                        ) {
                            val staffId = editingStaffId
                                ?: "STF-${System.currentTimeMillis()}"

                            val newStaff = AdminStaffMember(
                                id = staffId,
                                name = staffName.trim(),
                                role = staffRole,
                                email = staffEmail.trim(),
                                phone = staffPhone.trim(),
                                isActive = staffActive
                            )

                            if (editingStaffId == null) {
                                staffMembers.add(newStaff)
                            } else {
                                val index = staffMembers.indexOfFirst {
                                    it.id == editingStaffId
                                }

                                if (index >= 0) {
                                    staffMembers[index] = newStaff
                                }
                            }

                            showDialog = false
                        }
                    },
                    enabled = staffName.isNotBlank() &&
                            staffEmail.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StaffOrange
                    )
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showDialog = false
                    }
                ) {
                    Text(
                        "Cancel",
                        color = StaffMutedBrown
                    )
                }
            },
            containerColor = StaffCream
        )
    }

    // DELETE CONFIRMATION
    val staffToDelete = staffMembers.find {
        it.id == deleteStaffId
    }

    if (staffToDelete != null) {
        AlertDialog(
            onDismissRequest = {
                deleteStaffId = null
            },
            title = {
                Text(
                    "Remove Staff?",
                    color = StaffBrown
                )
            },
            text = {
                Text(
                    "Are you sure you want to remove ${staffToDelete.name}?"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        staffMembers.removeAll {
                            it.id == deleteStaffId
                        }
                        deleteStaffId = null
                    }
                ) {
                    Text(
                        "Remove",
                        color = Color(0xFFB84235)
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        deleteStaffId = null
                    }
                ) {
                    Text("Cancel")
                }
            },
            containerColor = StaffCream
        )
    }
}

// SUMMARY CARD
@Composable
private fun StaffSummaryCard(
    title: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = StaffCream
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
                color = StaffMutedBrown,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1
            )

            Text(
                value,
                color = StaffDarkOrange,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// STAFF CARD
@Composable
private fun AdminStaffCard(
    staff: AdminStaffMember,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = StaffCream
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
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        modifier = Modifier.size(46.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = StaffLightPeach
                    ) {
                        Box(
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Outlined.Person,
                                contentDescription = null,
                                tint = StaffDarkOrange,
                                modifier = Modifier.size(25.dp)
                            )
                        }
                    }

                    Column(
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            staff.name,
                            color = StaffBrown,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium
                        )

                        Text(
                            staff.id,
                            color = StaffMutedBrown,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }

                StaffStatusBadge(staff.isActive)
            }

            HorizontalDivider(color = StaffLightPeach)

            StaffInfoRow(
                label = "Role",
                value = staff.role
            )

            StaffInfoRow(
                label = "Email",
                value = staff.email
            )

            StaffInfoRow(
                label = "Phone",
                value = staff.phone.ifBlank { "Not provided" }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                IconButton(onClick = onEdit) {
                    Icon(
                        Icons.Outlined.Edit,
                        contentDescription = "Edit staff",
                        tint = StaffOrange
                    )
                }

                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Outlined.Delete,
                        contentDescription = "Delete staff",
                        tint = Color(0xFFB84235)
                    )
                }
            }
        }
    }
}

// STAFF INFORMATION ROW
@Composable
private fun StaffInfoRow(
    label: String,
    value: String
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            label,
            color = StaffMutedBrown,
            style = MaterialTheme.typography.labelSmall
        )

        Text(
            value,
            color = StaffBrown,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

// STAFF STATUS BADGE
@Composable
private fun StaffStatusBadge(
    isActive: Boolean
) {
    Surface(
        shape = RoundedCornerShape(50.dp),
        color = if (isActive) {
            Color(0xFFE3F1DF)
        } else {
            Color(0xFFFFE0DC)
        }
    ) {
        Text(
            if (isActive) "Active" else "Inactive",
            modifier = Modifier.padding(
                horizontal = 10.dp,
                vertical = 6.dp
            ),
            color = if (isActive) {
                Color(0xFF477849)
            } else {
                Color(0xFFB84235)
            },
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold
        )
    }
}

// BOTTOM NAVIGATION
@Composable
fun AdminStaffBottomNavigation(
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
            colors = adminStaffNavigationColors()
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
            colors = adminStaffNavigationColors()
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
            colors = adminStaffNavigationColors()
        )

        NavigationBarItem(
            selected = true,
            onClick = { onNavigate("Staff") },
            icon = {
                Icon(
                    Icons.Outlined.Person,
                    contentDescription = "Staff"
                )
            },
            label = { Text("Staff") },
            colors = adminStaffNavigationColors()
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
            colors = adminStaffNavigationColors()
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
            colors = adminStaffNavigationColors()
        )
    }
}

@Composable
private fun adminStaffNavigationColors() =
    NavigationBarItemDefaults.colors(
        selectedIconColor = StaffDarkOrange,
        selectedTextColor = StaffDarkOrange,
        indicatorColor = StaffLightPeach,
        unselectedIconColor = StaffBrown,
        unselectedTextColor = StaffBrown
    )

// PREVIEW
@Preview(
    name = "Admin Staff Management",
    showBackground = true,
    widthDp = 393,
    heightDp = 852
)
@Composable
private fun AdminStaffPreview() {
    CanteenGoTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = StaffPeach
        ) {
            AdminStaffScreen()
        }
    }
}
