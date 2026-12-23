package com.exelyn.lyndex.ui.lyndex

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil3.compose.AsyncImage
import com.exelyn.lyndex.EdgeToEdgeDialogProperties
import com.exelyn.lyndex.ui.composables.profile.DisableDialogWindowEffects
import lyndex.app.generated.resources.Res
import lyndex.app.generated.resources.close
import org.jetbrains.compose.resources.vectorResource

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LxChatImageViewer(url: String, onDismiss: () -> Unit) {
    var scale by remember(url) { mutableFloatStateOf(1f) }
    val transformState = rememberTransformableState { zoomChange, _, _ ->
        scale = (scale * zoomChange).coerceIn(1f, 4f)
    }

    Dialog(onDismissRequest = onDismiss, properties = EdgeToEdgeDialogProperties()) {
        DisableDialogWindowEffects()
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            AsyncImage(
                model = url,
                contentDescription = "Photo",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
                    .graphicsLayer(scaleX = scale, scaleY = scale)
                    .transformable(transformState)
                    .pointerInput(url) {
                        detectTapGestures(
                            onDoubleTap = { scale = if (scale > 1f) 1f else 2.5f },
                        )
                    },
            )
            Box(
                Modifier.align(Alignment.TopEnd).padding(top = 20.dp, end = 16.dp)
                    .size(40.dp).clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.14f))
                    .clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    vectorResource(Res.drawable.close),
                    contentDescription = "Close photo",
                    tint = Color.White,
                    modifier = Modifier.size(19.dp),
                )
            }
            Text(
                if (scale > 1f) "Double-tap to reset" else "Pinch to zoom",
                color = Color.White.copy(alpha = 0.55f),
                fontSize = 11.sp,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp),
            )
        }
    }
}
