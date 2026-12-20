package com.alsabyani.fakkir.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.alsabyani.fakkir.R
import com.alsabyani.fakkir.ui.theme.ElectricBlue
import com.alsabyani.fakkir.ui.theme.GoldLight
import com.alsabyani.fakkir.ui.theme.LuxuryGold
import com.alsabyani.fakkir.ui.theme.NavyDeep
import com.alsabyani.fakkir.ui.theme.TextPrimary
import com.alsabyani.fakkir.ui.theme.TextSecondary

/**
 * Compile-time mapping guarantees R8/ProGuard resource shrinking keeps every
 * bundled offline visual question drawable inside the final APK.
 */
@DrawableRes
fun resolveBuiltInQuestionImage(imageKey: String): Int {
    return when (imageKey.trim().lowercase()) {
        "landmark_tower", "img_landmark_tower" -> R.drawable.img_landmark_tower
        "landmark_big_ben", "img_landmark_big_ben" -> R.drawable.img_landmark_big_ben
        "landmark_petra", "img_landmark_petra" -> R.drawable.img_landmark_petra
        "landmark_everest", "img_landmark_everest" -> R.drawable.img_landmark_everest
        "animal_cheetah", "img_animal_cheetah" -> R.drawable.img_animal_cheetah
        "animal_blue_whale", "img_animal_blue_whale" -> R.drawable.img_animal_blue_whale
        "animal_camel", "img_animal_camel" -> R.drawable.img_animal_camel
        "science_heart", "img_science_heart" -> R.drawable.img_science_heart
        else -> 0
    }
}

@Composable
fun QuestionImageCard(
    imageKey: String,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showZoomDialog by remember(imageKey) { mutableStateOf(false) }

    val drawableRes = remember(imageKey) {
        val builtIn = resolveBuiltInQuestionImage(imageKey)
        if (builtIn != 0) {
            builtIn
        } else {
            val sanitized = imageKey.trim().lowercase().replace(Regex("[^a-z0-9_]"), "")
            val direct = if (sanitized.isNotEmpty()) {
                context.resources.getIdentifier(sanitized, "drawable", context.packageName)
            } else 0
            if (direct != 0) {
                direct
            } else if (sanitized.isNotEmpty()) {
                context.resources.getIdentifier("img_$sanitized", "drawable", context.packageName)
            } else 0
        }
    }

    if (drawableRes != 0) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .height(210.dp)
                .clickable { showZoomDialog = true },
            shape = RoundedCornerShape(14.dp),
            color = NavyDeep,
            border = BorderStroke(1.2.dp, LuxuryGold.copy(alpha = 0.55f))
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Image(
                    painter = painterResource(id = drawableRes),
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.68f))
                            )
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.align(Alignment.CenterStart),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.ZoomIn,
                            contentDescription = "تكبير الصورة",
                            tint = GoldLight,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "اضغط لتكبير الصورة",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )
                    }
                }
            }
        }

        if (showZoomDialog) {
            Dialog(
                onDismissRequest = { showZoomDialog = false },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.94f))
                        .clickable { showZoomDialog = false }
                        .padding(16.dp)
                ) {
                    Image(
                        painter = painterResource(id = drawableRes),
                        contentDescription = contentDescription,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.Center)
                    )
                    IconButton(
                        onClick = { showZoomDialog = false },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 12.dp, end = 4.dp)
                            .background(NavyDeep.copy(alpha = 0.8f), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "إغلاق",
                            tint = GoldLight
                        )
                    }
                }
            }
        }
    } else {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .height(100.dp),
            shape = RoundedCornerShape(14.dp),
            color = NavyDeep,
            border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.4f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.BrokenImage,
                    contentDescription = null,
                    tint = GoldLight,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "تعذر تحميل الصورة لهذا السؤال",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }
    }
}
