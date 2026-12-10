package com.example.canteengo.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import com.example.canteengo.data.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private val SellerPeach = Color(0xFFFFF0DC)
private val SellerCream = Color(0xFFFFFAF4)
private val SellerBrown = Color(0xFF60391F)

@Composable
fun StallManagementScreen(
    stall: Stall,
    menu: List<FoodItem>,
    orders: List<Order>,
    busy: Boolean,
    onSaveProfile: (String, String, String, Boolean) -> Unit,
    onSaveFood: (String?, StallMenuDraft, () -> Unit) -> Unit,
    onAdvance: (String) -> Unit,
    onCollect: (String, String, Boolean) -> Unit,
    accessEnabled: Boolean = false,
    members: List<com.example.canteengo.data.StallMember> = emptyList(),
    onGrant: (String, () -> Unit) -> Unit = { _, _ -> },
    onRevoke: (Long) -> Unit = {},
    otherStalls: List<Stall> = emptyList(),
    onSelectStall: (String) -> Unit = {},
    onBrowseStalls: () -> Unit = {}
) {
    var tab by rememberSaveable(stall.id) { mutableIntStateOf(0) }
    var editing by remember { mutableStateOf<FoodItem?>(null) }
    var adding by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(SellerPeach)) {
        Text(stall.name, style = MaterialTheme.typography.headlineSmall, color = SellerBrown,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(if (stall.isOwner) "Stall owner" else "Authorized stall manager", color = SellerBrown)
            TextButton(onClick = onBrowseStalls) { Text("Browse stalls") }
        }
        if (otherStalls.size > 1) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            otherStalls.forEach { item ->
                FilterChip(selected = item.id == stall.id, onClick = { onSelectStall(item.id) }, label = { Text(item.name) })
                Spacer(Modifier.width(8.dp))
            }
        }
        TabRow(selectedTabIndex = tab, containerColor = SellerCream) {
            (listOf("Profile", "Menu", "Orders") + if (stall.isOwner) listOf("Access") else emptyList()).forEachIndexed { index, label ->
                Tab(selected = tab == index, onClick = { tab = index }, text = {
                    Text(if (index == 2) "$label (${orders.count { it.status != OrderStatus.COMPLETED }})" else label)
                })
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (tab) {
                0 -> SellerProfile(stall, busy, onSaveProfile)
                1 -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(onClick = { adding = true }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("+ Add menu item") }
                    if (menu.isEmpty()) Text("No menu items yet. Add your first product and its available servings.")
                    menu.forEach { food ->
                        Card(onClick = { if (!busy) editing = food }, colors = CardDefaults.cardColors(containerColor = SellerCream)) {
                            Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                StallImage(food.imageBase64, food.name, Modifier.size(64.dp), food.imageRes)
                                Column(Modifier.weight(1f)) {
                                    Text(food.name, style = MaterialTheme.typography.titleMedium)
                                    Text("${php(food.priceCentavos)} · ${food.stock ?: 0} servings")
                                    Text("Tap to edit menu and availability", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
                2 -> StaffDashboardScreen(orders, onAdvance, securePickupEnabled = true, onCollect = onCollect, ordersOnly = true)
                3 -> StallAccessPanel(accessEnabled, members, onGrant, onRevoke)
            }
        }
    }
    if (adding || editing != null) StallMenuEditor(editing,
        onDismiss = { adding = false; editing = null },
        onSave = { item -> onSaveFood(editing?.id, item) { adding = false; editing = null } })
}

@Composable
private fun StallAccessPanel(
    enabled: Boolean, members: List<com.example.canteengo.data.StallMember>,
    onGrant: (String, () -> Unit) -> Unit, onRevoke: (Long) -> Unit
) {
    var account by remember { mutableStateOf("") }
    var removing by remember { mutableStateOf<com.example.canteengo.data.StallMember?>(null) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Management access", style = MaterialTheme.typography.titleLarge, color = SellerBrown)
        Text("Add an existing customer's username or verified Google email. They can manage only this stall. Only you can grant or revoke access.")
        if (!enabled) Text("Sharing is not enabled on the server yet.", color = MaterialTheme.colorScheme.error)
        OutlinedTextField(account, { account = it }, singleLine = true,
            label = { Text("Customer username or Google email") }, modifier = Modifier.fillMaxWidth())
        Button(enabled = enabled && account.isNotBlank(), onClick = { onGrant(account.trim()) { account = "" } }) {
            Text("Grant access")
        }
        if (members.isEmpty()) Text("No additional managers.")
        members.forEach { member ->
            Card(colors = CardDefaults.cardColors(containerColor = SellerCream)) {
                Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(member.username, modifier = Modifier.weight(1f))
                    TextButton(onClick = { removing = member }) { Text("Revoke") }
                }
            }
        }
    }
    removing?.let { member ->
        AlertDialog(onDismissRequest = { removing = null }, title = { Text("Revoke access?") },
            text = { Text("${member.username} will no longer be able to manage this stall.") },
            confirmButton = { TextButton(onClick = { onRevoke(member.id); removing = null }) { Text("Revoke") } },
            dismissButton = { TextButton(onClick = { removing = null }) { Text("Cancel") } })
    }
}

@Composable
private fun SellerProfile(stall: Stall, busy: Boolean, onSave: (String, String, String, Boolean) -> Unit) {
    var name by rememberSaveable(stall.id, stall.name) { mutableStateOf(stall.name) }
    var description by rememberSaveable(stall.id, stall.description) { mutableStateOf(stall.description) }
    var active by rememberSaveable(stall.id, stall.active) { mutableStateOf(stall.active) }
    var photo by remember { mutableStateOf<Uri?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var preparing by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { photo = it }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (photo != null) LocalStallImage(photo!!, name, Modifier.fillMaxWidth().height(150.dp))
        else StallImage(stall.logoBase64, name, Modifier.fillMaxWidth().height(150.dp))
        OutlinedButton(onClick = { picker.launch("image/*") }, enabled = !busy && !preparing) { Text("Change stall logo") }
        OutlinedTextField(name, { name = it.take(80) }, label = { Text("Stall name") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(description, { description = it.take(500) }, label = { Text("Description") },
            modifier = Modifier.fillMaxWidth(), minLines = 2)
        Row {
            Checkbox(active, { active = it }, enabled = !busy && !preparing)
            Text("Accept new orders", modifier = Modifier.padding(top = 12.dp))
        }
        Text("Only your stall's orders appear in the Orders tab. Customers pay cash and show their pickup PIN.")
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Button(enabled = !busy && !preparing && name.isNotBlank(), onClick = {
            scope.launch {
                preparing = true
                try { onSave(name.trim(), description.trim(),
                    if (photo == null) stall.logoBase64 else stallPhotoBase64(context, photo), active)
                } catch (cancelled: CancellationException) { throw cancelled
                } catch (_: Exception) { error = "Could not read the selected photo. Please choose another." }
                finally { preparing = false }
            }
        }, modifier = Modifier.fillMaxWidth()) { Text("Save stall profile") }
    }
}

@Composable
private fun StallMenuEditor(food: FoodItem?, onDismiss: () -> Unit, onSave: (StallMenuDraft) -> Unit) {
    var name by remember { mutableStateOf(food?.name.orEmpty()) }
    var description by remember { mutableStateOf(food?.description.orEmpty()) }
    var category by remember { mutableStateOf(food?.category ?: "Meals") }
    var price by remember { mutableStateOf(food?.let { java.math.BigDecimal(it.priceCentavos).movePointLeft(2).toPlainString() }.orEmpty()) }
    var stock by remember { mutableStateOf((food?.stock ?: 0).toString()) }
    var photo by remember { mutableStateOf<Uri?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var preparing by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { photo = it }
    AlertDialog(
        onDismissRequest = { if (!preparing) onDismiss() },
        containerColor = SellerCream,
        title = { Text(if (food == null) "Add menu item" else "Edit menu item") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(name, { name = it.take(80) }, label = { Text("Name") }, singleLine = true)
                OutlinedTextField(description, { description = it.take(500) }, label = { Text("Description") })
                OutlinedTextField(category, { category = it.take(40) }, label = { Text("Category") }, singleLine = true)
                OutlinedTextField(price, { price = it }, label = { Text("Price (₱0.01–₱1,000)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                OutlinedTextField(stock, { stock = it.filter { ch -> ch in '0'..'9' }.take(5) },
                    label = { Text("Available servings (0–10000)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true)
                OutlinedButton(onClick = { picker.launch("image/*") }, enabled = !preparing) { Text("Choose product photo") }
                if (photo != null) LocalStallImage(photo!!, name, Modifier.fillMaxWidth().height(100.dp))
                else food?.let { StallImage(it.imageBase64, name, Modifier.fillMaxWidth().height(100.dp), it.imageRes) }
                Text("Set servings to 0 to hide a sold-out item from customers.")
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(enabled = !preparing && name.isNotBlank() && category.isNotBlank()
                && menuPriceCentavos(price) != null && stock.toIntOrNull() in 0..10000,
                onClick = {
                    scope.launch {
                        preparing = true
                        try {
                            onSave(StallMenuDraft(name.trim(), description.trim(), category.trim(),
                                menuPriceCentavos(price)!!, stock.toInt(),
                                if (photo == null) food?.imageBase64.orEmpty() else stallPhotoBase64(context, photo)))
                        } catch (cancelled: CancellationException) { throw cancelled
                        } catch (_: Exception) { error = "Could not prepare this menu item. Check the photo and details." }
                        finally { preparing = false }
                    }
                }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !preparing) { Text("Cancel") } }
    )
}
