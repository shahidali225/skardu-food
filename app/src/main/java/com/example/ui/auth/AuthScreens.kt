package com.example.ui.auth

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.GbRegions
import com.example.data.model.FoodArtwork
import com.example.data.model.UserRole
import com.example.ui.components.LanguagePickerDialog
import com.example.ui.theme.*
import com.example.viewmodel.AppUiState
import com.example.viewmodel.MainViewModel

private enum class AuthMode { LOGIN, REGISTER_CUSTOMER, REGISTER_RESTAURANT, REGISTER_RIDER }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthGatewayScreen(
    state: AppUiState,
    vm: MainViewModel
) {
    var mode by remember { mutableStateOf(AuthMode.LOGIN) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }
    var showSupabaseDialog by remember { mutableStateOf(false) }

    if (mode != AuthMode.LOGIN) {
        BackHandler { mode = AuthMode.LOGIN }
    }

    Scaffold(
        containerColor = SkarduBackground,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
        ) {
            // Hero Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_skardu),
                    contentDescription = "Skardu Food Karakoram Feast",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    SkarduNavy.copy(alpha = 0.55f),
                                    SkarduCrimson.copy(alpha = 0.88f)
                                )
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (mode != AuthMode.LOGIN) {
                        IconButton(
                            onClick = { mode = AuthMode.LOGIN },
                            colors = IconButtonDefaults.iconButtonColors(containerColor = SkarduWhite.copy(alpha = 0.2f))
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = SkarduWhite)
                        }
                    } else {
                        Surface(
                            color = SkarduGold,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "GILGIT-BALTISTAN",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = SkarduText,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalIconButton(
                            onClick = { showSupabaseDialog = true },
                            colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = SkarduWhite.copy(alpha = 0.22f))
                        ) {
                            Icon(Icons.Outlined.CloudSync, contentDescription = "Cloud Config", tint = SkarduWhite)
                        }
                        FilledTonalButton(
                            onClick = { showLanguageDialog = true },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = SkarduWhite.copy(alpha = 0.22f),
                                contentColor = SkarduWhite
                            ),
                            modifier = Modifier.testTag("auth_language_btn")
                        ) {
                            Icon(Icons.Outlined.Translate, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(state.language.code.uppercase())
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 20.dp, vertical = 18.dp)
                ) {
                    Text(
                        text = state.strings.appName,
                        style = MaterialTheme.typography.displaySmall,
                        color = SkarduWhite
                    )
                    Text(
                        text = state.strings.tagline,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SkarduWhite.copy(alpha = 0.92f)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                when (mode) {
                    AuthMode.LOGIN -> LoginSection(
                        onLogin = { e, p -> vm.login(e, p) },
                        onForgotPassword = { showResetDialog = true },
                        onNavigateRegister = { mode = it },
                        onDemoRole = { vm.enterDemoRole(it) }
                    )
                    AuthMode.REGISTER_CUSTOMER -> CustomerRegisterForm(
                        onSubmit = { name, email, phone, pass, city ->
                            vm.registerCustomer(name, email, phone, pass, city)
                        },
                        onBack = { mode = AuthMode.LOGIN }
                    )
                    AuthMode.REGISTER_RESTAURANT -> RestaurantRegisterForm(
                        onSubmit = { owner, rest, cat, desc, email, phone, addr, city, hrs, bank, iban, doc, pass ->
                            vm.registerRestaurant(owner, rest, cat, desc, email, phone, addr, city, hrs, bank, iban, doc, pass)
                        },
                        onBack = { mode = AuthMode.LOGIN }
                    )
                    AuthMode.REGISTER_RIDER -> RiderRegisterForm(
                        onSubmit = { name, email, phone, cnic, vType, vReg, addr, city, doc, pass ->
                            vm.registerRider(name, email, phone, cnic, vType, vReg, addr, city, doc, pass)
                        },
                        onBack = { mode = AuthMode.LOGIN }
                    )
                }
            }
        }
    }

    if (showLanguageDialog) {
        LanguagePickerDialog(
            current = state.language,
            onSelect = { vm.setLanguage(it) },
            onDismiss = { showLanguageDialog = false }
        )
    }

    if (showResetDialog) {
        var resetEmail by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Reset Password") },
            text = {
                OutlinedTextField(
                    value = resetEmail,
                    onValueChange = { resetEmail = it },
                    label = { Text("Registered Email") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    vm.resetPassword(resetEmail)
                    showResetDialog = false
                }) { Text("Send Reset") }
            },
            dismissButton = { TextButton(onClick = { showResetDialog = false }) { Text("Cancel") } }
        )
    }

    if (showSupabaseDialog) {
        var url by remember { mutableStateOf("") }
        var anon by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSupabaseDialog = false },
            title = { Text("Supabase Cloud Endpoint") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Optional: connect your live Supabase PostgreSQL project. Only use your public anon key here — never enter a service_role key.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SkarduTextSecondary
                    )
                    OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("Supabase Project URL") }, singleLine = true)
                    OutlinedTextField(value = anon, onValueChange = { anon = it }, label = { Text("Public Anon Key") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.configureSupabase(url, anon)
                    showSupabaseDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showSupabaseDialog = false }) { Text("Close") } }
        )
    }
}

