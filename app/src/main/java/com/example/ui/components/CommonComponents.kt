package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.sharp.MenuBook
import androidx.compose.material.icons.sharp.Brush
import androidx.compose.material.icons.sharp.Campaign
import androidx.compose.material.icons.sharp.ErrorOutline
import androidx.compose.material.icons.sharp.Flag
import androidx.compose.material.icons.sharp.Info
import androidx.compose.material.icons.sharp.LocationOn
import androidx.compose.material.icons.sharp.MusicNote
import androidx.compose.material.icons.sharp.Refresh
import androidx.compose.material.icons.sharp.TheaterComedy
import androidx.compose.material.icons.sharp.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.BhuCampusConstants
import com.example.data.model.Venue
import com.example.ui.theme.BhuMaroon
import com.example.ui.theme.FestCardDefaults
import com.example.ui.theme.FestDimens
import com.example.ui.theme.FestSpacing
import com.example.ui.theme.LocalFestDarkTheme
import com.example.ui.theme.StatusClosedRed
import com.example.ui.theme.StatusClosedRedDark
import com.example.ui.theme.StatusCrowdedOrange
import com.example.ui.theme.StatusCrowdedOrangeDark
import com.example.ui.theme.StatusOpenGreen
import com.example.ui.theme.StatusOpenGreenDark
import com.example.ui.theme.StatusProgressAmber
import com.example.ui.theme.StatusProgressAmberDark
import com.example.ui.viewmodel.UiState
import kotlin.math.roundToInt

private val CampusPinRed = Color(0xFFD32F2F)

fun dialPhoneNumber(
    context: Context,
    phone: String,
    onError: ((String) -> Unit)? = null
) {
    val sanitized = phone.filter { it.isDigit() || it == '+' }
    if (sanitized.isBlank()) {
        onError?.invoke(context.getString(R.string.phone_open_failed))
        return
    }
    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$sanitized"))
    runCatching { context.startActivity(intent) }
        .onFailure { onError?.invoke(context.getString(R.string.phone_open_failed)) }
}

fun openGoogleMapsDirections(
    context: Context,
    lat: Double,
    lng: Double,
    label: String,
    onError: (String) -> Unit
) {
    val directionsUri = Uri.parse(
        "https://www.google.com/maps/dir/?api=1&destination=$lat,$lng&travelmode=walking"
    )
    // Prefer Google Maps app when available
    val googleMapsIntent = Intent(Intent.ACTION_VIEW, directionsUri).apply {
        setPackage("com.google.android.apps.maps")
    }
    if (runCatching { context.startActivity(googleMapsIntent) }.isSuccess) {
        return
    }
    // Fallback to browser URL
    val browserIntent = Intent(Intent.ACTION_VIEW, directionsUri)
    if (runCatching { context.startActivity(browserIntent) }.isSuccess) {
        return
    }
    // Secondary fallback to geo: URI
    val encodedLabel = Uri.encode(label)
    val geoIntent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:$lat,$lng?q=$lat,$lng($encodedLabel)"))
    if (runCatching { context.startActivity(geoIntent) }.isSuccess) {
        return
    }
    onError(context.getString(R.string.maps_open_failed))
}

fun openGoogleMaps(
    context: Context,
    lat: Double,
    lng: Double,
    label: String,
    onError: ((String) -> Unit)? = null
) {
    openGoogleMapsDirections(context, lat, lng, label) { msg ->
        onError?.invoke(msg)
    }
}

fun openEmailAddress(
    context: Context,
    email: String,
    subject: String = "",
    onError: ((String) -> Unit)? = null
) {
    val cleanEmail = email.trim()
    if (cleanEmail.isBlank()) {
        onError?.invoke(context.getString(R.string.email_open_failed))
        return
    }
    val intent = Intent(Intent.ACTION_SENDTO).apply {
        data = Uri.parse("mailto:$cleanEmail")
        if (subject.isNotBlank()) putExtra(Intent.EXTRA_SUBJECT, subject)
    }
    runCatching { context.startActivity(intent) }
        .onFailure { onError?.invoke(context.getString(R.string.email_open_failed)) }
}

