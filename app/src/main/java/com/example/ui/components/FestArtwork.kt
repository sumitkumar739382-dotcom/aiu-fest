package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.FestDimens

/**
 * Central artwork slot registry for Kashi Yuva Mahotsav.
 *
 * All banner, category, and map artwork references live here so faculty or designers
 * can swap replacement PNG/JPG/WebP assets in `res/drawable/` without touching screen code:
 *
 *  - [ArtworkSlot.HOME_HERO_BANNER]  -> `R.drawable.img_bhu_hero_banner`       (Recommended 16:9)
 *  - [ArtworkSlot.CATEGORY_MUSIC]    -> `R.drawable.img_cultural_music_dance`  (Recommended 16:9)
 *  - [ArtworkSlot.CATEGORY_DANCE]    -> `R.drawable.img_cultural_music_dance`  (Recommended 16:9)
 *  - [ArtworkSlot.CATEGORY_THEATRE]  -> `R.drawable.img_theatre_literary_arts`(Recommended 16:9)
 *  - [ArtworkSlot.CATEGORY_LITERARY] -> `R.drawable.img_theatre_literary_arts`(Recommended 16:9)
 *  - [ArtworkSlot.CATEGORY_FINE_ARTS]-> `R.drawable.img_theatre_literary_arts`(Recommended 16:9)
 *  - [ArtworkSlot.CAMPUS_MAP]        -> `R.drawable.img_bhu_campus_map`        (Recommended 4:3)
 */
enum class ArtworkSlot {
    HOME_HERO_BANNER,
    CATEGORY_MUSIC,
    CATEGORY_DANCE,
    CATEGORY_THEATRE,
    CATEGORY_LITERARY,
    CATEGORY_FINE_ARTS,
    CAMPUS_MAP
}

object FestArtwork {
    @DrawableRes
    fun drawableForSlot(slot: ArtworkSlot): Int = when (slot) {
        ArtworkSlot.HOME_HERO_BANNER -> R.drawable.img_bhu_hero_banner
        ArtworkSlot.CATEGORY_MUSIC -> R.drawable.img_cultural_music_dance
        ArtworkSlot.CATEGORY_DANCE -> R.drawable.img_cultural_music_dance
        ArtworkSlot.CATEGORY_THEATRE -> R.drawable.img_theatre_literary_arts
        ArtworkSlot.CATEGORY_LITERARY -> R.drawable.img_theatre_literary_arts
        ArtworkSlot.CATEGORY_FINE_ARTS -> R.drawable.img_theatre_literary_arts
        ArtworkSlot.CAMPUS_MAP -> R.drawable.img_bhu_campus_map
    }

    fun slotForCategory(category: String): ArtworkSlot = when (category.trim().lowercase()) {
        "music" -> ArtworkSlot.CATEGORY_MUSIC
        "dance" -> ArtworkSlot.CATEGORY_DANCE
        "theatre" -> ArtworkSlot.CATEGORY_THEATRE
        "literary" -> ArtworkSlot.CATEGORY_LITERARY
        "fine arts" -> ArtworkSlot.CATEGORY_FINE_ARTS
        else -> ArtworkSlot.CATEGORY_MUSIC
    }

    @DrawableRes
    fun categoryBannerRes(category: String): Int = drawableForSlot(slotForCategory(category))

    @DrawableRes
    fun highlightBannerRes(order: Int): Int = drawableForSlot(
        if (order % 2 == 1) ArtworkSlot.CATEGORY_MUSIC else ArtworkSlot.CATEGORY_THEATRE
    )
}

@Composable
fun FestArtworkBanner(
    slot: ArtworkSlot,
    contentDescription: String,
    modifier: Modifier = Modifier,
    height: Dp = 188.dp
) {
    Image(
        painter = painterResource(id = FestArtwork.drawableForSlot(slot)),
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(FestDimens.CardShape)
    )
}