@Composable
private fun LoginSection(
    onLogin: (String, String) -> Unit,
    onForgotPassword: () -> Unit,
    onNavigateRegister: (AuthMode) -> Unit,
    onDemoRole: (UserRole) -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPass by remember { mutableStateOf(false) }

    Card(
        colors = CardDefaults.cardColors(containerColor = SkarduWhite),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Sign In to Skardu Food", style = MaterialTheme.typography.headlineSmall)
            Text(
                "One unified account gateway for Customers, Restaurants, Riders, and Admins.",
                style = MaterialTheme.typography.bodySmall,
                color = SkarduTextSecondary
            )

            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Email Address") },
                leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("login_email_input")
            )

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Password") },
                leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                trailingIcon = {
                    IconButton(onClick = { showPass = !showPass }) {
                        Icon(if (showPass) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility, contentDescription = "Toggle password")
                    }
                },
                visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("login_password_input")
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onForgotPassword) {
                    Text("Forgot password?")
                }
            }

            Button(
                onClick = { onLogin(email, password) },
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("login_submit_btn"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Sign In", style = MaterialTheme.typography.titleMedium)
            }
        }
    }

    // Registration Role Cards
    Card(
        colors = CardDefaults.cardColors(containerColor = SkarduWhite),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("New to Skardu Food?", style = MaterialTheme.typography.titleMedium)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onNavigateRegister(AuthMode.REGISTER_CUSTOMER) },
                    modifier = Modifier.weight(1f).testTag("register_customer_btn")
                ) {
                    Text("Customer", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onNavigateRegister(AuthMode.REGISTER_RESTAURANT) },
                    modifier = Modifier.weight(1f).testTag("register_restaurant_btn")
                ) {
                    Text("Restaurant", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onNavigateRegister(AuthMode.REGISTER_RIDER) },
                    modifier = Modifier.weight(1f).testTag("register_rider_btn")
                ) {
                    Text("Rider", maxLines = 1)
                }
            }
        }
    }

    // Development-only Demo Mode (No public admin credentials exposed)
    Card(
        colors = CardDefaults.cardColors(containerColor = SkarduNavyContainer.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.DeveloperMode, contentDescription = null, tint = SkarduNavy)
                Spacer(Modifier.width(8.dp))
                Text("Development Demo Sandbox", style = MaterialTheme.typography.titleMedium, color = SkarduNavy)
            }
            Text(
                "Instantly switch between the four role dashboards to test end-to-end orders, dispatch, and platform oversight.",
                style = MaterialTheme.typography.bodySmall,
                color = SkarduTextSecondary
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onDemoRole(UserRole.CUSTOMER) },
                    colors = ButtonDefaults.buttonColors(containerColor = SkarduCrimson),
                    modifier = Modifier.weight(1f).testTag("demo_customer_btn")
                ) { Text("Customer", maxLines = 1) }

                Button(
                    onClick = { onDemoRole(UserRole.RESTAURANT) },
                    colors = ButtonDefaults.buttonColors(containerColor = SkarduNavy),
                    modifier = Modifier.weight(1f).testTag("demo_restaurant_btn")
                ) { Text("Kitchen", maxLines = 1) }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onDemoRole(UserRole.RIDER) },
                    colors = ButtonDefaults.buttonColors(containerColor = SkarduEmerald),
                    modifier = Modifier.weight(1f).testTag("demo_rider_btn")
                ) { Text("Rider", maxLines = 1) }

                OutlinedButton(
                    onClick = { onDemoRole(UserRole.ADMIN) },
                    modifier = Modifier.weight(1f).testTag("demo_admin_btn")
                ) { Text("Admin Sandbox", maxLines = 1) }
            }
        }
    }
}