fun openBrochurePdf(
    context: Context,
    onError: ((String) -> Unit)? = null
) {
    runCatching {
        val brochureDir = File(context.cacheDir, "brochure").apply { mkdirs() }
        val outFile = File(brochureDir, "Kashi_Yuva_Mahotsav_2027_Brochure.pdf")
        if (!outFile.exists() || outFile.length() == 0L) {
            context.assets.open("kashi_yuva_mahotsav_brochure.pdf").use { input ->
                outFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outFile
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, context.getString(R.string.official_brochure_title)))
    }.onFailure {
        onError?.invoke(context.getString(R.string.brochure_open_failed))
    }
}

fun openWebUrl(
    context: Context,
    url: String,
    onError: ((String) -> Unit)? = null
) {
    val cleanUrl = url.trim()
    val parsed = runCatching { Uri.parse(cleanUrl) }.getOrNull()
    val scheme = parsed?.scheme?.lowercase()
    if (cleanUrl.isBlank() || parsed == null || (scheme != "http" && scheme != "https")) {
        onError?.invoke(context.getString(R.string.browser_open_failed))
        return
    }
    val intent = Intent(Intent.ACTION_VIEW, parsed)
    runCatching { context.startActivity(intent) }
        .onFailure { onError?.invoke(context.getString(R.string.browser_open_failed)) }
}

fun categoryIcon(category: String): ImageVector = when (category.lowercase()) {
    "music" -> Icons.Sharp.MusicNote
    "dance" -> Icons.Sharp.Campaign
    "theatre" -> Icons.Sharp.TheaterComedy
    "literary" -> Icons.AutoMirrored.Sharp.MenuBook
    "fine arts" -> Icons.Sharp.Brush
    else -> Icons.Sharp.MusicNote
}

/**
 * Standard festival card following the unified corner radius (16.dp),
 * border (1.dp), and elevation (1.dp) design tokens.
 */
@Composable
fun FestCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shapedModifier = modifier
        .fillMaxWidth()
        .clip(FestDimens.CardShape)
        .let { if (onClick != null) it.clickable(onClick = onClick) else it }

    Card(
        modifier = shapedModifier,
        shape = FestDimens.CardShape,
        colors = FestCardDefaults.colors(containerColor),
        elevation = FestCardDefaults.elevation(),
        border = FestCardDefaults.border(borderColor),
        content = content
    )
}

@Composable
fun FestSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    trailing: String? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(FestSpacing.xs))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (!trailing.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(FestSpacing.xs))
            Text(
                text = trailing,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun DetailErrorBoundary(
    message: String? = null,
    containerTag: String,
    buttonTag: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(FestSpacing.lg)
            .testTag(containerTag),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        FestCard(
            borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(FestSpacing.lg),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.errorContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Sharp.ErrorOutline,
                        contentDescription = stringResource(R.string.something_went_wrong),
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Spacer(modifier = Modifier.height(FestSpacing.md))
                Text(
                    text = stringResource(R.string.something_went_wrong),
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(FestSpacing.xs))
                Text(
                    text = message?.takeIf { it.isNotBlank() }
                        ?: stringResource(R.string.error_boundary_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(FestSpacing.md))
                Button(
                    onClick = onBack,
                    shape = FestDimens.CardShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = FestDimens.MinTouchTarget)
                        .testTag(buttonTag)
                ) {
                    Text(stringResource(R.string.go_back))
                }
            }
        }
    }
}

