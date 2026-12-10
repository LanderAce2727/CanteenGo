
package com.example.canteengo.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.canteengo.ui.theme.CanteenGoTheme
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException

private val EditPeach = Color(0xFFFFF0DC)
private val EditLightPeach = Color(0xFFFFE2C2)
private val EditOrange = Color(0xFFE87524)
private val EditDarkOrange = Color(0xFFB95319)
private val EditBrown = Color(0xFF60391F)
private val EditMutedBrown = Color(0xFF8A674F)
private val EditCream = Color(0xFFFFFAF4)

@Composable
fun EditProfileScreen(
    onBack: () -> Unit = {},
    onSave: (
        String,
        String,
        String,
        String
    ) -> Unit = { _, _, _, _ -> },
    profile: com.example.canteengo.data.CustomerProfile = com.example.canteengo.data.CustomerProfile(),
    onSaveDetails: ((com.example.canteengo.data.CustomerProfile) -> Unit)? = null
) {

    var selectedPhoto by remember { mutableStateOf<Uri?>(null) }
    var preparing by remember { mutableStateOf(false) }
    var photoError by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { selectedPhoto = it }

    var fullName by remember(profile.username) {
        mutableStateOf(profile.displayName)
    }

    var studentId by remember(profile.username) {
        mutableStateOf(profile.studentId)
    }

    var email by remember(profile.username) {
        mutableStateOf(profile.contactEmail)
    }

    var phone by remember(profile.username) {
        mutableStateOf(profile.phone)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(EditPeach)
    ) {

        // TOP BAR

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = 16.dp,
                    vertical = 12.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {

            Column(
                modifier = Modifier.weight(1f)
            ) {


                Text(
                    "Edit Profile",
                    color = EditBrown,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleLarge
                )
            }
        }

        // SCROLLABLE CONTENT

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {

            // PROFILE PICTURE

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = EditCream
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {

                    Box(
                        modifier = Modifier
                            .size(100.dp)
                            .background(
                                EditLightPeach,
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (selectedPhoto != null) LocalStallImage(selectedPhoto!!, "Profile picture",
                            Modifier.size(100.dp).clip(CircleShape))
                        else if (profile.photoBase64.isNotBlank()) StallImage(profile.photoBase64, "Profile picture",
                            Modifier.size(100.dp).clip(CircleShape))
                        else Icon(
                            imageVector = Icons.Outlined.AccountCircle,
                            contentDescription = "Profile picture",
                            tint = EditOrange,
                            modifier = Modifier.size(82.dp)
                        )
                    }

                    Text(
                        fullName,
                        color = EditBrown,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    OutlinedButton(
                        onClick = { photoPicker.launch("image/*") },
                        enabled = !preparing,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = EditDarkOrange
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CameraAlt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )

                        Spacer(
                            modifier = Modifier.width(8.dp)
                        )

                        Text("Change Picture")
                    }

                    Text(
                        "Choose an image from your device.",
                        color = EditMutedBrown,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            // FORM

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = EditCream
                )
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {

                    Text(
                        "Personal Information",
                        color = EditBrown,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    // FULL NAME

                    EditProfileField(
                        label = "Full Name",
                        value = fullName,
                        onValueChange = {
                            fullName = it
                        },
                        icon = Icons.Outlined.Person
                    )

                    // STUDENT ID

                    EditProfileField(
                        label = "Student ID",
                        value = studentId,
                        onValueChange = {
                            studentId = it
                        },
                        icon = Icons.Outlined.Badge
                    )

                    // EMAIL

                    EditProfileField(
                        label = "Contact Email (not verified)",
                        value = email,
                        onValueChange = {
                            email = it
                        },
                        icon = Icons.Outlined.Email
                    )

                    // PHONE

                    EditProfileField(
                        label = "Contact Number",
                        value = phone,
                        onValueChange = {
                            phone = it
                        },
                        icon = Icons.Outlined.Phone
                    )
                }
            }

            // NOTICE

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = EditLightPeach
                )
            ) {
                Text(
                    "Your personal information will be used " +
                            "for your CanteenGo account.",
                    modifier = Modifier.padding(16.dp),
                    color = EditDarkOrange,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Spacer(
                modifier = Modifier.height(8.dp)
            )
        }

        photoError?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp)) }

        // BOTTOM BUTTONS

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(EditCream)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {

            Button(
                onClick = {
                    val value = profile.copy(displayName = fullName, studentId = studentId,
                        contactEmail = email, phone = phone)
                    val photo = selectedPhoto
                    scope.launch {
                        preparing = true
                        photoError = null
                        try {
                            val encoded = if (photo == null) profile.photoBase64 else stallPhotoBase64(context, photo)
                            if (onSaveDetails != null) onSaveDetails(value.copy(photoBase64 = encoded))
                            else onSave(fullName, studentId, email, phone)
                        } catch (cancelled: CancellationException) { throw cancelled
                        } catch (_: Exception) { photoError = "Could not read that picture. Please choose another."
                        } finally { preparing = false }
                    }
                },
                enabled = !preparing,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EditOrange
                )
            ) {
                Text(
                    "Save Changes",
                    fontWeight = FontWeight.Bold
                )
            }

            OutlinedButton(
                onClick = onBack,
                enabled = !preparing,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = EditDarkOrange
                )
            ) {
                Text("Cancel")
            }
        }
    }
}

// REUSABLE INPUT FIELD

@Composable
private fun EditProfileField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {

    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {

        Text(
            label,
            color = EditBrown,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium
        )

        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            leadingIcon = {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = EditDarkOrange
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = EditOrange,
                unfocusedBorderColor = EditLightPeach,
                focusedLabelColor = EditDarkOrange,
                cursorColor = EditOrange,
                focusedContainerColor = EditCream,
                unfocusedContainerColor = EditCream
            )
        )
    }
}

// PREVIEW

@Preview(
    name = "Edit Profile",
    showBackground = true,
    widthDp = 393,
    heightDp = 852
)
@Composable
private fun EditProfileScreenPreview() {
    CanteenGoTheme {
        EditProfileScreen(profile = com.example.canteengo.data.CustomerProfile(
            username = "student_demo", displayName = "Jamie Student", studentId = "2026-00123",
            contactEmail = "student@example.test", phone = "+63 900 123 4567"
        ))
    }
}
