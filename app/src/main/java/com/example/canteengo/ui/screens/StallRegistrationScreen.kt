
package com.example.canteengo.ui.screens

import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.canteengo.data.StallMenuDraft
import com.example.canteengo.data.menuPriceCentavos
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException

private val RegisterPeach = Color(0xFFFFF0DC)
private val RegisterOrange = Color(0xFFE87524)
private val RegisterBrown = Color(0xFF60391F)
private val RegisterMuted = Color(0xFF8A674F)
private val RegisterCream = Color(0xFFFFFAF4)
private val RegisterLightPeach = Color(0xFFFFE2C2)

private data class RegistrationProduct(
    val name: String = "",
    val price: String = "",
    val image: Uri? = null,
    val stock: String = "0"
)

@Composable
fun StallRegistrationScreen(
    onBackClick: () -> Unit = {},
    onSubmitClick: () -> Unit = {},
    busy: Boolean = false,
    onRegister: (String, String, String, List<StallMenuDraft>) -> Unit = { _, _, _, _ -> }
) {
    var stallName by remember { mutableStateOf("") }
    var stallDescription by remember { mutableStateOf("") }
    var stallImage by remember { mutableStateOf<Uri?>(null) }

    var foods by remember {
        mutableStateOf(listOf(RegistrationProduct()))
    }

    var drinks by remember {
        mutableStateOf(listOf(RegistrationProduct()))
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var preparing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val stallImagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        stallImage = uri
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RegisterPeach)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBackClick) {
                Icon(
                    Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Go back",
                    tint = RegisterBrown
                )
            }

            Text(
                "Register Your Stall",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = RegisterBrown
            )
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(bottom = 28.dp)
        ) {
            item {
                Column(modifier = Modifier.padding(top = 6.dp)) {
                    Text(
                        "Let's get your stall started!",
                        fontSize = 25.sp,
                        fontWeight = FontWeight.Bold,
                        color = RegisterBrown
                    )

                    Spacer(Modifier.height(6.dp))

                    Text(
                        "Fill in your stall information to become a CanteenGo seller.",
                        fontSize = 14.sp,
                        color = RegisterMuted,
                        lineHeight = 20.sp
                    )
                }
            }

            item {
                RegistrationSection(title = "Stall Information") {
                    RegistrationTextField(
                        value = stallName,
                        onValueChange = { stallName = it },
                        label = "Stall Name",
                        placeholder = "Enter your stall name"
                    )

                    RegistrationTextField(
                        value = stallDescription,
                        onValueChange = { stallDescription = it },
                        label = "Stall Description",
                        placeholder = "Tell customers about your stall...",
                        singleLine = false
                    )

                    Text(
                        "Stall Photo / Logo",
                        fontWeight = FontWeight.SemiBold,
                        color = RegisterBrown
                    )

                    ImageUploadBox(
                        image = stallImage,
                        label = "Upload Stall Photo",
                        onClick = { stallImagePicker.launch("image/*") }
                    )
                }
            }

            item {
                RegistrationSection(title = "Food Products") {
                    foods.forEachIndexed { index, product ->
                        ProductEntry(
                            product = product,
                            label = "Food ${index + 1}",
                            onNameChange = { value ->
                                foods = foods.toMutableList().also {
                                    it[index] = product.copy(name = value)
                                }
                            },
                            onPriceChange = { value ->
                                foods = foods.toMutableList().also {
                                    it[index] = product.copy(price = value)
                                }
                            },
                            onStockChange = { value -> foods = foods.toMutableList().also { it[index] = product.copy(stock = value) } },
                            onImageChange = { uri ->
                                foods = foods.toMutableList().also {
                                    it[index] = product.copy(image = uri)
                                }
                            },
                            onRemove = {
                                if (foods.size > 1) {
                                    foods = foods.toMutableList().also {
                                        it.removeAt(index)
                                    }
                                }
                            },
                            canRemove = foods.size > 1
                        )
                    }

                    TextButton(
                        onClick = {
                            foods = foods + RegistrationProduct()
                        }
                    ) {
                        Icon(
                            Icons.Outlined.Add,
                            contentDescription = null,
                            tint = RegisterOrange
                        )
                        Text(
                            "Add Another Food",
                            color = RegisterOrange,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            item {
                RegistrationSection(title = "Drinks") {
                    drinks.forEachIndexed { index, product ->
                        ProductEntry(
                            product = product,
                            label = "Drink ${index + 1}",
                            onNameChange = { value ->
                                drinks = drinks.toMutableList().also {
                                    it[index] = product.copy(name = value)
                                }
                            },
                            onPriceChange = { value ->
                                drinks = drinks.toMutableList().also {
                                    it[index] = product.copy(price = value)
                                }
                            },
                            onStockChange = { value -> drinks = drinks.toMutableList().also { it[index] = product.copy(stock = value) } },
                            onImageChange = { uri ->
                                drinks = drinks.toMutableList().also {
                                    it[index] = product.copy(image = uri)
                                }
                            },
                            onRemove = {
                                if (drinks.size > 1) {
                                    drinks = drinks.toMutableList().also {
                                        it.removeAt(index)
                                    }
                                }
                            },
                            canRemove = drinks.size > 1
                        )
                    }

                    TextButton(
                        onClick = {
                            drinks = drinks + RegistrationProduct()
                        }
                    ) {
                        Icon(
                            Icons.Outlined.Add,
                            contentDescription = null,
                            tint = RegisterOrange
                        )
                        Text(
                            "Add Another Drink",
                            color = RegisterOrange,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = RegisterLightPeach
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Outlined.Info,
                            contentDescription = null,
                            tint = RegisterOrange
                        )

                        Column {
                            Text(
                                "Registration Notice",
                                fontWeight = FontWeight.Bold,
                                color = RegisterBrown
                            )
                            Text(
                                "Your registered stall will appear in Tabuan. Set available servings for your products, then manage preparation and pickup from your stall dashboard.",
                                fontSize = 13.sp,
                                color = RegisterMuted,
                                lineHeight = 19.sp
                            )
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = {
                        if (!preparing && !busy) scope.launch {
                            preparing = true
                            error = null
                            try {
                                val candidates = foods.map { it to "Meals" } + drinks.map { it to "Drinks" }
                                val filled = candidates.filter { (item, _) ->
                                    item.name.isNotBlank() || item.price.isNotBlank() || item.image != null
                                }
                                require(filled.size <= 30) { "Register up to 30 products, then add more from your menu." }
                                val menu = filled.map { (item, category) ->
                                    val price = menuPriceCentavos(item.price)
                                        ?: throw IllegalArgumentException("Enter a price from ₱0.01 to ₱1,000 with at most two decimal places.")
                                    val stock = item.stock.toIntOrNull()?.takeIf { it in 0..10000 }
                                        ?: throw IllegalArgumentException("Enter available servings from 0 to 10000.")
                                    require(item.name.isNotBlank()) { "Enter a product name." }
                                    StallMenuDraft(item.name.trim(), "", category, price, stock,
                                        stallPhotoBase64(context, item.image))
                                }
                                val logo = stallPhotoBase64(context, stallImage)
                                onRegister(stallName.trim(), stallDescription.trim(), logo, menu)
                                onSubmitClick()
                            } catch (cancelled: CancellationException) { throw cancelled
                            } catch (failure: Exception) { error = failure.message ?: "Could not prepare registration. Try another photo." }
                            finally { preparing = false }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RegisterOrange
                    ),
                    enabled = !busy && !preparing && stallName.isNotBlank() && stallName.length <= 80 && stallDescription.length <= 500
                ) {
                    Text(
                        "Submit Registration",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    )
                }

                error?.let { message ->
                    Text(
                        message,
                        color = RegisterMuted,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun RegistrationSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = RegisterCream
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = {
                Text(
                    title,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = RegisterBrown
                )
                content()
            }
        )
    }
}

@Composable
private fun RegistrationTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    singleLine: Boolean = true
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            label,
            fontWeight = FontWeight.SemiBold,
            color = RegisterBrown
        )

        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(placeholder, color = RegisterMuted) },
            singleLine = singleLine,
            minLines = if (singleLine) 1 else 3,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = RegisterOrange,
                unfocusedBorderColor = RegisterLightPeach,
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White
            )
        )
    }
}

@Composable
private fun UriImage(
    uri: Uri,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    LocalStallImage(uri, contentDescription, modifier)
}

@Composable
private fun ImageUploadBox(
    image: Uri?,
    label: String,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(RegisterLightPeach)
            .clickable(onClick = onClick)
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (image != null) {
            UriImage(
                uri = image,
                contentDescription = label,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(145.dp)
                    .clip(RoundedCornerShape(10.dp)),
                contentScale = ContentScale.Crop
            )
        } else {
            Icon(
                Icons.Outlined.AddPhotoAlternate,
                contentDescription = null,
                tint = RegisterOrange,
                modifier = Modifier.size(34.dp)
            )
            Spacer(Modifier.height(6.dp))
            Text(
                label,
                color = RegisterOrange,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                "Choose an image from your device",
                fontSize = 11.sp,
                color = RegisterMuted
            )
        }
    }
}

@Composable
private fun ProductEntry(
    product: RegistrationProduct,
    label: String,
    onNameChange: (String) -> Unit,
    onPriceChange: (String) -> Unit,
    onImageChange: (Uri?) -> Unit,
    onStockChange: (String) -> Unit,
    onRemove: () -> Unit,
    canRemove: Boolean
) {
    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        onImageChange(uri)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    label,
                    fontWeight = FontWeight.Bold,
                    color = RegisterBrown,
                    modifier = Modifier.weight(1f)
                )

                if (canRemove) {
                    IconButton(onClick = onRemove) {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = "Remove $label",
                            tint = RegisterOrange
                        )
                    }
                }
            }

            OutlinedTextField(
                value = product.name,
                onValueChange = onNameChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Product Name") },
                placeholder = { Text("Enter product name") },
                singleLine = true,
                shape = RoundedCornerShape(10.dp)
            )

            OutlinedTextField(
                value = product.price,
                onValueChange = { value ->
                    if (value.isEmpty() || value.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                        onPriceChange(value)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Price (₱)") },
                placeholder = { Text("0.00") },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal
                ),
                singleLine = true,
                shape = RoundedCornerShape(10.dp)
            )

            OutlinedTextField(value = product.stock, onValueChange = { value ->
                onStockChange(value.filter { it in '0'..'9' }.take(5))
            }, label = { Text("Available servings (0–10000)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true, modifier = Modifier.fillMaxWidth())

            ImageUploadBox(
                image = product.image,
                label = "Upload Product Photo",
                onClick = { imagePicker.launch("image/*") }
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun StallRegistrationScreenPreview() {
    MaterialTheme {
        StallRegistrationScreen()
    }
}
