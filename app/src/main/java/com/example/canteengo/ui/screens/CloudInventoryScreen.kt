package com.example.canteengo.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.canteengo.data.FoodItem
import com.example.canteengo.data.php
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val InvPeach = Color(0xFFFFF0DC)
private val InvLightPeach = Color(0xFFFFE2C2)
private val InvOrange = Color(0xFFE87524)
private val InvDarkOrange = Color(0xFFB95319)
private val InvBrown = Color(0xFF60391F)
private val InvMutedBrown = Color(0xFF8A674F)
private val InvCream = Color(0xFFFFFAF4)

/** Uses server callbacks; menu creation/editing remain available in the local demo only. */
@Composable
fun CloudInventoryScreen(
    foods: List<FoodItem>,
    onStock: (String, Int) -> Unit,
    onBack: (() -> Unit)? = null
) {
    var foodId by rememberSaveable { mutableStateOf("") }
    var servings by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    // Brief orange outline on the form when a food is tapped
    var flashKey by remember { mutableIntStateOf(0) }
    var flashing by remember { mutableStateOf(false) }
    LaunchedEffect(flashKey) {
        if (flashKey > 0) {
            flashing = true
            delay(1500)
            flashing = false
        }
    }
    val formBorder by animateColorAsState(
        if (flashing) InvOrange else Color.Transparent, label = "formBorder"
    )

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = InvOrange,
        unfocusedBorderColor = InvLightPeach,
        focusedLabelColor = InvDarkOrange,
        cursorColor = InvOrange,
        focusedTextColor = InvBrown,
        unfocusedTextColor = InvBrown,
        focusedContainerColor = InvCream,
        unfocusedContainerColor = InvCream
    )

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().background(InvPeach),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {

        // HEADER
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (onBack != null) {
                    TextButton(onClick = onBack) {
                        Text("Back to dashboard", color = InvDarkOrange)
                    }
                }
                Text(
                    "CanteenGo Management",
                    color = InvMutedBrown,
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    "Manage Menu",
                    color = InvBrown,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // STOCK FORM
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = InvCream),
                border = BorderStroke(2.dp, formBorder),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = foodId,
                        onValueChange = { foodId = it },
                        label = { Text("Food ID") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = servings,
                        onValueChange = { servings = it.filter(Char::isDigit).take(5) },
                        label = { Text("Servings (0–10000)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { servings.toIntOrNull()?.let { onStock(foodId.trim(), it) } },
                        enabled = foodId.trim().matches(Regex("[a-z0-9_-]{1,40}")) &&
                                servings.toIntOrNull() in 0..10000,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = InvOrange),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Text("Save stock", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // LIST HEADER
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Food Items",
                    color = InvBrown,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "${foods.size} items",
                    color = InvMutedBrown,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        if (foods.isEmpty()) {
            item {
                Text(
                    "No food is available. Enter a Food ID above to restock it.",
                    color = InvMutedBrown,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        // FOOD LIST (tap to fill the form)
        items(foods, key = { it.id }) { food ->
            val selected = food.id == foodId.trim()
            Card(
                onClick = {
                    foodId = food.id
                    servings = ""
                    flashKey++
                    scope.launch { listState.animateScrollToItem(0) }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = InvCream),
                border = BorderStroke(1.5.dp, if (selected) InvOrange else Color.Transparent)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .background(InvLightPeach, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(food.emoji, style = MaterialTheme.typography.titleLarge)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            food.name,
                            color = InvBrown,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            "${food.category} · ${php(food.priceCentavos)}",
                            color = InvMutedBrown,
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            "ID: ${food.id}",
                            color = InvMutedBrown,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    Icon(
                        Icons.Outlined.Edit,
                        contentDescription = "Update servings",
                        tint = InvOrange
                    )
                }
            }
        }
    }
}