package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContactPhone
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.CountryDialCode
import com.example.data.CountryDialCodes
import com.example.data.IndiaOfflineGazetteer
import com.example.data.ShelterAndRouteRepository
import com.example.model.EmergencyContact
import com.example.model.UserProfile
import com.example.ui.theme.EmergencyFlareRed
import com.example.ui.theme.MonoCaptionStyle
import com.example.ui.theme.RescueEmerald
import com.example.ui.theme.SagarRakshaTheme
import com.example.ui.theme.SignalCyan
import com.google.firebase.Firebase
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun signOutUser(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {},
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val scope = rememberCoroutineScope()

    var selectedCountryIso by rememberSaveable { mutableStateOf(CountryDialCodes.defaultIndia.isoCode) }
    var selectedCountryName by rememberSaveable { mutableStateOf(CountryDialCodes.defaultIndia.name) }
    var selectedCountryDial by rememberSaveable { mutableStateOf(CountryDialCodes.defaultIndia.dialCode) }
    val selectedCountry = CountryDialCode(selectedCountryIso, selectedCountryName, selectedCountryDial)
    var showCountryPicker by remember { mutableStateOf(false) }
    var localPhoneInput by rememberSaveable { mutableStateOf("") }
    var otpInput by rememberSaveable { mutableStateOf("") }
    var verificationId by rememberSaveable { mutableStateOf<String?>(null) }
    var resendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }
    var resendSecondsRemaining by remember { mutableIntStateOf(0) }
    var resendTrigger by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    // One-time sign-in: skip AuthScreen immediately if user session already exists
    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser != null) {
            onAuthSuccess()
        }
    }

    LaunchedEffect(verificationId, resendTrigger) {
        if (verificationId != null) {
            resendSecondsRemaining = 60
            while (resendSecondsRemaining > 0) {
                delay(1_000L)
                resendSecondsRemaining--
            }
        }
    }

    fun signInWithPhoneCredential(credential: PhoneAuthCredential) {
        scope.launch {
            isLoading = true
            errorMessage = null
            try {
                Firebase.auth.signInWithCredential(credential).await()
                isLoading = false
                onAuthSuccess()
            } catch (e: Exception) {
                isLoading = false
                errorMessage = e.localizedMessage ?: "OTP verification failed. Please check the code and try again."
            }
        }
    }

    fun startPhoneVerification(forceResend: Boolean) {
        val e164 = CountryDialCodes.formatE164(selectedCountry.dialCode, localPhoneInput)
        if (!CountryDialCodes.isValidInternationalPhone(e164)) {
            errorMessage = "Please enter a valid mobile number with country code (e.g. $e164)."
            return
        }
        val hostActivity = activity
        if (hostActivity == null) {
            errorMessage = "Unable to launch verification from this context."
            return
        }

        isLoading = true
        errorMessage = null
        statusMessage = null

        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                statusMessage = "Mobile number automatically verified."
                signInWithPhoneCredential(credential)
            }

            override fun onVerificationFailed(e: FirebaseException) {
                isLoading = false
                val code = (e as? FirebaseAuthException)?.errorCode
                Log.e("PhoneAuth", "Phone verification failed (code=$code)", e)
                val rawMessage = e.localizedMessage.orEmpty()
                errorMessage = when {
                    code == "ERROR_OPERATION_NOT_ALLOWED" &&
                        (rawMessage.contains("region", ignoreCase = true) || rawMessage.contains("17006")) ->
                        "SMS cannot be sent to this country/region yet. In Firebase Console -> Authentication -> Settings -> SMS region policy, allow this country/region (or add a test phone number under Sign-in method -> Phone)."
                    code == "ERROR_OPERATION_NOT_ALLOWED" ->
                        "Phone OTP sign-in is not enabled in Firebase Console (Authentication -> Sign-in method -> Phone)."
                    code == "ERROR_INVALID_PHONE_NUMBER" ->
                        "Invalid international mobile number format ($e164). Please check country code and digits."
                    code == "ERROR_TOO_MANY_REQUESTS" || code == "ERROR_QUOTA_EXCEEDED" ->
                        "SMS verification quota reached temporarily. Please try again in a few minutes."
                    code == "ERROR_APP_NOT_AUTHORIZED" || code == "ERROR_MISSING_CLIENT_IDENTIFIER" ->
                        "App verification failed ($code). Ensure Phone sign-in is enabled and SHA-1 & SHA-256 certificates are registered in Firebase Console, or add a test phone number for emulator testing."
                    code == "ERROR_CAPTCHA_CHECK_FAILED" || code == "ERROR_WEB_CONTEXT_CANCELED" ->
                        "reCAPTCHA verification did not complete ($code). Ensure a browser/Chrome is available on the device and retry."
                    rawMessage.contains("Integrity", ignoreCase = true) ||
                        rawMessage.contains("reCAPTCHA", ignoreCase = true) ->
                        "Device integrity/reCAPTCHA check failed: $rawMessage. Update Google Play Store & Chrome on the device, or configure reCAPTCHA / test phone numbers in Firebase Console."
                    rawMessage.isNotBlank() -> rawMessage
                    else -> "Verification failed. Please check internet connection and try again."
                }
            }

            override fun onCodeSent(
                vId: String,
                token: PhoneAuthProvider.ForceResendingToken,
            ) {
                isLoading = false
                verificationId = vId
                resendToken = token
                resendTrigger++
                statusMessage = "6-digit OTP sent via SMS to $e164"
            }
        }

        val builder = PhoneAuthOptions.newBuilder(Firebase.auth)
            .setPhoneNumber(e164)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(hostActivity)
            .setCallbacks(callbacks)

        if (forceResend && resendToken != null) {
            builder.setForceResendingToken(resendToken!!)
        }

        PhoneAuthProvider.verifyPhoneNumber(builder.build())
    }

    if (showCountryPicker) {
        CountryCodePickerDialog(
            currentSelection = selectedCountry,
            onDismiss = { showCountryPicker = false },
            onSelectCountry = { country ->
                selectedCountryIso = country.isoCode
                selectedCountryName = country.name
                selectedCountryDial = country.dialCode
                showCountryPicker = false
            },
        )
    }

    SagarRakshaTheme {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            color = MaterialTheme.colorScheme.background,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_maritime_hero),
                    contentDescription = "SagarRaksha Safety",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(175.dp)
                        .clip(RoundedCornerShape(20.dp)),
                    contentScale = ContentScale.Crop,
                )

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = null,
                        tint = SignalCyan,
                        modifier = Modifier.size(30.dp),
                    )
                    Text(
                        text = "SagarRaksha",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "One-Time Mobile OTP Sign In (Worldwide)",
                    style = MaterialTheme.typography.titleSmall,
                    color = SignalCyan,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "No email ID required. Verify any international mobile number once using SMS OTP to access offline India maps, shelters, and safety alerts.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(modifier = Modifier.height(16.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (verificationId == null) {
                            Text(
                                text = "Select Country Code & Enter Mobile Number",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                OutlinedButton(
                                    onClick = { showCountryPicker = true },
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 56.dp)
                                        .testTag("country_code_selector_btn"),
                                    border = BorderStroke(1.dp, SignalCyan),
                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                ) {
                                    Text(
                                        text = "${selectedCountry.isoCode} ${selectedCountry.dialCode}",
                                        style = MonoCaptionStyle,
                                        fontWeight = FontWeight.Bold,
                                        color = SignalCyan,
                                    )
                                    Icon(
                                        imageVector = Icons.Filled.ArrowDropDown,
                                        contentDescription = "Choose country code",
                                        tint = SignalCyan,
                                    )
                                }

                                OutlinedTextField(
                                    value = localPhoneInput,
                                    onValueChange = { input ->
                                        localPhoneInput = input.filter { it.isDigit() || it == ' ' || it == '-' }
                                    },
                                    label = { Text("Mobile Number") },
                                    placeholder = { Text("9876543210") },
                                    leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("phone_auth_number_input"),
                                )
                            }

                            val previewNumber = CountryDialCodes.formatE164(selectedCountry.dialCode, localPhoneInput)
                            Text(
                                text = "Selected: ${selectedCountry.name} • $previewNumber",
                                style = MonoCaptionStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )

                            Button(
                                onClick = { startPhoneVerification(forceResend = false) },
                                enabled = !isLoading,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 52.dp)
                                    .testTag("send_otp_button"),
                            ) {
                                if (isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp,
                                    )
                                } else {
                                    Text("Send SMS OTP", fontWeight = FontWeight.Bold)
                                }
                            }
                        } else {
                            val formatted = CountryDialCodes.formatE164(selectedCountry.dialCode, localPhoneInput)
                            Text(
                                text = "Enter 6-Digit OTP sent to $formatted",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = SignalCyan,
                            )

                            OutlinedTextField(
                                value = otpInput,
                                onValueChange = { input ->
                                    otpInput = input.filter { it.isDigit() }.take(6)
                                },
                                label = { Text("6-Digit OTP Code") },
                                leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("otp_code_input"),
                            )

                            Button(
                                onClick = {
                                    val vId = verificationId
                                    val code = otpInput.trim()
                                    if (vId.isNullOrBlank() || code.length < 6) {
                                        errorMessage = "Please enter the 6-digit OTP code."
                                    } else {
                                        signInWithPhoneCredential(PhoneAuthProvider.getCredential(vId, code))
                                    }
                                },
                                enabled = !isLoading,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 52.dp)
                                    .testTag("verify_otp_button"),
                            ) {
                                if (isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp,
                                    )
                                } else {
                                    Text("Verify OTP & Sign In", fontWeight = FontWeight.Bold)
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                TextButton(
                                    onClick = {
                                        verificationId = null
                                        otpInput = ""
                                        errorMessage = null
                                        statusMessage = null
                                    },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                                ) {
                                    Text("Change Number")
                                }
                                TextButton(
                                    onClick = { startPhoneVerification(forceResend = true) },
                                    enabled = resendSecondsRemaining == 0 && !isLoading,
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                                ) {
                                    Text(
                                        if (resendSecondsRemaining > 0) "Resend (${resendSecondsRemaining}s)"
                                        else "Resend OTP"
                                    )
                                }
                            }
                        }

                        statusMessage?.let { info ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                                border = BorderStroke(1.dp, RescueEmerald),
                            ) {
                                Text(
                                    text = info,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }

                        errorMessage?.let { msg ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                                border = BorderStroke(1.dp, EmergencyFlareRed),
                            ) {
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CountryCodePickerDialog(
    currentSelection: CountryDialCode,
    onDismiss: () -> Unit,
    onSelectCountry: (CountryDialCode) -> Unit,
) {
    var searchQuery by remember { mutableStateOf("") }
    var customDialInput by remember { mutableStateOf("") }
    val filteredCountries = remember(searchQuery) { CountryDialCodes.search(searchQuery) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, SignalCyan),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Filled.Public, contentDescription = null, tint = SignalCyan)
                        Text(
                            text = "Select Country Code",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close country picker")
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search country or dial code (+91, +1, +44...)") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("country_search_input"),
                        )
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedTextField(
                                value = customDialInput,
                                onValueChange = { customDialInput = it.filter { ch -> ch.isDigit() || ch == '+' }.take(5) },
                                label = { Text("Custom +Code") },
                                placeholder = { Text("+880") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            Button(
                                onClick = {
                                    val digits = customDialInput.filter { it.isDigit() }
                                    if (digits.isNotEmpty()) {
                                        onSelectCountry(CountryDialCode("INT", "Custom (+$digits)", "+$digits"))
                                    }
                                },
                                enabled = customDialInput.any { it.isDigit() },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                            ) {
                                Text("Use")
                            }
                        }
                    }

                    items(filteredCountries, key = { "${it.isoCode}_${it.dialCode}" }) { country ->
                        val isSelected = country.isoCode == currentSelection.isoCode &&
                            country.dialCode == currentSelection.dialCode
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectCountry(country) }
                                .testTag("country_item_${country.isoCode}"),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                            ),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "${country.isoCode}  •  ${country.name}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = country.dialCode,
                                    style = MonoCaptionStyle,
                                    fontWeight = FontWeight.Bold,
                                    color = SignalCyan,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileRegistrationScreen(
    existingProfile: UserProfile?,
    currentGnssLat: Double,
    currentGnssLon: Double,
    isSaving: Boolean,
    saveError: String?,
    onSaveRegistration: (
        fullName: String,
        mobileNumber: String,
        emergencyContacts: List<EmergencyContact>,
        homeLabel: String,
        homeLat: Double,
        homeLon: Double,
    ) -> Unit,
    onSignOut: () -> Unit,
    onCancelEdit: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val authVerifiedPhone = remember { Firebase.auth.currentUser?.phoneNumber.orEmpty() }
    var fullName by remember(existingProfile) { mutableStateOf(existingProfile?.fullName ?: "") }
    var mobileNumber by remember(existingProfile, authVerifiedPhone) {
        mutableStateOf(
            existingProfile?.mobileNumber?.takeIf { it.isNotBlank() } ?: authVerifiedPhone
        )
    }
    val contacts = remember(existingProfile) {
        mutableStateListOf<EmergencyContact>().apply {
            val initial = existingProfile?.emergencyContacts.orEmpty()
            if (initial.isEmpty()) {
                add(EmergencyContact("", ""))
            } else {
                addAll(initial)
            }
        }
    }

    var homeLabel by remember(existingProfile) {
        mutableStateOf(existingProfile?.homeLabel ?: "Puri, Odisha")
    }
    var homeLat by remember(existingProfile) { mutableStateOf(existingProfile?.homeLat ?: currentGnssLat) }
    var homeLon by remember(existingProfile) { mutableStateOf(existingProfile?.homeLon ?: currentGnssLon) }
    var locationSearchQuery by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val geocodeRepo = remember { ShelterAndRouteRepository() }
    var matchingHubs by remember { mutableStateOf(IndiaOfflineGazetteer.searchLocations("").take(6)) }
    var isGeocodingHome by remember { mutableStateOf(false) }

    LaunchedEffect(locationSearchQuery) {
        val q = locationSearchQuery.trim()
        val offline = IndiaOfflineGazetteer.searchLocations(q).take(6)
        matchingHubs = offline
        if (q.length >= 2) {
            delay(350L)
            isGeocodingHome = true
            val online = runCatching { geocodeRepo.geocodeIndiaLocationsOnline(context, q) }.getOrDefault(emptyList())
            matchingHubs = (online + offline).distinctBy {
                "${it.name.lowercase()}_${(it.lat * 20).toInt()}_${(it.lon * 20).toInt()}"
            }.take(8)
            isGeocodingHome = false
        } else {
            isGeocodingHome = false
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
        color = MaterialTheme.colorScheme.background,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Complete Registration",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Required for emergency alerts & safe-zone tracking",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (onCancelEdit != null) {
                        OutlinedButton(
                            onClick = onCancelEdit,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        ) {
                            Text("Cancel")
                        }
                    } else {
                        OutlinedButton(
                            onClick = onSignOut,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        ) {
                            Text("Sign Out")
                        }
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Personal Details",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        OutlinedTextField(
                            value = fullName,
                            onValueChange = { fullName = it },
                            label = { Text("Full Name *") },
                            leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("reg_full_name_input"),
                        )
                        OutlinedTextField(
                            value = mobileNumber,
                            onValueChange = { mobileNumber = it },
                            label = { Text("Your Mobile Number (with Country Code) *") },
                            leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("reg_mobile_input"),
                        )
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, RescueEmerald.copy(alpha = 0.6f)),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Filled.ContactPhone, contentDescription = null, tint = RescueEmerald)
                            Text(
                                text = "Emergency Contacts (1 Required)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        contacts.forEachIndexed { idx, contact ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = if (idx == 0) "Primary Contact (Compulsory) *" else "Additional Contact ${idx + 1} (Optional)",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (idx == 0) RescueEmerald else SignalCyan,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        if (idx > 0) {
                                            IconButton(
                                                onClick = { contacts.removeAt(idx) },
                                                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                                            ) {
                                                Icon(Icons.Filled.Delete, contentDescription = "Remove contact", tint = EmergencyFlareRed)
                                            }
                                        }
                                    }
                                    OutlinedTextField(
                                        value = contact.name,
                                        onValueChange = { newName ->
                                            contacts[idx] = contact.copy(name = newName)
                                        },
                                        label = { Text("Contact Name *") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("reg_emg_name_$idx"),
                                    )
                                    OutlinedTextField(
                                        value = contact.phone,
                                        onValueChange = { newPhone ->
                                            contacts[idx] = contact.copy(phone = newPhone)
                                        },
                                        label = { Text("Contact Mobile Number *") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("reg_emg_phone_$idx"),
                                    )
                                }
                            }
                        }

                        if (contacts.size < 10) {
                            OutlinedButton(
                                onClick = { contacts.add(EmergencyContact("", "")) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("add_emergency_contact_btn"),
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add Another Emergency Contact (Optional)")
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Filled.LocationOn, contentDescription = null, tint = SignalCyan)
                            Text(
                                text = "Your Home / Base Location (All India)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Text(
                            text = "Selected: $homeLabel (${"%.4f".format(homeLat)}, ${"%.4f".format(homeLon)})",
                            style = MaterialTheme.typography.bodySmall,
                            color = SignalCyan,
                        )
                        OutlinedButton(
                            onClick = {
                                val nearest = IndiaOfflineGazetteer.nearestHub(currentGnssLat, currentGnssLon)
                                homeLabel = "${nearest.name}, ${nearest.state}"
                                homeLat = currentGnssLat
                                homeLon = currentGnssLon
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp),
                        ) {
                            Text("Use Current Device GNSS Location")
                        }
                        OutlinedTextField(
                            value = locationSearchQuery,
                            onValueChange = { locationSearchQuery = it },
                            label = { Text("Search city, landmark, or street in India") },
                            placeholder = { Text("e.g. MG Road Bengaluru, Park Street Kolkata") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            trailingIcon = {
                                if (isGeocodingHome) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = SignalCyan,
                                    )
                                }
                            },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        matchingHubs.forEach { hub ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        homeLabel = "${hub.name}, ${hub.state}"
                                        homeLat = hub.lat
                                        homeLon = hub.lon
                                    },
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text("${hub.name}, ${hub.state}", style = MaterialTheme.typography.bodyMedium)
                                    Text(hub.regionTag, style = MaterialTheme.typography.labelSmall, color = SignalCyan)
                                }
                            }
                        }
                    }
                }
            }

            item {
                val activeError = validationError ?: saveError
                if (activeError != null) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        border = BorderStroke(1.dp, EmergencyFlareRed),
                    ) {
                        Text(
                            text = activeError,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }

                Button(
                    onClick = {
                        val cleanName = fullName.trim()
                        val cleanPhone = mobileNumber.trim()
                        val validContacts = contacts
                            .map { EmergencyContact(it.name.trim(), it.phone.trim()) }
                            .filter { it.name.isNotBlank() || it.phone.isNotBlank() }

                        when {
                            cleanName.length < 2 -> validationError = "Please enter your full name (at least 2 characters)."
                            cleanPhone.length < 8 -> validationError = "Please enter a valid mobile number (at least 8 digits)."
                            validContacts.isEmpty() || validContacts.first().name.isBlank() || validContacts.first().phone.length < 7 ->
                                validationError = "At least one emergency contact with name and phone number is compulsory."
                            validContacts.any { it.name.isBlank() || it.phone.length < 7 } ->
                                validationError = "Each added emergency contact must have both a name and valid phone number."
                            else -> {
                                validationError = null
                                onSaveRegistration(
                                    cleanName,
                                    cleanPhone,
                                    validContacts,
                                    homeLabel,
                                    homeLat,
                                    homeLon,
                                )
                            }
                        }
                    },
                    enabled = !isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 52.dp)
                        .testTag("save_registration_btn"),
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Text("Save & Continue to SagarRaksha", fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
