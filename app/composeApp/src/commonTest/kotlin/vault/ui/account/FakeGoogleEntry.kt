package vault.ui.account

import kotlinx.coroutines.CompletableDeferred
import vault.account.GoogleAnswer
import vault.account.GoogleEntry

// Google's screen stays open until the test answers for the person.
internal class FakeGoogleEntry : GoogleEntry {
    var asks = 0
        private set
    var forgets = 0
        private set
    var answer = CompletableDeferred<GoogleAnswer>()

    override suspend fun ask(): GoogleAnswer {
        asks++
        return answer.await()
    }

    override suspend fun forget() {
        forgets++
    }

    fun accept() = answer.complete(GoogleAnswer.Identity("proof.of.identity", "N".repeat(43)))
}
