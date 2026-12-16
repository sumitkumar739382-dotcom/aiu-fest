package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Hotel
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.OfficialFestContent
import com.example.ui.components.FestCard
import com.example.ui.components.FestSectionHeader
import com.example.ui.components.openEmailAddress
import com.example.ui.theme.FestDimens
import com.example.ui.theme.FestSpacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RulesAndLogisticsScreen(
    content: OfficialFestContent,
    onBack: () -> Unit
) {
    val cp = content.culturalProcession
    val cont = content.contingent
    val log = content.logistics
    val safety = content.safetyAndRules

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.rules_info_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("rules_info_back")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back_cd))
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(FestSpacing.md),
            verticalArrangement = Arrangement.spacedBy(FestSpacing.md)
        ) {
            // Cultural Procession
            item {
                FestCard {
                    Column(
                        modifier = Modifier.padding(FestSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(FestSpacing.xs)
                    ) {
                        FestSectionHeader(
                            title = "Cultural Procession",
                            icon = Icons.Rounded.DirectionsWalk
                        )
                        if (cp.note.isNotBlank()) {
                            Text(cp.note, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        }
                        if (cp.types.isNotEmpty()) {
                            Text("Participation Types", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            BulletList(cp.types)
                        }
                        if (cp.rules.isNotEmpty()) {
                            Text("Procession Rules", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            BulletList(cp.rules)
                        }
                    }
                }
            }

            // Eligibility
            if (content.eligibility.isNotEmpty()) {
                item {
                    FestCard {
                        Column(
                            modifier = Modifier.padding(FestSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(FestSpacing.xs)
                        ) {
                            FestSectionHeader(
                                title = "Eligibility Criteria",
                                icon = Icons.Rounded.VerifiedUser,
                                trailing = "${content.eligibility.size}"
                            )
                            BulletList(content.eligibility)
                        }
                    }
                }
            }

            // Contingent Composition
            item {
                FestCard {
                    Column(
                        modifier = Modifier.padding(FestSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(FestSpacing.xs)
                    ) {
                        FestSectionHeader(
                            title = "Contingent Rules",
                            icon = Icons.Rounded.Groups
                        )
                        if (cont.maxStrength > 0) {
                            InfoLine("Maximum Contingent Strength", "${cont.maxStrength}")
                        }
                        InfoLine("Composition", cont.composition)
                        BulletList(cont.notes)
                    }
                }
            }

            // Logistics
            item {
                FestCard {
                    Column(
                        modifier = Modifier.padding(FestSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(FestSpacing.xs)
                    ) {
                        FestSectionHeader(
                            title = "Travel, Food & Accommodation",
                            icon = Icons.Rounded.Hotel
                        )
                        InfoLine("Identity Card", log.idCard)
                        InfoLine("Travel", log.travel)
                        InfoLine("Food", log.food)
                        InfoLine("Accommodation", log.accommodation)
                        InfoLine("Clothing & Essentials", log.clothing)
                        InfoLine("Photographs", log.photos)
                    }
                }
            }

            // Safety & Discipline
            item {
                FestCard {
                    Column(
                        modifier = Modifier.padding(FestSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(FestSpacing.xs)
                    ) {
                        FestSectionHeader(
                            title = "Safety, Medical & Discipline",
                            icon = Icons.Rounded.MedicalServices
                        )
                        if (safety.medical.isNotEmpty()) {
                            Text("Medical & Emergency Support", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            BulletList(safety.medical)
                        }
                        if (safety.discipline.isNotEmpty()) {
                            Text("Code of Conduct & Discipline", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                            BulletList(safety.discipline)
                        }
                        InfoLine("Props & Stage Safety", safety.props)
                        InfoLine("Disqualification", safety.disqualification)
                        InfoLine("New Items", safety.newItems)
                    }
                }
            }

            // Judgment & Appeals
            if (content.judgmentAndAppeals.isNotEmpty()) {
                item {
                    FestCard {
                        Column(
                            modifier = Modifier.padding(FestSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(FestSpacing.xs)
                        ) {
                            FestSectionHeader(
                                title = "Judgment & Appeals",
                                icon = Icons.Rounded.Gavel
                            )
                            BulletList(content.judgmentAndAppeals)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutFestivalScreen(
    content: OfficialFestContent,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val fest = content.festival

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.about_festival_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("about_festival_back")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back_cd))
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(FestSpacing.md),
            verticalArrangement = Arrangement.spacedBy(FestSpacing.md)
        ) {
            item {
                FestCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)) {
                    Column(
                        modifier = Modifier.padding(FestSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(FestSpacing.xs)
                    ) {
                        FestSectionHeader(
                            title = fest.brandName.ifBlank { stringResource(R.string.welcome_title) },
                            icon = Icons.Rounded.Info
                        )
                        if (fest.brandNameHindi.isNotBlank()) {
                            Text(
                                text = fest.brandNameHindi,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        InfoLine("Official Title", fest.fullName)
                        InfoLine("Dates", fest.dates.display)
                        InfoLine("Host University", fest.host)
                        InfoLine("Organiser", fest.organiser)
                        InfoLine("Contact Email", fest.contactEmail)
                        if (fest.contactEmail.isNotBlank()) {
                            Spacer(modifier = Modifier.height(FestSpacing.xs))
                            Button(
                                onClick = {
                                    openEmailAddress(
                                        context = context,
                                        email = fest.contactEmail,
                                        subject = fest.brandName
                                    ) { onShowMessage(it) }
                                },
                                shape = FestDimens.CardShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = FestDimens.MinTouchTarget)
                            ) {
                                Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(FestSpacing.xs))
                                Text("Email ${fest.contactEmail}")
                            }
                        }
                    }
                }
            }

            if (content.about.aiu.isNotBlank()) {
                item {
                    FestCard {
                        Column(
                            modifier = Modifier.padding(FestSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(FestSpacing.xs)
                        ) {
                            FestSectionHeader(
                                title = "Association of Indian Universities (AIU)",
                                icon = Icons.Rounded.AccountBalance
                            )
                            Text(content.about.aiu, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            if (content.about.bhu.isNotBlank()) {
                item {
                    FestCard {
                        Column(
                            modifier = Modifier.padding(FestSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(FestSpacing.xs)
                        ) {
                            FestSectionHeader(
                                title = "Banaras Hindu University (BHU)",
                                icon = Icons.Rounded.AccountBalance
                            )
                            Text(content.about.bhu, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            if (content.developerTeam.isNotEmpty()) {
                item {
                    FestCard {
                        Column(
                            modifier = Modifier.padding(FestSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(FestSpacing.xs)
                        ) {
                            FestSectionHeader(
                                title = "Developer Team",
                                icon = Icons.Rounded.Code
                            )
                            content.developerTeam.forEach { dev ->
                                Text(
                                    text = if (dev.details.isNotBlank()) "${dev.name} — ${dev.details}" else dev.name,
                                    style = MaterialTheme.typography.bodyMedium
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
internal fun BulletList(items: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(FestSpacing.xxs)) {
        items.forEach { entry ->
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "•",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(end = FestSpacing.xs)
                )
                Text(
                    text = entry,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
