package com.alsabyani.fakkir.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.alsabyani.fakkir.R
import com.alsabyani.fakkir.ui.theme.GoldLight
import com.alsabyani.fakkir.ui.theme.LuxuryGold
import com.alsabyani.fakkir.ui.theme.NavyCard
import com.alsabyani.fakkir.ui.theme.NavyDeep
import com.alsabyani.fakkir.ui.theme.TextPrimary

/**
 * Compile-time R.drawable lookup for the bundled 3D character portraits so R8
 * resource shrinking never drops them in release APK builds.
 */
fun resolveCharacterAvatarRes(avatarId: String?): Int {
    return when (avatarId) {
        "avatar_3d_scholar" -> R.drawable.avatar_3d_scholar
        "avatar_3d_thinker" -> R.drawable.avatar_3d_thinker
        "avatar_3d_strategist" -> R.drawable.avatar_3d_strategist
        else -> R.drawable.avatar_3d_explorer
    }
}

@Composable
fun PlayerAvatarBadge(
    avatarId: String,
    size: Dp = 56.dp,
    borderWidth: Dp = 1.5.dp,
    borderColor: androidx.compose.ui.graphics.Color = LuxuryGold,
    contentDescription: String? = "شخصية اللاعب",
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(NavyDeep)
            .border(borderWidth, borderColor, CircleShape)
    ) {
        Image(
            painter = painterResource(id = resolveCharacterAvatarRes(avatarId)),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

/**
 * Sleek temporary motivational banner that slides in on stage completion
 * and fades out automatically after a few seconds.
 */
@Composable
fun PraiseToastBanner(
    visible: Boolean,
    message: String?,
    avatarId: String,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible && !message.isNullOrBlank(),
        enter = fadeIn() + slideInVertically { -it },
        exit = fadeOut() + slideOutVertically { -it },
        modifier = modifier
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            shape = RoundedCornerShape(16.dp),
            color = NavyCard.copy(alpha = 0.96f),
            border = BorderStroke(1.2.dp, LuxuryGold.copy(alpha = 0.7f)),
            shadowElevation = 8.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Start
            ) {
                PlayerAvatarBadge(avatarId = avatarId, size = 40.dp, borderWidth = 1.dp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = GoldLight,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "إنجاز جديد",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = GoldLight
                        )
                    }
                    Text(
                        text = message.orEmpty(),
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}
