package uz.alien.dictup.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/**
 * Ilovadagi dialoglar qolipi (eskisida `AlertDialog` + shaffof oyna + `setLayout(85%)`):
 * oyna ekran kengligining [widthFraction] qismini egallaydi, fon va burchaklarni [content] o'zi chizadi.
 */
@Composable
fun AppDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    widthFraction: Float = DEFAULT_WIDTH_FRACTION,
    dismissOnClickOutside: Boolean = true,
    content: @Composable () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = dismissOnClickOutside,
        ),
    ) {
        Box(modifier = modifier.fillMaxWidth(widthFraction)) { content() }
    }
}

const val DEFAULT_WIDTH_FRACTION = 0.85f