@Composable
fun <T> StateContainer(
    state: UiState<List<T>>,
    emptyMessage: String,
    onRetry: (() -> Unit)? = null,
    content: @Composable (List<T>) -> Unit
) {
    when (state) {
        is UiState.Loading -> {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(FestSpacing.lg),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.primary,
                    strokeWidth = 3.dp
                )
                Spacer(modifier = Modifier.height(FestSpacing.sm))
                Text(
                    text = stringResource(R.string.loading_data),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(FestSpacing.md)
            ) {
                FestCard(borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.45f)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(FestSpacing.lg),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.errorContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Sharp.ErrorOutline,
                                contentDescription = stringResource(R.string.error_state_title),
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(FestSpacing.sm))
                        Text(
                            text = stringResource(R.string.error_state_title),
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(FestSpacing.xxs))
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        if (onRetry != null) {
                            Spacer(modifier = Modifier.height(FestSpacing.md))
                            Button(
                                onClick = onRetry,
                                shape = FestDimens.CardShape,
                                modifier = Modifier.heightIn(min = FestDimens.MinTouchTarget)
                            ) {
                                Icon(Icons.Sharp.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(FestSpacing.xs))
                                Text(stringResource(R.string.retry_button))
                            }
                        }
                    }
                }
            }
        }
        is UiState.Success -> {
            if (state.data.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(FestSpacing.md)
                ) {
                    FestCard(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(FestSpacing.lg),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Sharp.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(FestSpacing.sm))
                            Text(
                                text = stringResource(R.string.empty_state_title),
                                style = MaterialTheme.typography.titleMedium,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(FestSpacing.xxs))
                            Text(
                                text = emptyMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                content(state.data)
            }
        }
    }
}

