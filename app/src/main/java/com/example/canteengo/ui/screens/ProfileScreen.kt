
package com.example.canteengo.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.canteengo.ui.theme.CanteenGoTheme
import androidx.compose.ui.draw.clip

private val ProfilePeach = Color(0xFFFFF0DC)
private val ProfileLightPeach = Color(0xFFFFE2C2)
private val ProfileOrange = Color(0xFFE87524)
private val ProfileDarkOrange = Color(0xFFB95319)
private val ProfileBrown = Color(0xFF60391F)
private val ProfileMutedBrown = Color(0xFF8A674F)
private val ProfileCream = Color(0xFFFFFAF4)

@Composable
fun ProfileScreen(
    onOrders: () -> Unit = {},
    onEditProfile: () -> Unit = {},
    onNotifications: () -> Unit = {},
    onHelp: () -> Unit = {},
    onAbout: () -> Unit = {},
    onLogout: () -> Unit = {},
    profile: com.example.canteengo.data.CustomerProfile = com.example.canteengo.data.CustomerProfile(),
    editingEnabled: Boolean = true
) {

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ProfilePeach)
    ) {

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
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {

                Text(
                    "My Profile",
                    color = ProfileBrown,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    "Manage your account",
                    color = ProfileMutedBrown
                )
            }

            // PROFILE CARD

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = ProfileCream
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {

                    Box(
                        modifier = Modifier
                            .size(90.dp)
                            .background(
                                ProfileLightPeach,
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (profile.photoBase64.isNotBlank()) StallImage(profile.photoBase64, "Profile picture",
                            Modifier.size(90.dp).clip(CircleShape))
                        else Icon(
                            imageVector = Icons.Outlined.AccountCircle,
                            contentDescription = "Profile picture",
                            tint = ProfileOrange,
                            modifier = Modifier.size(72.dp)
                        )
                    }

                    Text(
                        profile.displayName.ifBlank { profile.username.ifBlank { "Customer" } },
                        color = ProfileBrown,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        profile.googleEmail.ifBlank { profile.contactEmail.ifBlank { "Not provided" } },
                        color = ProfileMutedBrown,
                        style = MaterialTheme.typography.bodyMedium
                    )

                    Surface(
                        shape = RoundedCornerShape(50.dp),
                        color = ProfileLightPeach
                    ) {
                        Text(
                            "Student Account",
                            modifier = Modifier.padding(
                                horizontal = 14.dp,
                                vertical = 7.dp
                            ),
                            color = ProfileDarkOrange,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    OutlinedButton(
                        onClick = onEditProfile,
                        enabled = editingEnabled,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = ProfileDarkOrange
                        )
                    ) {
                        Icon(
                            Icons.Outlined.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        Text("Edit Profile")
                    }
                }
            }

            if (!editingEnabled) Text("Profile editing is currently unavailable.", color = ProfileMutedBrown)

            // ACCOUNT INFORMATION

            ProfileSectionTitle("Account Information")

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = ProfileCream
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(15.dp)
                ) {

                    ProfileInfoRow(label = "Username", value = profile.username.ifBlank { "Not provided" })
                    HorizontalDivider(color = ProfileLightPeach)

                    ProfileInfoRow(
                        label = "Full Name",
                        value = profile.displayName.ifBlank { profile.username.ifBlank { "Customer" } }
                    )

                    HorizontalDivider(color = ProfileLightPeach)

                    ProfileInfoRow(
                        label = "Student ID",
                        value = profile.studentId.ifBlank { "Not provided" }
                    )

                    HorizontalDivider(color = ProfileLightPeach)

                    ProfileInfoRow(
                        label = "Email Address",
                        value = profile.googleEmail.ifBlank { profile.contactEmail.ifBlank { "Not provided" } }
                    )
                }
            }

            // ACCOUNT MENU

            ProfileSectionTitle("Account")

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = ProfileCream
                )
            ) {
                Column {

                    ProfileMenuItem(
                        icon = Icons.Outlined.ReceiptLong,
                        title = "My Orders",
                        subtitle = "View your order history",
                        onClick = onOrders
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = ProfileLightPeach
                    )

                    ProfileMenuItem(
                        icon = Icons.Outlined.Notifications,
                        title = "Notifications",
                        subtitle = "Manage notifications",
                        onClick = onNotifications
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = ProfileLightPeach
                    )

                }
            }

            // SUPPORT

            ProfileSectionTitle("Support")

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = ProfileCream
                )
            ) {
                Column {

                    ProfileMenuItem(
                        icon = Icons.Outlined.HelpOutline,
                        title = "Help & Support",
                        subtitle = "Get assistance",
                        onClick = onHelp
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = ProfileLightPeach
                    )

                    ProfileMenuItem(
                        icon = Icons.Outlined.Info,
                        title = "About CanteenGo",
                        subtitle = "App information",
                        onClick = onAbout
                    )
                }
            }

            // LOGOUT

            OutlinedButton(
                onClick = onLogout,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = ProfileDarkOrange
                )
            ) {
                Icon(
                    Icons.Outlined.Logout,
                    contentDescription = null
                )

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    "Log Out",
                    fontWeight = FontWeight.SemiBold
                )
            }

            Text(
                "DNSC • CanteenGo",
                modifier = Modifier.fillMaxWidth(),
                color = ProfileMutedBrown,
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}

// SECTION TITLE

@Composable
private fun ProfileSectionTitle(
    title: String
) {
    Text(
        title,
        color = ProfileBrown,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold
    )
}

// INFORMATION ROW

@Composable
private fun ProfileInfoRow(
    label: String,
    value: String
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            label,
            color = ProfileMutedBrown,
            style = MaterialTheme.typography.labelMedium
        )

        Text(
            value,
            color = ProfileBrown,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
    }
}

// MENU ITEM

@Composable
private fun ProfileMenuItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = Color.Transparent
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = 16.dp,
                    vertical = 14.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {

            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(
                        ProfileLightPeach,
                        RoundedCornerShape(14.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = ProfileDarkOrange
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    title,
                    color = ProfileBrown,
                    fontWeight = FontWeight.SemiBold
                )

                Text(
                    subtitle,
                    color = ProfileMutedBrown,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = "Open",
                tint = ProfileMutedBrown
            )
        }
    }
}

// PREVIEW

@Preview(
    name = "Profile Screen",
    showBackground = true,
    widthDp = 393,
    heightDp = 852
)
@Composable
private fun ProfileScreenPreview() {
    CanteenGoTheme {
        ProfileScreen(profile = com.example.canteengo.data.CustomerProfile(
            username = "student_demo", displayName = "Jamie Student", studentId = "2026-00123",
            contactEmail = "student@example.test", phone = "+63 900 123 4567"
        ))
    }
}
