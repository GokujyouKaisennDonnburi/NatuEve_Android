package org.natuportal.natueve.ui.theme

import android.graphics.Matrix
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.dp
import org.natuportal.natueve.R

// Web は幅 1343px の画像を 900px に縮めて敷く。柄の 1 周期（347px）だけを切り出したので、同じ縮尺にする
private val PATTERN_TILE_SIZE = 232.5.dp

/** ページの背景（地の色と葉の柄）を敷く。 */
@Composable
internal fun Modifier.leafPatternBackground(): Modifier {
    val image = ImageBitmap.imageResource(R.drawable.web_leaf_pattern)
    val color = MaterialTheme.natuEveColors.leafPattern
    return background(MaterialTheme.colorScheme.background)
        .drawWithCache {
            val scale = PATTERN_TILE_SIZE.toPx() / image.width
            val shader = ImageShader(image, TileMode.Repeated, TileMode.Repeated)
            shader.setLocalMatrix(Matrix().apply { setScale(scale, scale) })
            val brush = ShaderBrush(shader)
            onDrawBehind { drawRect(brush = brush, colorFilter = ColorFilter.tint(color)) }
        }
}
