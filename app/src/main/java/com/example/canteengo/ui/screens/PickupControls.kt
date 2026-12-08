package com.example.canteengo.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.canteengo.data.*
import com.example.canteengo.ui.theme.CanteenGoTheme
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.seconds

@Composable
fun PickupPinPanel(code: PickupPin?, onRequest: () -> Unit) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis() / 1000) }
    LaunchedEffect(code) {
        while (true) {
            now = System.currentTimeMillis() / 1000
            delay(1.seconds)
        }
    }
    val valid = code != null && code.expiresAt > now
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Secure pickup", style = MaterialTheme.typography.titleMedium)
        if (valid) {
            Text(code.pin, style = MaterialTheme.typography.headlineMedium)
            Text("Expires in ${(code.expiresAt - now + 59) / 60} minute(s).")
        }
        Text("Show your order reference and PIN at the counter. Pay cash before collection.")
        if (!valid) {
            Button(onClick = onRequest, modifier = Modifier.fillMaxWidth()) {
                Text(if (code == null) "Get pickup PIN" else "Generate new PIN")
            }
        } else {
            TextButton(onClick = onRequest, enabled = code!!.expiresAt - now <= 840) {
                Text("Replace PIN")
            }
        }
        Text("Five incorrect attempts lock the PIN. Only share it with authorized canteen staff.",
            style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun PickupCollectionDialog(
    order: Order,
    onDismiss: () -> Unit,
    onConfirm: (String, Boolean) -> Unit
) {
    // Secrets are intentionally not stored in saved instance state.
    var pin by remember(order.number) { mutableStateOf("") }
    var cash by remember(order.number) { mutableStateOf(false) }
    AlertDialog(
        containerColor = Color(0xFFFFFAF4),
        titleContentColor = Color(0xFF60391F),
        textContentColor = Color(0xFF60391F),
        onDismissRequest = onDismiss,
        title = { Text("Collect order") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Reference: ${order.number}")
                Text("Cash due: ${php(order.totalCentavos)}")
                OutlinedTextField(
                    value = pin,
                    onValueChange = { value -> pin = value.filter { it in '0'..'9' }.take(6) },
                    label = { Text("Customer pickup PIN") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth()
                )
                Row {
                    Checkbox(checked = cash, onCheckedChange = { cash = it })
                    Text("I received the full cash payment.", modifier = Modifier.padding(top = 12.dp))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(pin, cash) }, enabled = pin.length == 6 && cash) {
                Text("Verify and collect")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun PickupPinPreview() {
    CanteenGoTheme {
        Surface {
            Column(Modifier.padding(16.dp)) {
                PickupPinPanel(PickupPin("CG-DEMO", "123456", System.currentTimeMillis() / 1000 + 900), {})
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun PickupCollectionPreview() {
    CanteenGoTheme {
        PickupCollectionDialog(
            Order("CG-DEMO", "Student", listOf(CartItem(DemoMenu.foods.first(), 1)), OrderStatus.READY),
            {}, { _, _ -> }
        )
    }
}
