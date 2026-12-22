package tech.honghu.image_collage.collage

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import tech.honghu.image_collage.R

@Composable
internal fun EditorBackButton(
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    TextButton(onClick = onClick, enabled = enabled) {
        Image(
            painter = painterResource(R.mipmap.goback),
            contentDescription = stringResource(R.string.back),
            modifier = Modifier.size(22.dp),
        )
    }
}
