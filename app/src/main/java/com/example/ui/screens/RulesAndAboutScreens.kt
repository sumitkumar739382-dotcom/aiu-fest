package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.sharp.ArrowBack
import androidx.compose.material.icons.sharp.AccountBalance
import androidx.compose.material.icons.sharp.Code
import androidx.compose.material.icons.sharp.DirectionsWalk
import androidx.compose.material.icons.sharp.Email
import androidx.compose.material.icons.sharp.ExpandLess
import androidx.compose.material.icons.sharp.ExpandMore
import androidx.compose.material.icons.sharp.Gavel
import androidx.compose.material.icons.sharp.Groups
import androidx.compose.material.icons.sharp.Hotel
import androidx.compose.material.icons.sharp.Info
import androidx.compose.material.icons.sharp.MedicalServices
import androidx.compose.material.icons.sharp.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
                        Icon(Icons.AutoMirrored.Sharp.ArrowBack, contentDescription = stringResource(R.string.back_cd))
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
                            icon = Icons.Sharp.DirectionsWalk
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
                                icon = Icons.Sharp.VerifiedUser,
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
                            icon = Icons.Sharp.Groups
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
                            icon = Icons.Sharp.Hotel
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
                            icon = Icons.Sharp.MedicalServices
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
                                icon = Icons.Sharp.Gavel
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
    var expandedCommittee by rememberSaveable { mutableStateOf<String?>(null) }
    var expandedAiu by rememberSaveable { mutableStateOf(false) }
    var expandedBhu by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.about_festival_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("about_festival_back")) {
                        Icon(Icons.AutoMirrored.Sharp.ArrowBack, contentDescription = stringResource(R.string.back_cd))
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
                            icon = Icons.Sharp.Info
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
                                Icon(Icons.Sharp.Email, contentDescription = null, modifier = Modifier.size(18.dp))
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
                                icon = Icons.Sharp.AccountBalance
                            )
                            ExpandableAboutText(
                                text = content.about.aiu,
                                expanded = expandedAiu,
                                onToggle = { expandedAiu = !expandedAiu }
                            )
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
                                icon = Icons.Sharp.AccountBalance
                            )
                            ExpandableAboutText(
                                text = content.about.bhu,
                                expanded = expandedBhu,
                                onToggle = { expandedBhu = !expandedBhu }
                            )
                        }
                    }
                }
            }

            if (content.festCommittees.isNotEmpty()) {
                item {
                    FestCard {
                        Column(
                            modifier = Modifier.padding(FestSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(FestSpacing.xs)
                        ) {
                            FestSectionHeader(
                                title = "Festival Committees",
                                icon = Icons.Sharp.Groups,
                                trailing = "${content.festCommittees.size}"
                            )
                            content.festCommittees.forEach { committee ->
                                val isExpanded = expandedCommittee == committee.name
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(FestDimens.CardShape)
                                        .border(
                                            1.dp,
                                            MaterialTheme.colorScheme.outlineVariant,
                                            FestDimens.CardShape
                                        )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = FestDimens.MinTouchTarget)
                                            .clickable {
                                                expandedCommittee = if (isExpanded) null else committee.name
                                            }
                                            .padding(horizontal = FestSpacing.sm, vertical = FestSpacing.xs),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = committee.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = FestSpacing.xs)
                                        )
                                        Icon(
                                            imageVector = if (isExpanded) Icons.Sharp.ExpandLess else Icons.Sharp.ExpandMore,
                                            contentDescription = if (isExpanded) "Collapse" else "Expand"
                                        )
                                    }
                                    AnimatedVisibility(visible = isExpanded) {
                                        Column(
                                            modifier = Modifier.padding(
                                                start = FestSpacing.sm,
                                                end = FestSpacing.sm,
                                                bottom = FestSpacing.sm
                                            ),
                                            verticalArrangement = Arrangement.spacedBy(FestSpacing.xs)
                                        ) {
                                            HorizontalDivider(modifier = Modifier.padding(bottom = FestSpacing.xxs))
                                            InfoLine("Chairperson", committee.chairperson)
                                            InfoLine("Co-chairperson", committee.coChairperson)
                                            if (committee.members.isNotEmpty()) {
                                                Text(
                                                    text = "Members",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                BulletList(committee.members)
                                            }
                                        }
                                    }
                                }
                            }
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
                                icon = Icons.Sharp.Code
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
private fun ExpandableAboutText(
    text: String,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    val blocks = text.split("\n\n").filter { it.isNotBlank() }
    val shown = if (expanded) blocks else blocks.take(1)
    Column(verticalArrangement = Arrangement.spacedBy(FestSpacing.xs)) {
        shown.forEach { block ->
            val nl = block.indexOf('\n')
            val hasHeading = nl > 0 && (
                block.startsWith("The Campus\n") ||
                    block.startsWith("Specific Achievements/Recognition\n")
                )
            if (hasHeading) {
                Text(
                    text = block.substring(0, nl),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = block.substring(nl + 1),
                    style = MaterialTheme.typography.bodyMedium
                )
            } else {
                Text(
                    text = block,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
        if (blocks.size > 1) {
            TextButton(onClick = onToggle) {
                Text(
                    text = if (expanded) "Show less" else "Read more",
                    fontWeight = FontWeight.Bold
                )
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
