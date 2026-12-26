package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.os.Looper
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AirlineSeatReclineNormal
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.firebase.onGoogleSignInClicked
import com.example.data.firebase.signOutUser
import com.example.data.models.CrowdStatus
import com.example.data.models.LiveBusLocation
import com.example.data.repository.LiveBusRepository
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.LiquidGlassPrimaryButton
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AlertRose
import com.example.ui.theme.BusBlueDeep
import com.example.ui.theme.BusBluePrimary
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.viewmodel.LiveBusesUiState
import com.example.ui.viewmodel.LiveMapViewModel
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import org.json.JSONArray
import org.json.JSONObject

private const val SMILA_LAT = 49.2225
private const val SMILA_LNG = 31.8725

private val QUICK_BUS_NUMBERS = listOf("3", "4", "5", "17", "30", "32", "34", "39", "40", "41", "48", "49", "302")

/**
 * Auth-gated root entry for the Live Bus Map feature.
 * Firestore ViewModel and listeners are NEVER instantiated until currentUser != null.
 */
@Composable
fun LiveMapRoute(
    currentUser: FirebaseUser?,
    isDarkTheme: Boolean,
    isExpandedScreen: Boolean,
    contentBottomPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    if (currentUser == null) {
        LiveMapAuthGate(
            contentBottomPadding = contentBottomPadding,
            modifier = modifier
        )
    } else {
        key(currentUser.uid) {
            LiveMapAuthenticatedScreen(
                currentUser = currentUser,
                isDarkTheme = isDarkTheme,
                isExpandedScreen = isExpandedScreen,
                contentBottomPadding = contentBottomPadding,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun LiveMapAuthGate(
    contentBottomPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(contentBottomPadding)
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        LiquidGlassCard(
            strong = true,
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .testTag("map_auth_card"),
            contentPadding = PaddingValues(24.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(BusBluePrimary.copy(alpha = 0.16f))
                    .align(Alignment.CenterHorizontally),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(34.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Жива карта автобусів Сміли",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Увійдіть через Google, щоб бачити автобуси на карті в реальному часі та ділитися геоданими маршруту, у якому ви їдете.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (authError != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AlertRose.copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = authError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = AlertRose,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            LiquidGlassPrimaryButton(
                text = "Увійти через Google",
                icon = Icons.Default.GpsFixed,
                isLoading = isLoading,
                onClick = {
                    authError = null
                    isLoading = true
                    onGoogleSignInClicked(
                        context = context,
                        credentialManager = credentialManager,
                        onAuthSuccess = { isLoading = false },
                        onAuthError = { msg ->
                            isLoading = false
                            authError = msg
                        },
                        scope = scope,
                        onAuthCancelled = { isLoading = false }
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("google_sign_in_button")
            )
        }
    }
}

@SuppressLint("SetJavaScriptEnabled", "MissingPermission")
@Composable
private fun LiveMapAuthenticatedScreen(
    currentUser: FirebaseUser,
    isDarkTheme: Boolean,
    isExpandedScreen: Boolean,
    contentBottomPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: LiveMapViewModel = viewModel(
        key = currentUser.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                LiveMapViewModel(LiveBusRepository(db), currentUser.uid)
            }
        }
    )

    val liveState by viewModel.liveBusesState.collectAsStateWithLifecycle()
    val busNumberInput by viewModel.busNumberInput.collectAsStateWithLifecycle()
    val filterBusNumber by viewModel.filterBusNumber.collectAsStateWithLifecycle()
    val selectedCrowdStatus by viewModel.selectedCrowdStatus.collectAsStateWithLifecycle()
    val isSharing by viewModel.isSharing.collectAsStateWithLifecycle()
    val isPublishing by viewModel.isPublishing.collectAsStateWithLifecycle()
    val myLocation by viewModel.myLocation.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val errorBanner by viewModel.errorBanner.collectAsStateWithLifecycle()

    val firstName = remember(currentUser.displayName) {
        currentUser.displayName?.trim()?.split(" ")?.firstOrNull()?.take(24) ?: "Пасажир"
    }

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var mapReady by remember { mutableStateOf(false) }

    val fusedLocationClient = remember(context) {
        LocationServices.getFusedLocationProviderClient(context)
    }

    fun hasLocationPermission(): Boolean {
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return coarse || fine
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = (grants[Manifest.permission.ACCESS_FINE_LOCATION] == true) ||
            (grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true)
        if (granted) {
            viewModel.validateAndStartSharing()
        } else {
            viewModel.reportLocationError("Надайте дозвіл на геолокацію, щоб ділитися рухом автобуса.")
        }
    }

    // Foreground GPS updates ONLY while sharing is enabled and user granted permission
    DisposableEffect(isSharing) {
        if (!isSharing || !hasLocationPermission()) {
            onDispose { }
        } else {
            val callback = object : LocationCallback() {
                override fun onLocationResult(result: LocationResult) {
                    val loc = result.lastLocation ?: return
                    viewModel.publishLocation(loc.latitude, loc.longitude, firstName)
                }
            }
            val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 8000L)
                .setMinUpdateIntervalMillis(5000L)
                .build()

            try {
                fusedLocationClient.lastLocation.addOnSuccessListener { loc ->
                    if (loc != null) {
                        viewModel.publishLocation(loc.latitude, loc.longitude, firstName)
                    }
                }
                fusedLocationClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
            } catch (_: SecurityException) {
                viewModel.reportLocationError("Дозвіл на геолокацію було відкликано.")
            }

            onDispose {
                fusedLocationClient.removeLocationUpdates(callback)
            }
        }
    }

    val allBuses = (liveState as? LiveBusesUiState.Success)?.buses.orEmpty()
    val visibleBuses = remember(allBuses, filterBusNumber) {
        if (filterBusNumber.isBlank()) allBuses
        else allBuses.filter { it.busNumber.toString() == filterBusNumber }
    }

    // Sync theme and live markers to Leaflet WebView
    LaunchedEffect(mapReady, isDarkTheme) {
        if (mapReady) {
            webViewRef?.evaluateJavascript("window.setMapTheme($isDarkTheme);", null)
        }
    }

    LaunchedEffect(mapReady, visibleBuses, currentUser.uid) {
        if (mapReady) {
            val jsonArray = JSONArray()
            visibleBuses.forEach { bus ->
                val updatedEpochMs = (bus.updatedAt ?: bus.createdAt)?.toDate()?.time
                val freshText = formatFreshness(updatedEpochMs)
                jsonArray.put(
                    JSONObject().apply {
                        put("id", bus.id)
                        put("busNumber", bus.busNumber)
                        put("lat", bus.latitude)
                        put("lng", bus.longitude)
                        put("label", bus.displayName ?: "Пасажир")
                        put("updatedText", freshText)
                        put("statusCode", bus.crowdStatus ?: "")
                        put("statusText", CrowdStatus.labelUk(bus.crowdStatus) ?: "")
                        put("isMe", bus.userId == currentUser.uid)
                    }
                )
            }
            val escaped = JSONObject.quote(jsonArray.toString())
            webViewRef?.evaluateJavascript("window.updateBuses($escaped);", null)
        }
    }

    val onRequestStartSharing = {
        val valid = busNumberInput.toLongOrNull()?.let { it in 1L..9999L } == true
        if (!valid) {
            viewModel.validateAndStartSharing()
        } else if (hasLocationPermission()) {
            viewModel.validateAndStartSharing()
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION
                )
            )
        }
    }

    val onFocusBus: (Double, Double) -> Unit = { lat, lng ->
        webViewRef?.evaluateJavascript("window.focusPoint($lat, $lng, 16);", null)
    }

    val onSignOut = {
        signOutUser(
            credentialManager = credentialManager,
            scope = scope,
            onBeforeSignOut = {
                if (isSharing) {
                    viewModel.stopSharingSuspend()
                }
            }
        )
    }

    val mapBlock: @Composable (Modifier) -> Unit = { mapMod ->
        LiveMapCanvasCard(
            activeCount = visibleBuses.size,
            isDarkTheme = isDarkTheme,
            myLocation = myLocation,
            onWebViewCreated = { wv -> webViewRef = wv },
            onMapReady = { mapReady = true },
            onCenterSmila = {
                webViewRef?.evaluateJavascript("window.focusPoint($SMILA_LAT, $SMILA_LNG, 13);", null)
            },
            onCenterMe = {
                myLocation?.let { (lat, lng) ->
                    webViewRef?.evaluateJavascript("window.focusPoint($lat, $lng, 16);", null)
                } ?: run {
                    webViewRef?.evaluateJavascript("window.focusPoint($SMILA_LAT, $SMILA_LNG, 13);", null)
                }
            },
            onSignOut = onSignOut,
            modifier = mapMod
        )
    }

    val controlsAndList: @Composable (Modifier) -> Unit = { panelMod ->
        LiveSharingAndBusesPanel(
            busNumberInput = busNumberInput,
            onBusNumberChange = viewModel::onBusNumberInputChange,
            filterBusNumber = filterBusNumber,
            onFilterChange = viewModel::onFilterBusNumberChange,
            selectedCrowdStatus = selectedCrowdStatus,
            onSelectCrowdStatus = { status -> viewModel.onCrowdStatusSelected(status, firstName) },
            isSharing = isSharing,
            isPublishing = isPublishing,
            statusBanner = statusBanner,
            errorBanner = errorBanner,
            liveState = liveState,
            visibleBuses = visibleBuses,
            currentUserId = currentUser.uid,
            onStartSharing = { onRequestStartSharing() },
            onStopSharing = { viewModel.stopSharing() },
            onFocusBus = onFocusBus,
            contentBottomPadding = if (isExpandedScreen) PaddingValues(bottom = 16.dp) else contentBottomPadding,
            modifier = panelMod
        )
    }

    if (isExpandedScreen) {
        // Tablet / Expanded 2-pane layout: Map on left, Sharing + Active Buses on right
        Row(
            modifier = modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            mapBlock(
                Modifier
                    .weight(1.35f)
                    .fillMaxHeight()
            )
            controlsAndList(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }
    } else {
        // Phone compact layout: Map on top (~44% height), scrollable controls & live bus list below
        Column(
            modifier = modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 14.dp)
                .padding(top = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            mapBlock(
                Modifier
                    .fillMaxWidth()
                    .weight(0.45f)
                    .heightIn(min = 210.dp)
            )
            controlsAndList(
                Modifier
                    .fillMaxWidth()
                    .weight(0.55f)
            )
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun LiveMapCanvasCard(
    activeCount: Int,
    isDarkTheme: Boolean,
    myLocation: Pair<Double, Double>?,
    onWebViewCreated: (WebView) -> Unit,
    onMapReady: () -> Unit,
    onCenterSmila: () -> Unit,
    onCenterMe: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassPalette.current
    val shape = RoundedCornerShape(24.dp)

    Box(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .testTag("live_map_container")
    ) {
        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.cacheMode = WebSettings.LOAD_DEFAULT
                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            view?.evaluateJavascript("window.setMapTheme($isDarkTheme);", null)
                            onMapReady()
                        }
                    }
                    loadUrl("file:///android_asset/live_map.html")
                    onWebViewCreated(this)
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Top floating Liquid Glass status bar over map
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            LiquidGlassCard(
                strong = true,
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                modifier = Modifier.widthIn(max = 220.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(if (activeCount > 0) glass.liveTint else MaterialTheme.colorScheme.outline)
                    )
                    Text(
                        text = "На лінії: $activeCount",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                LiquidGlassCard(
                    strong = true,
                    shape = CircleShape,
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.size(48.dp)
                ) {
                    IconButton(
                        onClick = onCenterSmila,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("map_center_smila_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = "Центр Сміли",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                if (myLocation != null) {
                    LiquidGlassCard(
                        strong = true,
                        shape = CircleShape,
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier.size(48.dp)
                    ) {
                        IconButton(
                            onClick = onCenterMe,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("map_center_me_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.MyLocation,
                                contentDescription = "Моя геопозиція",
                                tint = LiveEmerald
                            )
                        }
                    }
                }

                LiquidGlassCard(
                    strong = true,
                    shape = CircleShape,
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.size(48.dp)
                ) {
                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("map_sign_out_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = "Вийти з акаунта",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveSharingAndBusesPanel(
    busNumberInput: String,
    onBusNumberChange: (String) -> Unit,
    filterBusNumber: String,
    onFilterChange: (String) -> Unit,
    selectedCrowdStatus: String?,
    onSelectCrowdStatus: (String?) -> Unit,
    isSharing: Boolean,
    isPublishing: Boolean,
    statusBanner: String?,
    errorBanner: String?,
    liveState: LiveBusesUiState,
    visibleBuses: List<LiveBusLocation>,
    currentUserId: String,
    onStartSharing: () -> Unit,
    onStopSharing: () -> Unit,
    onFocusBus: (Double, Double) -> Unit,
    contentBottomPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    val glass = LocalGlassPalette.current

    LazyColumn(
        modifier = modifier.testTag("live_map_panel"),
        contentPadding = PaddingValues(
            top = 2.dp,
            bottom = contentBottomPadding.calculateBottomPadding() + 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Sharing Control Card with strictly numeric bus input
        item {
            LiquidGlassCard(
                strong = true,
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.DirectionsBus,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Поділитися поїздкою в реальному часі",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Numeric-only bus number input field
                OutlinedTextField(
                    value = busNumberInput,
                    onValueChange = onBusNumberChange,
                    label = { Text("Номер автобуса (лише цифри)") },
                    placeholder = { Text("Напр. 30 або 302") },
                    prefix = {
                        Text(
                            text = "№ ",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    },
                    trailingIcon = {
                        if (busNumberInput.isNotEmpty() && !isSharing) {
                            IconButton(
                                onClick = { onBusNumberChange("") },
                                modifier = Modifier.testTag("map_bus_input_clear")
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Очистити номер")
                            }
                        }
                    },
                    enabled = !isSharing,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { focusManager.clearFocus() }
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("map_bus_number_input")
                )

                if (!isSharing) {
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(QUICK_BUS_NUMBERS) { num ->
                            LiquidGlassChip(
                                label = "№$num",
                                selected = busNumberInput == num,
                                onClick = { onBusNumberChange(num) },
                                modifier = Modifier.testTag("quick_bus_chip_$num")
                            )
                        }
                    }
                }

                // Quick passenger status tags (usable both before & during live broadcast)
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Статус у салоні (необов'язково)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.testTag("map_crowd_status_row")
                ) {
                    item {
                        LiquidGlassChip(
                            label = "Є вільні місця",
                            selected = selectedCrowdStatus == CrowdStatus.SEATS_AVAILABLE,
                            leadingIcon = Icons.Default.AirlineSeatReclineNormal,
                            onClick = { onSelectCrowdStatus(CrowdStatus.SEATS_AVAILABLE) },
                            modifier = Modifier.testTag("status_chip_seats")
                        )
                    }
                    item {
                        LiquidGlassChip(
                            label = "Заповнений",
                            selected = selectedCrowdStatus == CrowdStatus.CROWDED,
                            leadingIcon = Icons.Default.Groups,
                            onClick = { onSelectCrowdStatus(CrowdStatus.CROWDED) },
                            modifier = Modifier.testTag("status_chip_crowded")
                        )
                    }
                    item {
                        LiquidGlassChip(
                            label = "Затримується",
                            selected = selectedCrowdStatus == CrowdStatus.DELAYED,
                            leadingIcon = Icons.Default.Schedule,
                            onClick = { onSelectCrowdStatus(CrowdStatus.DELAYED) },
                            modifier = Modifier.testTag("status_chip_delayed")
                        )
                    }
                }

                if (statusBanner != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = glass.liveContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = statusBanner,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = glass.liveOnContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                if (errorBanner != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = AlertRose.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorBanner,
                            style = MaterialTheme.typography.bodySmall,
                            color = AlertRose,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (isSharing) {
                    LiquidGlassPrimaryButton(
                        text = "Зупинити трансляцію",
                        icon = Icons.Default.Stop,
                        isLoading = isPublishing,
                        accentGradient = listOf(AlertRose, Color(0xFFDC2626)),
                        onClick = onStopSharing,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("map_stop_sharing_btn")
                    )
                } else {
                    LiquidGlassPrimaryButton(
                        text = "Ділитися геоданими",
                        icon = Icons.Default.PlayArrow,
                        accentGradient = listOf(BusBluePrimary, BusBlueDeep),
                        onClick = {
                            focusManager.clearFocus()
                            onStartSharing()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("map_start_sharing_btn")
                    )
                }
            }
        }

        // Filter row for live map markers
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Активні автобуси",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                OutlinedTextField(
                    value = filterBusNumber,
                    onValueChange = onFilterChange,
                    placeholder = { Text("Фільтр №", style = MaterialTheme.typography.bodySmall) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    trailingIcon = {
                        if (filterBusNumber.isNotEmpty()) {
                            IconButton(onClick = { onFilterChange("") }) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Скинути фільтр",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .width(142.dp)
                        .testTag("map_filter_input")
                )
            }
        }

        when (liveState) {
            is LiveBusesUiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp))
                    }
                }
            }
            is LiveBusesUiState.Error -> {
                item {
                    LiquidGlassCard(contentPadding = PaddingValues(14.dp)) {
                        Text(
                            text = liveState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = AlertRose
                        )
                    }
                }
            }
            is LiveBusesUiState.Success -> {
                if (visibleBuses.isEmpty()) {
                    item {
                        LiquidGlassCard(contentPadding = PaddingValues(18.dp)) {
                            Text(
                                text = if (filterBusNumber.isBlank()) {
                                    "Поки ніхто не ділиться геоданими. Введіть номер свого автобуса вище, щоб стати першим на карті!"
                                } else {
                                    "Автобус №$filterBusNumber зараз не транслюється на карті."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    items(visibleBuses, key = { it.id.ifEmpty { it.userId } }) { bus ->
                        val isMe = bus.userId == currentUserId
                        val freshness = formatFreshness((bus.updatedAt ?: bus.createdAt)?.toDate()?.time)

                        LiquidGlassCard(
                            onClick = { onFocusBus(bus.latitude, bus.longitude) },
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            modifier = Modifier.testTag("live_bus_item_${bus.busNumber}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 58.dp, height = 40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isMe) LiveEmerald else BusBluePrimary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "№${bus.busNumber}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isMe) "Ви • Автобус №${bus.busNumber}" else (bus.displayName ?: "Пасажир"),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Оновлено: $freshness",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val statusLabel = CrowdStatus.labelUk(bus.crowdStatus)
                                    if (statusLabel != null) {
                                        Spacer(modifier = Modifier.height(5.dp))
                                        val (pillBg, pillFg) = when (bus.crowdStatus) {
                                            CrowdStatus.SEATS_AVAILABLE -> glass.liveContainer to glass.liveOnContainer
                                            CrowdStatus.CROWDED -> AccentGold.copy(alpha = 0.22f) to if (glass.isDark) Color(0xFFFCD34D) else Color(0xFFB45309)
                                            CrowdStatus.DELAYED -> AlertRose.copy(alpha = 0.20f) to if (glass.isDark) Color(0xFFFCA5A5) else Color(0xFFB91C1C)
                                            else -> glass.glassSurfaceSubtle to MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = pillBg
                                        ) {
                                            Text(
                                                text = statusLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = pillFg,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }

                                Icon(
                                    imageVector = Icons.Default.MyLocation,
                                    contentDescription = "Показати на карті",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatFreshness(timestampMs: Long?): String {
    if (timestampMs == null) return "щойно"
    val diffSec = ((System.currentTimeMillis() - timestampMs) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 30 -> "щойно"
        diffSec < 60 -> "$diffSec сек тому"
        diffSec < 3600 -> "${diffSec / 60} хв тому"
        else -> "${diffSec / 3600} год тому"
    }
}
