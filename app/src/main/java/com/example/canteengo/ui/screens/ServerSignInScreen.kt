package com.example.canteengo.ui.screens

import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.tooling.preview.Preview
import com.example.canteengo.ui.theme.CanteenGoTheme
import com.example.canteengo.data.LoginPortal

/** Connect the designed auth screens to the existing server authentication flow. */
@Composable
fun ServerSignInScreen(
    busy: Boolean,
    onConnect: (String, String, Boolean) -> Unit,
    onBack: () -> Unit,
    portal: LoginPortal = LoginPortal.CUSTOMER,
    onGoogle: () -> Unit = {},
    authError: String? = null
) {
    var registering by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        authError?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.fillMaxWidth().padding(16.dp)) }
        Box(Modifier.weight(1f)) {
    if (registering && portal == LoginPortal.CUSTOMER) {
        SignUpScreen(
            onSignUp = { username, password -> onConnect(username, password, true) },
            onLogin = { if (!busy) registering = false },
            busy = busy,
            onGoogle = onGoogle,
            onBack = onBack
        )
    } else {
        LoginScreen(
            onLogin = { username, password -> onConnect(username, password, false) },
            onGuest = onBack,
            onSignUp = { if (!busy && portal == LoginPortal.CUSTOMER) registering = true },
            onGoogle = if (portal == LoginPortal.CUSTOMER) onGoogle else null,
            busy = busy,
            portal = portal
        )
    }
        }
    }
}

@Preview(name = "Cloud sign in", showBackground = true, widthDp = 393, heightDp = 852)
@Composable
private fun ServerSignInScreenPreview() {
    CanteenGoTheme {
        Surface {
            ServerSignInScreen(false, onConnect = { _, _, _ -> }, onBack = {})
        }
    }
}
