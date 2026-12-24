package vault.ui.start

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import vault.local.deviceUtcOffsetMinutes
import vault.local.formatDeviceDate
import vault.ui.AppContainer
import vault.ui.components.BodyText
import vault.ui.components.ConfirmDialog
import vault.ui.components.LoadedContent
import vault.ui.components.LoadingSkeleton
import vault.ui.components.ScrollScreen
import vault.ui.components.SkeletonCard
import vault.ui.components.SkeletonLine
import vault.ui.components.rememberLoader
import vault.ui.inspection.StartExitDialog
import vault.ui.shell.BackInterceptor

// Step 1: kind, Property and Rooms, one question at a time. Nothing is
// stored before the last answer, so Back only returns to a question.
@Composable
fun NewInspectionScreen(container: AppContainer, propertyId: String?) {
    val data = rememberLoader(propertyId) { readStartData(container.session, propertyId) }
    var answers by rememberSaveable(stateSaver = StartAnswersSaver) { mutableStateOf(StartAnswers()) }
    var leaving by rememberSaveable { mutableStateOf(false) }
    var exitTenancy by rememberSaveable { mutableStateOf<String?>(null) }

    BackInterceptor(container.navigator) {
        val previous = answers.back()
        when {
            JourneyCreation.running -> true
            previous != null -> {
                answers = previous
                true
            }
            answers.hasWork -> {
                leaving = true
                true
            }
            else -> false
        }
    }

    val value = data.value
    if (value == null) {
        ScrollScreen { LoadedContent(data, skeleton = { StartSkeleton() }) {} }
        return
    }
    StartQuestions(
        container, value, answers,
        onChange = { change -> answers = change(answers) },
        onExit = { exitTenancy = it.tenancyId },
    )
    exitTenancy?.let { tenancyId ->
        val offset = remember { deviceUtcOffsetMinutes() }
        val sealedAt = value.candidates.firstOrNull { it.tenancyId == tenancyId }?.entrySealedAtDevice
        StartExitDialog(container, tenancyId, formatDeviceDate(sealedAt, offset), onDismiss = { exitTenancy = null })
    }
    if (leaving) {
        ConfirmDialog(
            title = StartStrings.leaveTitle,
            confirmLabel = StartStrings.leaveConfirm,
            dismissLabel = StartStrings.leaveStay,
            onConfirm = {
                leaving = false
                container.navigator.up()
            },
            onDismiss = { leaving = false },
        ) { BodyText(StartStrings.leaveBody) }
    }
}

@Composable
private fun StartSkeleton() = LoadingSkeleton {
    SkeletonLine(0.7f)
    repeat(3) { SkeletonCard { SkeletonLine(0.5f); SkeletonLine(0.9f) } }
}
