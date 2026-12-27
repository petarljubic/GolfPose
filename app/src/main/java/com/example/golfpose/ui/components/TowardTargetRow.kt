package com.example.golfpose.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.golfpose.R
import com.example.golfpose.swing.TowardTarget

@Composable
fun TowardTargetRow(head: TowardTarget?) {
    if (head == null) return
    val furthest = percent(head.furthest)
    val most = if (furthest == 0) {
        stringResource(R.string.golf_head_toward_none)
    } else {
        stringResource(R.string.golf_head_toward_most, furthest)
    }
    val text = if (head.atImpact > 0) R.string.golf_head_away_at_impact else R.string.golf_head_toward_at_impact
    ValueRow(
        stringResource(R.string.golf_head_toward),
        stringResource(text, most, percent(head.atImpact)),
    )
}
