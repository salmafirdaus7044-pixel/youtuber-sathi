package com.theumamiledger.youtubersathi.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.theumamiledger.youtubersathi.ui.components.EvidencePolicyBanner
import com.theumamiledger.youtubersathi.ui.components.HonestEmptyStateCard
import com.theumamiledger.youtubersathi.ui.navigation.DiscoverTab

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscoverScreen(
    selectedTab: DiscoverTab,
    onTabSelected: (DiscoverTab) -> Unit,
    modifier: Modifier = Modifier
) {
    var useGpsMode by rememberSaveable { mutableStateOf(false) }
    var manualAreaQuery by rememberSaveable { mutableStateOf("") }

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
                text = "Food-only trends & real cafe/restaurant scouting.",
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

        when (selectedTab) {
            DiscoverTab.TRENDS -> {
                item {
                    EvidencePolicyBanner(
                        text = "Food-only guarantee: Every trend must carry a live source URL and timestamp. No unrelated topics or fabricated viral claims."
                    )
                }
                item {
                    HonestEmptyStateCard(
                        icon = Icons.AutoMirrored.Rounded.TrendingUp,
                        title = "Live Food Trends Unavailable",
                        message = "YouTube Data API v3 and curated food RSS feeds will be connected through the secure Cloud Run backend in Phase 5."
                    )
                }
            }

            DiscoverTab.CAFES -> {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Location Mode",
                            style = MaterialTheme.typography.titleSmall
                        )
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
                }

                if (!useGpsMode) {
                    item {
                        OutlinedTextField(
                            value = manualAreaQuery,
                            onValueChange = { manualAreaQuery = it },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            label = { Text("City or neighborhood") },
                            placeholder = { Text("e.g., Park Street, Kolkata") }
                        )
                    }
                } else {
                    item {
                        EvidencePolicyBanner(
                            text = "Location permission is never requested at startup. GPS permission will be requested only when you run a live nearby search in Phase 5."
                        )
                    }
                }

                item {
                    val searchHint = if (!useGpsMode && manualAreaQuery.isNotBlank()) {
                        "Query saved: \"${manualAreaQuery.trim()}\". "
                    } else {
                        ""
                    }
                    HonestEmptyStateCard(
                        icon = Icons.Rounded.LocationOn,
                        title = "Nearby Discovery Unavailable",
                        message = "${searchHint}Google Maps & Places backend integration will be wired in Phase 5. No placeholder restaurants are shown."
                    )
                }
            }
        }
    }
}
