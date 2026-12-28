package com.theumamiledger.youtubersathi.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.theumamiledger.youtubersathi.core.model.DiscoveryAreas
import com.theumamiledger.youtubersathi.core.model.DiscoveryResultState
import com.theumamiledger.youtubersathi.core.model.FoodTrendItem
import com.theumamiledger.youtubersathi.core.model.PlaceResult
import com.theumamiledger.youtubersathi.core.network.DiscoveryApiClient
import com.theumamiledger.youtubersathi.ui.components.EvidencePolicyBanner
import com.theumamiledger.youtubersathi.ui.components.HonestEmptyStateCard
import com.theumamiledger.youtubersathi.ui.navigation.DiscoverTab
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscoverScreen(
    selectedTab: DiscoverTab,
    onTabSelected: (DiscoverTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedArea by rememberSaveable { mutableStateOf(DiscoveryAreas.defaultAreas.first()) }
    var trendQuery by rememberSaveable { mutableStateOf("") }
    var trendState by remember { mutableStateOf<DiscoveryResultState<FoodTrendItem>>(DiscoveryResultState.Idle) }

    var useGpsMode by rememberSaveable { mutableStateOf(false) }
    var manualAreaQuery by rememberSaveable { mutableStateOf("") }
    var placesState by remember { mutableStateOf<DiscoveryResultState<PlaceResult>>(DiscoveryResultState.Idle) }
    var locationNotice by rememberSaveable { mutableStateOf<String?>(null) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        locationNotice = if (granted) {
            "Location permission granted. Live GPS lookup runs through the backend Places proxy once deployed."
        } else {
            "Location permission denied. Switch to Manual Area search (Kolkata, Haroa, Bhangar, Basirhat, Rajarhat)."
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Discover",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Food-only trends & cafe scouting · ${DiscoveryAreas.REGION_LABEL}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                DiscoverTab.entries.forEachIndexed { index, tab ->
                    SegmentedButton(
                        selected = selectedTab == tab,
                        onClick = { onTabSelected(tab) },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = DiscoverTab.entries.size
                        ),
                        label = { Text(tab.label) }
                    )
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Focus Areas",
                    style = MaterialTheme.typography.labelLarge
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(DiscoveryAreas.defaultAreas) { area ->
                        FilterChip(
                            selected = selectedArea == area,
                            onClick = { selectedArea = area },
                            label = { Text(area) }
                        )
                    }
                }
            }
        }

        when (selectedTab) {
            DiscoverTab.TRENDS -> {
                item {
                    OutlinedTextField(
                        value = trendQuery,
                        onValueChange = { trendQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("Food keyword (optional)") },
                        placeholder = { Text("e.g., biryani, cafe, street food") }
                    )
                }

                item {
                    Button(
                        onClick = {
                            scope.launch {
                                trendState = DiscoveryResultState.Loading
                                trendState = DiscoveryApiClient.fetchFoodTrends(
                                    area = selectedArea,
                                    query = trendQuery
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Load Live Food Trends ($selectedArea)")
                    }
                }

                item {
                    EvidencePolicyBanner(
                        text = "Food-only guarantee: Live RSS items include source links & timestamps. Non-food news is filtered out; nothing is fabricated."
                    )
                }

                when (val s = trendState) {
                    DiscoveryResultState.Idle -> item {
                        HonestEmptyStateCard(
                            icon = Icons.AutoMirrored.Rounded.TrendingUp,
                            title = "Ready to Fetch Food Trends",
                            message = "Pick an area (Kolkata, Haroa, Bhangar, Basirhat, or Rajarhat) and tap Load Live Food Trends."
                        )
                    }

                    DiscoveryResultState.Loading -> item {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(24.dp),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }

                    is DiscoveryResultState.Unavailable -> item {
                        HonestEmptyStateCard(
                            icon = Icons.AutoMirrored.Rounded.TrendingUp,
                            title = "Live Food Trends Unavailable",
                            message = s.message
                        )
                    }

                    is DiscoveryResultState.Available -> items(s.items, key = { it.id }) { item ->
                        FoodTrendCard(
                            item = item,
                            onOpenSource = {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(item.sourceUrl)))
                            }
                        )
                    }
                }
            }

            DiscoverTab.CAFES -> {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !useGpsMode,
                            onClick = { useGpsMode = false },
                            label = { Text("Manual Area") },
                            leadingIcon = {
                                Icon(Icons.Rounded.LocationCity, contentDescription = null)
                            }
                        )
                        FilterChip(
                            selected = useGpsMode,
                            onClick = { useGpsMode = true },
                            label = { Text("GPS Discovery") },
                            leadingIcon = {
                                Icon(Icons.Rounded.GpsFixed, contentDescription = null)
                            }
                        )
                    }
                }

                if (!useGpsMode) {
                    item {
                        OutlinedTextField(
                            value = manualAreaQuery,
                            onValueChange = { manualAreaQuery = it },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            label = { Text("Custom cafe/area keyword (optional)") },
                            placeholder = { Text("e.g., rooftop cafe, biryani") }
                        )
                    }
                    item {
                        Button(
                            onClick = {
                                scope.launch {
                                    placesState = DiscoveryResultState.Loading
                                    placesState = DiscoveryApiClient.searchPlacesByArea(
                                        area = selectedArea,
                                        query = manualAreaQuery
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Search Cafes in $selectedArea")
                        }
                    }
                } else {
                    item {
                        EvidencePolicyBanner(
                            text = "GPS permission is requested only when you tap below — never at startup."
                        )
                    }
                    item {
                        Button(
                            onClick = {
                                val hasFine = ContextCompat.checkSelfPermission(
                                    context, Manifest.permission.ACCESS_FINE_LOCATION
                                ) == PackageManager.PERMISSION_GRANTED
                                val hasCoarse = ContextCompat.checkSelfPermission(
                                    context, Manifest.permission.ACCESS_COARSE_LOCATION
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasFine || hasCoarse) {
                                    locationNotice = "Location permission active. Live Places API (New) lookup requires the deployed backend proxy."
                                } else {
                                    locationPermissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.GpsFixed, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Request GPS Permission & Search Nearby")
                        }
                    }
                }

                if (!locationNotice.isNullOrBlank()) {
                    item { EvidencePolicyBanner(text = locationNotice!!) }
                }

                when (val s = placesState) {
                    DiscoveryResultState.Idle -> item {
                        HonestEmptyStateCard(
                            icon = Icons.Rounded.LocationOn,
                            title = "Scout Cafes & Restaurants",
                            message = "Select Kolkata, Haroa, Bhangar, Basirhat, or Rajarhat and run a search. No placeholder venues are ever invented."
                        )
                    }

                    DiscoveryResultState.Loading -> item {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(24.dp),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }

                    is DiscoveryResultState.Unavailable -> item {
                        HonestEmptyStateCard(
                            icon = Icons.Rounded.LocationOn,
                            title = "Nearby Discovery Unavailable",
                            message = s.message
                        )
                    }

                    is DiscoveryResultState.Available -> items(s.items, key = { it.placeId }) { place ->
                        PlaceCard(
                            place = place,
                            onOpenMaps = { url ->
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FoodTrendCard(
    item: FoodTrendItem,
    onOpenSource: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "${item.sourceName} · ${item.publishedAt ?: "Timestamp unavailable"}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Hook idea: ${item.suggestedHook}",
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = item.whyItMayAttract,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedButton(onClick = onOpenSource) {
                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Open Source")
            }
        }
    }
}

@Composable
private fun PlaceCard(
    place: PlaceResult,
    onOpenMaps: (String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = place.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = place.address,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            val meta = buildList {
                place.category?.let { add(it) }
                if (place.rating != null) {
                    val count = place.userRatingCount?.let { " ($it)" } ?: ""
                    add("★ ${place.rating}$count")
                }
                place.priceLevel?.let { add(it) }
                place.openNow?.let { add(if (it) "Open now" else "Closed") }
            }
            if (meta.isNotEmpty()) {
                Text(
                    text = meta.joinToString(" · "),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            place.suggestedVideoIdeas.forEach { idea ->
                Text(
                    text = "• $idea",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                place.googleMapsUrl?.let { mapsUrl ->
                    OutlinedButton(onClick = { onOpenMaps(mapsUrl) }) {
                        Icon(Icons.Rounded.LocationOn, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Open in Maps")
                    }
                }
                place.websiteUrl?.let { siteUrl ->
                    OutlinedButton(onClick = { onOpenMaps(siteUrl) }) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Website")
                    }
                }
            }
        }
    }
}
