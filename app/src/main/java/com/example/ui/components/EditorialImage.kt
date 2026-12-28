package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import com.example.R
import com.example.data.HeroKey

@DrawableRes
fun heroDrawableFor(key: HeroKey): Int = when (key) {
    HeroKey.STUDIO -> R.drawable.img_studio_hero_1798433416501
    HeroKey.LIVING -> R.drawable.img_living_japandi_1798433416541
    HeroKey.KITCHEN -> R.drawable.img_kitchen_terracotta_1798433415255
    HeroKey.BEDROOM -> R.drawable.img_bedroom_sage_1798433416152
}

@Composable
fun EditorialRoomImage(
    heroKey: HeroKey,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val resId = heroDrawableFor(heroKey)
    val previewPainter = if (LocalInspectionMode.current) painterResource(resId) else null
    AsyncImage(
        model = resId,
        contentDescription = contentDescription,
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = contentScale,
        modifier = modifier,
    )
}
