package com.example.golfpose.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.golfpose.R
import com.example.golfpose.swing.HipSlide

@Composable
fun HipSlideRow(hips: HipSlide?) {
    if (hips == null) return
    val text = if (hips.atImpact > 0) R.string.golf_hips_stayed_away else R.string.golf_hips_moved_toward
    ValueRow(
        stringResource(R.string.golf_hips),
        stringResource(text, percent(hips.furthestInBackswing), percent(hips.atImpact)),
    )
}
