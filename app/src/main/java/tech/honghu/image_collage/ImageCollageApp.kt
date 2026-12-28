package tech.honghu.image_collage

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import tech.honghu.image_collage.camera.CameraScreen
import tech.honghu.image_collage.collage.CollageScreen
import tech.honghu.image_collage.collage.EditorSession

private enum class AppRoute {
    HOME,
    EDIT,
    COLLAGE,
    CAMERA,
}

@Composable
fun ImageCollageApp() {
    var route by rememberSaveable { mutableStateOf(AppRoute.HOME) }
    when (route) {
        AppRoute.HOME -> HomeScreen(
            onEdit = { route = AppRoute.EDIT },
            onCollage = { route = AppRoute.COLLAGE },
            onCamera = { route = AppRoute.CAMERA },
        )
        AppRoute.EDIT -> CollageScreen(
            session = EditorSession.PHOTO_EDIT,
            onExit = { route = AppRoute.HOME },
        )
        AppRoute.COLLAGE -> CollageScreen(
            session = EditorSession.COLLAGE,
            onExit = { route = AppRoute.HOME },
        )
        AppRoute.CAMERA -> CameraScreen(
            onExit = { route = AppRoute.HOME },
        )
    }
}
