package ru.stasoft.mynotes.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ru.stasoft.mynotes.R

/**
 * Стиль иконок папок и заметок: 0 — объёмные, 1 — стеклянные, 2 — плоские, 3 — мягкие,
 * 4 — контурные, 5 — градиентные, 6 — неон. Совпадает с порядком стилей кнопок.
 */
val LocalIconStyle = compositionLocalOf { 0 }

/** Виды иконок: папка закрытая и открытая, заметка с текстом, с фото, со списком. */
object NoteKind {
    const val FOLDER = 0
    const val FOLDER_OPEN = 1
    const val TEXT = 2
    const val PHOTO = 3
    const val LIST = 4
}

/**
 * Готовые картинки из набора: [стиль][вид][0 — светлая тема, 1 — тёмная тема].
 * Рисунки вырезаны из набора без изменений.
 */
private val ICONS: Array<Array<IntArray>> = arrayOf(
    arrayOf( // 0 — объёмные
        intArrayOf(R.drawable.ic_vol_folder_light, R.drawable.ic_vol_folder_dark),
        intArrayOf(R.drawable.ic_vol_folderopen_light, R.drawable.ic_vol_folderopen_dark),
        intArrayOf(R.drawable.ic_vol_text_light, R.drawable.ic_vol_text_dark),
        intArrayOf(R.drawable.ic_vol_photo_light, R.drawable.ic_vol_photo_dark),
        intArrayOf(R.drawable.ic_vol_list_light, R.drawable.ic_vol_list_dark),
    ),
    arrayOf( // 1 — стеклянные
        intArrayOf(R.drawable.ic_glass_folder_light, R.drawable.ic_glass_folder_dark),
        intArrayOf(R.drawable.ic_glass_folderopen_light, R.drawable.ic_glass_folderopen_dark),
        intArrayOf(R.drawable.ic_glass_text_light, R.drawable.ic_glass_text_dark),
        intArrayOf(R.drawable.ic_glass_photo_light, R.drawable.ic_glass_photo_dark),
        intArrayOf(R.drawable.ic_glass_list_light, R.drawable.ic_glass_list_dark),
    ),
    arrayOf( // 2 — плоские
        intArrayOf(R.drawable.ic_flat_folder_light, R.drawable.ic_flat_folder_dark),
        intArrayOf(R.drawable.ic_flat_folderopen_light, R.drawable.ic_flat_folderopen_dark),
        intArrayOf(R.drawable.ic_flat_text_light, R.drawable.ic_flat_text_dark),
        intArrayOf(R.drawable.ic_flat_photo_light, R.drawable.ic_flat_photo_dark),
        intArrayOf(R.drawable.ic_flat_list_light, R.drawable.ic_flat_list_dark),
    ),
    arrayOf( // 3 — мягкие
        intArrayOf(R.drawable.ic_soft_folder_light, R.drawable.ic_soft_folder_dark),
        intArrayOf(R.drawable.ic_soft_folderopen_light, R.drawable.ic_soft_folderopen_dark),
        intArrayOf(R.drawable.ic_soft_text_light, R.drawable.ic_soft_text_dark),
        intArrayOf(R.drawable.ic_soft_photo_light, R.drawable.ic_soft_photo_dark),
        intArrayOf(R.drawable.ic_soft_list_light, R.drawable.ic_soft_list_dark),
    ),
    arrayOf( // 4 — контурные
        intArrayOf(R.drawable.ic_out_folder_light, R.drawable.ic_out_folder_dark),
        intArrayOf(R.drawable.ic_out_folderopen_light, R.drawable.ic_out_folderopen_dark),
        intArrayOf(R.drawable.ic_out_text_light, R.drawable.ic_out_text_dark),
        intArrayOf(R.drawable.ic_out_photo_light, R.drawable.ic_out_photo_dark),
        intArrayOf(R.drawable.ic_out_list_light, R.drawable.ic_out_list_dark),
    ),
    arrayOf( // 5 — градиентные
        intArrayOf(R.drawable.ic_grad_folder_light, R.drawable.ic_grad_folder_dark),
        intArrayOf(R.drawable.ic_grad_folderopen_light, R.drawable.ic_grad_folderopen_dark),
        intArrayOf(R.drawable.ic_grad_text_light, R.drawable.ic_grad_text_dark),
        intArrayOf(R.drawable.ic_grad_photo_light, R.drawable.ic_grad_photo_dark),
        intArrayOf(R.drawable.ic_grad_list_light, R.drawable.ic_grad_list_dark),
    ),
    arrayOf( // 6 — неон
        intArrayOf(R.drawable.ic_neon_folder_light, R.drawable.ic_neon_folder_dark),
        intArrayOf(R.drawable.ic_neon_folderopen_light, R.drawable.ic_neon_folderopen_dark),
        intArrayOf(R.drawable.ic_neon_text_light, R.drawable.ic_neon_text_dark),
        intArrayOf(R.drawable.ic_neon_photo_light, R.drawable.ic_neon_photo_dark),
        intArrayOf(R.drawable.ic_neon_list_light, R.drawable.ic_neon_list_dark),
    ),
)

/** Картинка иконки: [style] 0..6, [kind] из [NoteKind], тема берётся из текущих цветов. */
fun iconRes(style: Int, kind: Int, dark: Boolean): Int =
    ICONS[style.coerceIn(0, ICONS.size - 1)][kind.coerceIn(0, NoteKind.LIST)][if (dark) 1 else 0]

/** Иконка папки или заметки из набора. Стиль — из настройки «Иконки». */
@Composable
fun NoteGlyph(
    kind: Int,
    size: Dp = 46.dp,
    modifier: Modifier = Modifier,
    style: Int = LocalIconStyle.current,
) {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    Image(
        painter = painterResource(iconRes(style, kind, dark)),
        contentDescription = null,
        modifier = modifier.size(size),
    )
}

/** Образец стиля: открытая папка и заметка на светлой и на тёмной панели рядом. */
@Composable
fun IconSkinPreview(style: Int, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf(false, true).forEach { dark ->
            MaterialTheme(
                colorScheme = if (dark) darkColorScheme(surface = Color(0xFF14161C))
                else lightColorScheme(surface = Color(0xFFF7F7FB)),
            ) {
                Row(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (dark) Color(0xFF1D1F27) else Color(0xFFF1F2F8))
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NoteGlyph(NoteKind.FOLDER_OPEN, size = 38.dp, style = style)
                    Spacer(Modifier.width(10.dp))
                    NoteGlyph(NoteKind.TEXT, size = 38.dp, style = style)
                }
            }
        }
    }
}
