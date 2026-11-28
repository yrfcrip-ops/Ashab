package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EditLocationAlt
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.PrayerOptions
import com.example.model.PrayerTimeEntry
import com.example.model.PrayerTimesData
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.DevanagariFontFamily
import com.example.ui.viewmodel.PrayerTimesUiState
import com.example.util.ShareHelper
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PrayerTimesScreen(
    uiState: PrayerTimesUiState,
    onPermissionResult: (Boolean) -> Unit,
    onRefreshLocation: () -> Unit,
    onCitySelected: (String, String) -> Unit,
    onMethodSelected: (Int) -> Unit,
    onSchoolSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted -> onPermissionResult(granted) }
    )

    val context = LocalContext.current
    var showCityDialog by remember { mutableStateOf(false) }
    var showMethodDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 780.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "prayer_header_row") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.prayer_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Row {
                        val shareData = uiState.prayerData
                        if (shareData != null) {
                            IconButton(
                                onClick = {
                                    ShareHelper.shareText(
                                        context = context,
                                        chooserTitle = "Share Namaz Prayer Times",
                                        text = ShareHelper.formatPrayerTimes(shareData)
                                    )
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("prayer_share_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Share,
                                    contentDescription = "Share Namaz prayer times"
                                )
                            }
                        }
                        IconButton(
                            onClick = { showCityDialog = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("prayer_enter_city_icon")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.EditLocationAlt,
                                contentDescription = "Set city manually"
                            )
                        }
                        IconButton(
                            onClick = {
                                if (uiState.hasLocationPermission) {
                                    onRefreshLocation()
                                } else {
                                    permissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                                }
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("prayer_refresh_gps")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Refresh prayer times"
                            )
                        }
                    }
                }
            }

            if (uiState.prayerData == null && !uiState.isLoading) {
                item(key = "location_onboarding") {
                    PrayerLocationPromptCard(
                        errorMessage = uiState.errorMessage,
                        onGrantLocation = {
                            permissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                        },
                        onEnterCity = { showCityDialog = true }
                    )
                }
            }

            if (uiState.isLoading && uiState.prayerData == null) {
                item(key = "prayer_loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Acquiring location & calculating Namaz times…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            val data = uiState.prayerData
            if (data != null) {
                item(key = "prayer_hero_card") {
                    PrayerHeroBannerCard(
                        data = data,
                        countdownText = uiState.countdownText,
                        isRefreshing = uiState.isLoading
                    )
                }

                item(key = "prayer_options_chips") {
                    val currentMethod = PrayerOptions.findMethod(uiState.preferences.prayerMethodId)
                    val currentSchool = PrayerOptions.findSchool(uiState.preferences.prayerSchoolId)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AssistChip(
                            onClick = {
                                if (uiState.hasLocationPermission) {
                                    onRefreshLocation()
                                } else {
                                    permissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                                }
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Filled.MyLocation,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(
                                    if (uiState.hasLocationPermission) "Use Current GPS" else "Enable GPS"
                                )
                            }
                        )
                        AssistChip(
                            onClick = { showMethodDialog = true },
                            label = { Text("Method: ${currentMethod.name.substringBefore(",")}") }
                        )
                        AssistChip(
                            onClick = {
                                val nextSchool = if (uiState.preferences.prayerSchoolId == 0) 1 else 0
                                onSchoolSelected(nextSchool)
                            },
                            label = {
                                Text(
                                    "Asr: ${if (currentSchool.id == 1) "Hanafi" else "Standard"}"
                                )
                            }
                        )
                    }
                }

                if (uiState.errorMessage != null) {
                    item(key = "prayer_error_banner") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Text(
                                text = uiState.errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                items(
                    items = data.prayers,
                    key = { it.name }
                ) { entry ->
                    PrayerRowCard(entry = entry)
                }

                item(key = "qibla_card") {
                    QiblaDirectionCard(data = data)
                }
            }

            item(key = "prayer_bottom_spacer") {
                Spacer(modifier = Modifier.height(84.dp))
            }
        }
    }

    if (showCityDialog) {
        var cityInput by remember { mutableStateOf(uiState.preferences.savedCity) }
        var countryInput by remember { mutableStateOf(uiState.preferences.savedCountry.ifBlank { "India" }) }
        AlertDialog(
            onDismissRequest = { showCityDialog = false },
            title = { Text("Set Namaz City") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = cityInput,
                        onValueChange = { cityInput = it },
                        label = { Text("City (e.g., New Delhi, Mumbai, London)") },
                        singleLine = true,
                        modifier = Modifier.testTag("city_input")
                    )
                    OutlinedTextField(
                        value = countryInput,
                        onValueChange = { countryInput = it },
                        label = { Text("Country (e.g., India, USA)") },
                        singleLine = true,
                        modifier = Modifier.testTag("country_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (cityInput.isNotBlank()) {
                            onCitySelected(cityInput, countryInput)
                            showCityDialog = false
                        }
                    },
                    modifier = Modifier.testTag("save_city_button")
                ) {
                    Text("Load Times")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCityDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showMethodDialog) {
        AlertDialog(
            onDismissRequest = { showMethodDialog = false },
            title = { Text("Calculation Method") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    PrayerOptions.methods.forEach { method ->
                        val selected = method.id == uiState.preferences.prayerMethodId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onMethodSelected(method.id)
                                    showMethodDialog = false
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = {
                                    onMethodSelected(method.id)
                                    showMethodDialog = false
                                }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text(method.name, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    method.regionNote,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showMethodDialog = false }) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun PrayerLocationPromptCard(
    errorMessage: String?,
    onGrantLocation: () -> Unit,
    onEnterCity: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_prayer_banner),
            contentDescription = "Mosque twilight illustration",
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xD90A251D), Color(0xEC071D17))
                    )
                )
        )
        Column(
            modifier = Modifier.padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.LocationOn,
                contentDescription = null,
                tint = Color(0xFFE7C77E),
                modifier = Modifier.size(34.dp)
            )
            Text(
                text = "Accurate Local Namaz Times",
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White
            )
            Text(
                text = errorMessage ?: stringResource(R.string.prayer_location_prompt),
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFDDE7E2)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onGrantLocation,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("grant_location_button")
                ) {
                    Text(stringResource(R.string.grant_location))
                }
                OutlinedButton(
                    onClick = onEnterCity,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("enter_city_button")
                ) {
                    Text(stringResource(R.string.enter_city), color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun PrayerHeroBannerCard(
    data: PrayerTimesData,
    countdownText: String,
    isRefreshing: Boolean
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_prayer_banner),
            contentDescription = "Twilight mosque prayer header",
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xC8082820), Color(0xEC061B15))
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = Color(0xFFE7C77E),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = data.locationLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                }
                if (isRefreshing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = Color(0xFFE7C77E)
                    )
                }
            }

            Column {
                Text(
                    text = data.hijriDate,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color(0xFFE7C77E)
                )
                Text(
                    text = data.gregorianDate,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFCAD7D1)
                )
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White.copy(alpha = 0.13f),
                border = BorderStroke(1.dp, Color(0xFFE7C77E).copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.next_prayer),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFE7C77E)
                        )
                        Text(
                            text = "${data.nextPrayerName} • ${data.nextPrayerTimeFormatted}",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "IN",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFCAD7D1)
                        )
                        Text(
                            text = countdownText,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color(0xFFE7C77E)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PrayerRowCard(entry: PrayerTimeEntry) {
    val bgColor = if (entry.isNext) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val border = if (entry.isNext) {
        BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary)
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("prayer_row_${entry.name.lowercase()}"),
        shape = RoundedCornerShape(18.dp),
        color = bgColor,
        border = border
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Schedule,
                    contentDescription = null,
                    tint = if (entry.isNext) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = entry.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (entry.isNext) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.secondary
                            ) {
                                Text(
                                    text = "Upcoming",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondary,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = entry.hindiName,
                            fontFamily = DevanagariFontFamily,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = entry.arabicName,
                            fontFamily = AmiriFontFamily,
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Text(
                text = entry.timeFormatted,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = if (entry.isNext) {
                    MaterialTheme.colorScheme.primary
                } else if (entry.isPassed) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            )
        }
    }
}