@Composable
private fun CustomerRegisterForm(
    onSubmit: (String, String, String, String, String) -> Unit,
    onBack: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("Skardu") }
    var password by remember { mutableStateOf("") }

    Card(colors = CardDefaults.cardColors(containerColor = SkarduWhite), shape = RoundedCornerShape(20.dp)) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Customer Registration", style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Pakistan Mobile (03XX-XXXXXXX)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
            CityDropdown(selectedCity = city, onSelect = { city = it })
            OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("Password (min 6 chars)") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = onBack, modifier = Modifier.weight(1f)) { Text("Back") }
                Button(onClick = { onSubmit(name, email, phone, password, city) }, modifier = Modifier.weight(1f)) { Text("Create Account") }
            }
        }
    }
}

@Composable
private fun RestaurantRegisterForm(
    onSubmit: (String, String, String, String, String, String, String, String, String, String, String, String, String) -> Unit,
    onBack: () -> Unit
) {
    var ownerName by remember { mutableStateOf("") }
    var restName by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Pakistani Food") }
    var desc by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("Skardu") }
    var hours by remember { mutableStateOf("09:00 - 23:00") }
    var bankName by remember { mutableStateOf("") }
    var iban by remember { mutableStateOf("") }
    var docRef by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) docRef = uri.lastPathSegment ?: "license_selected.jpg"
    }

    Card(colors = CardDefaults.cardColors(containerColor = SkarduWhite), shape = RoundedCornerShape(20.dp)) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Restaurant Partner Application", style = MaterialTheme.typography.headlineSmall)
            Text("Requires Super Admin verification before your menu goes live.", style = MaterialTheme.typography.bodySmall, color = SkarduAmber)
            OutlinedTextField(value = restName, onValueChange = { restName = it }, label = { Text("Restaurant Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = ownerName, onValueChange = { ownerName = it }, label = { Text("Owner Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Primary Category (e.g. Pakistani Food)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone (03XX-XXXXXXX)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Business Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Street Address") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            CityDropdown(selectedCity = city, onSelect = { city = it })
            OutlinedTextField(value = hours, onValueChange = { hours = it }, label = { Text("Opening Hours") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = bankName, onValueChange = { bankName = it }, label = { Text("Bank Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = iban, onValueChange = { iban = it }, label = { Text("Bank IBAN / Account") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedButton(
                onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Outlined.UploadFile, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (docRef.isBlank()) "Attach License / Logo Photo" else "Attached: $docRef")
            }
            OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("Password") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = onBack, modifier = Modifier.weight(1f)) { Text("Back") }
                Button(
                    onClick = { onSubmit(ownerName, restName, category, desc, email, phone, address, city, hours, bankName, iban, docRef, password) },
                    modifier = Modifier.weight(1f)
                ) { Text("Submit") }
            }
        }
    }
}

@Composable
private fun RiderRegisterForm(
    onSubmit: (String, String, String, String, String, String, String, String, String, String) -> Unit,
    onBack: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var cnic by remember { mutableStateOf("") }
    var vehicleType by remember { mutableStateOf("Motorcycle") }
    var vehicleReg by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("Skardu") }
    var docRef by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) docRef = uri.lastPathSegment ?: "cnic_photo.jpg"
    }

    Card(colors = CardDefaults.cardColors(containerColor = SkarduWhite), shape = RoundedCornerShape(20.dp)) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Delivery Rider Application", style = MaterialTheme.typography.headlineSmall)
            Text("Admin verification of CNIC & vehicle registration is required before going online.", style = MaterialTheme.typography.bodySmall, color = SkarduAmber)
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone (03XX-XXXXXXX)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = cnic, onValueChange = { cnic = it }, label = { Text("CNIC (e.g. 71101-XXXXXXX-X)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = vehicleType, onValueChange = { vehicleType = it }, label = { Text("Vehicle Type (Motorcycle / E-Bike)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = vehicleReg, onValueChange = { vehicleReg = it }, label = { Text("Vehicle Registration (e.g. GB-SKD-1234)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Residential Address") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            CityDropdown(selectedCity = city, onSelect = { city = it })
            OutlinedButton(
                onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Outlined.Badge, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (docRef.isBlank()) "Attach CNIC / Photo" else "Attached: $docRef")
            }
            OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("Password") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = onBack, modifier = Modifier.weight(1f)) { Text("Back") }
                Button(
                    onClick = { onSubmit(name, email, phone, cnic, vehicleType, vehicleReg, address, city, docRef, password) },
                    modifier = Modifier.weight(1f)
                ) { Text("Apply") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CityDropdown(selectedCity: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }, modifier = modifier) {
        OutlinedTextField(
            value = selectedCity,
            onValueChange = {},
            readOnly = true,
            label = { Text("Service City (Gilgit-Baltistan)") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.menuAnchor().fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            GbRegions.allCities.forEach { city ->
                DropdownMenuItem(
                    text = { Text(city) },
                    onClick = { onSelect(city); expanded = false }
                )
            }
        }
    }
}
