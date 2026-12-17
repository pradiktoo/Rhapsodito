/**
 * Rhapsodito, based on Metrolist (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.shared.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.vocal_volume
import com.metrolist.shared.playback.SingMode
import com.metrolist.shared.ui.icons.MetrolistIcons
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

/** Floating "Suara vokal" control shown while Sing mode is on. 100% is the original song. */
@Composable
fun SingVocalSlider(modifier: Modifier = Modifier) {
    val level by SingMode.vocalLevel.collectAsState()
    val label = stringResource(Res.string.vocal_volume)
    Row(
        modifier =
            modifier
                .width(320.dp)
                .background(Color(0xE61A1B22), RoundedCornerShape(28.dp))
                .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = MetrolistIcons.Rounded.Mic,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(20.dp),
        )
        Slider(
            value = level,
            onValueChange = { SingMode.setVocalLevel(it) },
            modifier = Modifier.weight(1f).semantics { contentDescription = label },
            colors =
                SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = Color.White,
                    inactiveTrackColor = Color.White.copy(alpha = 0.25f),
                ),
        )
        Text(
            text = "${(level * 100).roundToInt()}%",
            color = Color.White,
            fontSize = 13.sp,
            modifier = Modifier.width(40.dp),
        )
    }
}