@Composable
private fun QiblaDirectionCard(data: PrayerTimesData) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val outlineColor = MaterialTheme.colorScheme.outline

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Explore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.qibla_direction),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Text(
                    text = "${data.qiblaDegrees.roundToInt()}° ${data.qiblaCardinal} from True North",
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Towards Kaaba (21.42° N, 39.83° E) • ${data.methodName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Canvas(modifier = Modifier.size(72.dp)) {
                val radius = size.minDimension / 2f
                val center = Offset(size.width / 2f, size.height / 2f)
                drawCircle(
                    color = primaryColor.copy(alpha = 0.08f),
                    radius = radius,
                    center = center
                )
                drawCircle(
                    color = outlineColor,
                    radius = radius,
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx())
                )
                rotate(degrees = data.qiblaDegrees.toFloat(), pivot = center) {
                    val needle = Path().apply {
                        moveTo(center.x, center.y - radius * 0.72f)
                        lineTo(center.x - 6.dp.toPx(), center.y)
                        lineTo(center.x + 6.dp.toPx(), center.y)
                        close()
                    }
                    drawPath(path = needle, color = secondaryColor)
                }
                drawCircle(
                    color = primaryColor,
                    radius = 4.dp.toPx(),
                    center = center
                )
            }
        }
    }
}
