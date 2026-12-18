package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.sharp.ArrowBack
import androidx.compose.material.icons.sharp.LocationOn
import androidx.compose.material.icons.sharp.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.FestCard
import com.example.ui.theme.FestDimens
import com.example.ui.theme.FestSpacing

private data class HostelInfo(val id: String, val name: String, val mapsUrl: String)

private val HOSTELS = listOf(
    HostelInfo(
        id = "broacha",
        name = "Broacha Hostel",
        mapsUrl = "https://www.google.com/maps/search/?api=1&query=Broacha+Hostel+Banaras+Hindu+University+Varanasi"
    ),
    HostelInfo(
        id = "gurtu",
        name = "Gurtu Hostel",
        mapsUrl = "https://www.google.com/maps/search/?api=1&query=Gurtu+Hostel+Banaras+Hindu+University+Varanasi"
    ),
    HostelInfo(
        id = "nursing",
        name = "Nursing Hostel",
        mapsUrl = "https://www.google.com/maps/search/?api=1&query=Nursing+Hostel+Banaras+Hindu+University+Varanasi"
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccommodationScreen(onBack: () -> Unit) {
    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Accommodation", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Sharp.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(FestSpacing.md),
            verticalArrangement = Arrangement.spacedBy(FestSpacing.sm)
        ) {
            itemsIndexed(HOSTELS, key = { _, h -> h.id }) { idx, hostel ->
                FestCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(FestSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(FestSpacing.xs)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .border(1.dp, MaterialTheme.colorScheme.outline),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Sharp.PhotoLibrary,
                                    contentDescription = "Hostel photo placeholder",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(24.dp)
                                )
                                Text(
                                    text = "Hostel photo placeholder",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            text = "${idx + 1}. ${hostel.name}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Banaras Hindu University, Varanasi",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(hostel.mapsUrl))
                                context.startActivity(intent)
                            },
                            shape = FestDimens.PillShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFF7941D),
                                contentColor = Color(0xFF3A1A1A)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Sharp.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Get Directions", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
