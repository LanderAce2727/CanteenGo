package com.example.canteengo.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.canteengo.data.Stall

/** Administrators can view stalls; management stays with owners and their delegates. */
@Composable
fun AdminStallDirectory(stalls: List<Stall>, onNavigate: (String) -> Unit) {
    Column(Modifier.fillMaxSize().background(Color(0xFFFFF0DC))) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Registered Stalls", style = MaterialTheme.typography.headlineMedium, color = Color(0xFF60391F))
            Text("Menus, inventory and preparation are managed by each stall's owner and authorized managers.")
            if (stalls.isEmpty()) Text("No stalls are currently available.")
            stalls.forEach { stall ->
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFAF4))) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StallImage(stall.logoBase64, stall.name, Modifier.size(64.dp))
                        Column(Modifier.weight(1f)) {
                            Text(stall.name, style = MaterialTheme.typography.titleMedium)
                            Text(stall.description)
                            Text(if (stall.active) "Accepting orders" else "Not accepting orders")
                        }
                    }
                }
            }
        }
        AdminStallsBottomNavigation(onNavigate)
    }
}
