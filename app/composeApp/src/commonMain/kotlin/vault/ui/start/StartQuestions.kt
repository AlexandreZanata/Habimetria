package vault.ui.start

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import vault.local.ExitCandidate
import vault.local.formatAddress
import vault.ui.AppContainer
import vault.ui.components.rememberActionRunner
import vault.ui.inspection.openInspection

// Shows the question the answers are at. Each one keeps its own scroll
// position and search text for when the user comes back to it.
@Composable
internal fun StartQuestions(
    container: AppContainer,
    data: StartData,
    answers: StartAnswers,
    onChange: ((StartAnswers) -> StartAnswers) -> Unit,
    onExit: (ExitCandidate) -> Unit,
) {
    val options = data.options
    val kept = rememberSaveableStateHolder()
    kept.SaveableStateProvider(answers.step.name) {
        Box(Modifier.semantics { paneTitle = answers.title() }) {
            when (answers.step) {
                StartStep.KIND -> KindQuestion(data.known, answers.kind) { kind -> onChange { it.chooseKind(kind, options) } }
                StartStep.EXIT -> ExitQuestion(
                    data.candidates, data.startedExits, ofProperty = data.known != null, onChoose = onExit,
                    onContinue = container.navigator::openInspection,
                    onElsewhere = { onChange { it.exitWithoutEntry(options) } },
                )
                StartStep.PROPERTY -> PropertyQuestion(
                    container.session, data.properties, answers.propertyId,
                    onChoose = { id -> onChange { it.chooseProperty(id, options) } },
                    onOther = { onChange { it.otherAddress() } },
                )
                StartStep.ADDRESS -> TypedAddress(container, data, answers, onChange)
                StartStep.EARLIER_ENTRY -> EarlierEntryQuestion(
                    data.property(answers.propertyId),
                    data.candidates.filter { it.propertyId == answers.propertyId },
                    answers.kind, onRegisterExit = onExit,
                    onKeepSeparate = { onChange { it.keepSeparate() } },
                )
                StartStep.ROOMS -> {
                    val request = answers.toRequest()
                    RoomsQuestion(
                        property = data.nameOf(answers),
                        suggestions = data.suggestions,
                        rooms = answers.rooms,
                        busy = JourneyCreation.running,
                        error = JourneyCreation.error(request),
                        onChange = onChange,
                        onStart = { if (request != null) JourneyCreation.start(container, request) },
                    )
                }
            }
        }
    }
}

// The address question, with the check for one already registered.
@Composable
private fun TypedAddress(
    container: AppContainer,
    data: StartData,
    answers: StartAnswers,
    onChange: ((StartAnswers) -> StartAnswers) -> Unit,
) {
    val search = rememberActionRunner()
    var knownId by rememberSaveable { mutableStateOf<String?>(null) }
    AddressQuestion(
        form = answers.address,
        title = answers.title(),
        busy = search.busy,
        error = search.error,
        onChange = { change -> onChange { it.copy(address = change(it.address)) } },
        onContinue = {
            val typed = answers.address.parts()
            search.run {
                val known = withContext(Dispatchers.Default) { container.session.starter.matchingProperty(typed) }
                if (known == null) onChange { it.useTypedAddress() } else knownId = known.id
            }
        },
    )
    data.property(knownId)?.let { known ->
        KnownAddressDialog(
            known,
            onUse = {
                knownId = null
                onChange { it.chooseProperty(known.id, data.options) }
            },
            onRegisterAnyway = {
                knownId = null
                onChange { it.useTypedAddress() }
            },
            onDismiss = { knownId = null },
        )
    }
}

private fun StartAnswers.title(): String = when (step) {
    StartStep.KIND -> StartStrings.kindTitle
    StartStep.EXIT, StartStep.PROPERTY -> StartStrings.propertyTitle
    // After the list, the form is the answer "another address".
    StartStep.ADDRESS -> if (StartStep.PROPERTY in trail) StartStrings.otherAddress else StartStrings.propertyTitle
    StartStep.EARLIER_ENTRY -> StartStrings.earlierTitle
    StartStep.ROOMS -> StartStrings.roomsTitle
}

private fun StartData.nameOf(answers: StartAnswers): Pair<String, String?> {
    val stored = property(answers.propertyId)
    if (stored != null) return stored.displayName to stored.addressBelowName
    return answers.address.parts().run { formatAddress(street, number, complement, neighborhood) } to null
}