@Composable
fun LiveStatusBadge(status: String, modifier: Modifier = Modifier) {
    val isDark = LocalFestDarkTheme.current
    val statusColor = when (status.lowercase()) {
        "open" -> if (isDark) StatusOpenGreenDark else StatusOpenGreen
        "in progress" -> if (isDark) StatusProgressAmberDark else StatusProgressAmber
        "crowded" -> if (isDark) StatusCrowdedOrangeDark else StatusCrowdedOrange
        "closed" -> if (isDark) StatusClosedRedDark else StatusClosedRed
        else -> MaterialTheme.colorScheme.secondary
    }
    Surface(
        modifier = modifier,
        color = statusColor.copy(alpha = if (isDark) 0.18f else 0.12f),
        shape = FestDimens.PillShape,
        border = BorderStroke(FestDimens.BorderWidth, statusColor.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = FestSpacing.sm, vertical = FestSpacing.xxs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(statusColor)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = status,
                style = MaterialTheme.typography.labelSmall,
                color = statusColor,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun CategoryBadge(category: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = FestDimens.PillShape
    ) {
        Row(
            modifier = Modifier.padding(horizontal = FestSpacing.sm, vertical = FestSpacing.xxs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = categoryIcon(category),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = category,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun BhuCampusMapWithPin(
    focusedVenue: Venue?,
    allVenues: List<Venue> = emptyList(),
    onSelectVenue: ((Venue) -> Unit)? = null,
    onMapTap: ((Double, Double) -> Unit)? = null,
    showVenueChips: Boolean = false,
    modifier: Modifier = Modifier
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val density = LocalDensity.current

    val pulseTransition = rememberInfiniteTransition(label = "campus_pin_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_scale"
    )
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 0.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_alpha"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(FestDimens.CardShape)
            .border(
                FestDimens.BorderWidth,
                MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                FestDimens.CardShape
            )
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .padding(FestSpacing.sm)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(4f / 3f)
                .clip(FestDimens.CardShape)
                .background(MaterialTheme.colorScheme.surface)
                .testTag("bhu_campus_map_viewer")
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val nextScale = (scale * zoom).coerceIn(1f, 4f)
                        val maxX = ((size.width * (nextScale - 1f)) / 2f).coerceAtLeast(0f)
                        val maxY = ((size.height * (nextScale - 1f)) / 2f).coerceAtLeast(0f)
                        val nextOffset = if (nextScale <= 1.01f) {
                            Offset.Zero
                        } else {
                            Offset(
                                x = (offset.x + pan.x).coerceIn(-maxX, maxX),
                                y = (offset.y + pan.y).coerceIn(-maxY, maxY)
                            )
                        }
                        scale = nextScale
                        offset = nextOffset
                    }
                }
                .then(
                    if (onMapTap != null) {
                        Modifier.pointerInput(scale, offset, onMapTap) {
                            detectTapGestures { tap ->
                                val w = size.width.toFloat().coerceAtLeast(1f)
                                val h = size.height.toFloat().coerceAtLeast(1f)
                                val px = ((tap.x - offset.x - w / 2f) / scale) + w / 2f
                                val py = ((tap.y - offset.y - h / 2f) / scale) + h / 2f
                                val normX = (px / w).toDouble().coerceIn(0.0, 1.0)
                                val normY = (py / h).toDouble().coerceIn(0.0, 1.0)
                                onMapTap(normX, normY)
                            }
                        }
                    } else {
                        Modifier
                    }
                )
        ) {
            val mapWidthPx = with(density) { maxWidth.toPx() }
            val mapHeightPx = with(density) { maxHeight.toPx() }
            val inversePinScale = (1f / scale.coerceAtLeast(1f)).coerceIn(0.45f, 1f)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offset.x
                        translationY = offset.y
                    }
            ) {
                Image(
                    painter = painterResource(id = FestArtwork.drawableForSlot(ArtworkSlot.CAMPUS_MAP)),
                    contentDescription = stringResource(R.string.campus_map_title),
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier.fillMaxSize()
                )

                // Smaller BHU Lanka Gate landmark pin
                val gateSizePx = with(density) { 26.dp.toPx() }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .offset {
                            val x = (mapWidthPx * BhuCampusConstants.SINGH_DWAR_MAP_X - gateSizePx / 2f).roundToInt()
                            val y = (mapHeightPx * BhuCampusConstants.SINGH_DWAR_MAP_Y - gateSizePx).roundToInt()
                            IntOffset(x, y)
                        }
                        .graphicsLayer {
                            scaleX = inversePinScale
                            scaleY = inversePinScale
                        }
                ) {
                    Surface(
                        color = BhuMaroon,
                        shape = CircleShape,
                        border = BorderStroke(1.5.dp, Color.White),
                        shadowElevation = 2.dp,
                        modifier = Modifier.size(22.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Sharp.Flag,
                                contentDescription = stringResource(R.string.singh_dwar_gate),
                                tint = Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(FestSpacing.xxs))
                    Surface(
                        color = Color.Black.copy(alpha = 0.78f),
                        shape = FestDimens.PillShape
                    ) {
                        Text(
                            text = stringResource(R.string.singh_dwar_gate),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                // Secondary pins when showing multiple venues that have verified coordinates
                if (allVenues.isNotEmpty()) {
                    allVenues.filter { it.hasCoordinates && it.id != focusedVenue?.id }.forEach { otherVenue ->
                        val pinBoxPx = with(density) { 28.dp.toPx() }
                        val nx = otherVenue.mapX.toFloat().coerceIn(0.04f, 0.96f)
                        val ny = otherVenue.mapY.toFloat().coerceIn(0.04f, 0.96f)
                        Surface(
                            color = MaterialTheme.colorScheme.secondary,
                            shape = CircleShape,
                            border = BorderStroke(1.5.dp, Color.White),
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        (mapWidthPx * nx - pinBoxPx / 2f).roundToInt(),
                                        (mapHeightPx * ny - pinBoxPx / 2f).roundToInt()
                                    )
                                }
                                .graphicsLayer {
                                    scaleX = inversePinScale
                                    scaleY = inversePinScale
                                }
                                .size(24.dp)
                                .clickable(enabled = onSelectVenue != null) {
                                    onSelectVenue?.invoke(otherVenue)
                                }
                                .semantics { contentDescription = otherVenue.name }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Sharp.LocationOn,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }

                // Animated Red Pin for focused venue only if verified coordinates exist
                if (focusedVenue != null && focusedVenue.hasCoordinates) {
                    val nx = focusedVenue.mapX.toFloat().coerceIn(0.03f, 0.97f)
                    val ny = focusedVenue.mapY.toFloat().coerceIn(0.03f, 0.97f)
                    val markerWidthPx = with(density) { 44.dp.toPx() }
                    val markerAnchorYPx = with(density) { 38.dp.toPx() }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (mapWidthPx * nx - markerWidthPx / 2f).roundToInt(),
                                    (mapHeightPx * ny - markerAnchorYPx).roundToInt()
                                )
                            }
                            .graphicsLayer {
                                scaleX = inversePinScale
                                scaleY = inversePinScale
                            }
                            .size(44.dp)
                            .testTag("animated_venue_pin")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .graphicsLayer {
                                    scaleX = pulseScale
                                    scaleY = pulseScale
                                }
                                .clip(CircleShape)
                                .background(CampusPinRed.copy(alpha = pulseAlpha))
                        )
                        Icon(
                            imageVector = Icons.Sharp.LocationOn,
                            contentDescription = focusedVenue.name,
                            tint = CampusPinRed,
                            modifier = Modifier.size(38.dp)
                        )
                        Box(
                            modifier = Modifier
                                .offset(y = (-5).dp)
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                        )
                    }
                }
            }

            // Zoom / Reset hint pill
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(FestSpacing.xs),
                horizontalArrangement = Arrangement.spacedBy(FestSpacing.xs)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    shape = FestDimens.CardShape,
                    shadowElevation = FestDimens.CardElevation
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = FestSpacing.xs, vertical = FestSpacing.xxs),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Sharp.ZoomIn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(FestSpacing.xxs))
                        Text(
                            text = stringResource(R.string.pinch_zoom_hint),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                if (scale > 1.05f) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        shape = FestDimens.CardShape,
                        shadowElevation = FestDimens.CardElevation,
                        modifier = Modifier
                            .clip(FestDimens.CardShape)
                            .clickable {
                                scale = 1f
                                offset = Offset.Zero
                            }
                            .testTag("reset_map_zoom_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = FestSpacing.sm, vertical = FestSpacing.xxs),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Sharp.Refresh,
                                contentDescription = stringResource(R.string.reset_zoom),
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(FestSpacing.xxs))
                            Text(
                                text = stringResource(R.string.reset_zoom),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
            }
        }

        if (focusedVenue != null && !focusedVenue.hasCoordinates) {
            Spacer(modifier = Modifier.height(FestSpacing.xs))
            Text(
                text = "Exact venue map pin: To be announced",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (showVenueChips && allVenues.isNotEmpty() && onSelectVenue != null) {
            Spacer(modifier = Modifier.height(FestSpacing.sm))
            Column(verticalArrangement = Arrangement.spacedBy(FestSpacing.xs)) {
                allVenues.chunked(2).forEach { rowVenues ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(FestSpacing.xs)
                    ) {
                        rowVenues.forEach { venue ->
                            val selected = venue.id == focusedVenue?.id
                            Surface(
                                shape = FestDimens.CardShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = FestDimens.MinTouchTarget)
                                    .clip(FestDimens.CardShape)
                                    .clickable { onSelectVenue(venue) }
                                    .semantics { contentDescription = "Select venue ${venue.name}" },
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    FestDimens.BorderWidth,
                                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = FestSpacing.sm, vertical = FestSpacing.sm),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Sharp.LocationOn,
                                        contentDescription = null,
                                        tint = if (selected) CampusPinRed else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(FestSpacing.xs))
                                    Text(
                                        text = venue.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                        if (rowVenues.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
fun BhuInteractiveCampusMap(
    venues: List<Venue>,
    selectedVenueId: String?,
    onSelectVenue: (Venue) -> Unit,
    modifier: Modifier = Modifier
) {
    val focusedVenue = venues.find { it.id == selectedVenueId }
    BhuCampusMapWithPin(
        focusedVenue = focusedVenue,
        allVenues = venues,
        onSelectVenue = onSelectVenue,
        showVenueChips = true,
        modifier = modifier
    )
}
