package vault.account

import androidx.credentials.exceptions.ClearCredentialUnknownException
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialCustomException
import androidx.credentials.exceptions.GetCredentialInterruptedException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnknownException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class GoogleProblemsTest {
    @Test fun failuresBecomeWordsOfTheApp() {
        val expected = mapOf(
            GetCredentialCancellationException() to GoogleAnswer.Closed,
            NoCredentialException() to GoogleAnswer.NoAccount,
            GetCredentialProviderConfigurationException() to GoogleAnswer.OutdatedServices,
            GetCredentialInterruptedException() to GoogleAnswer.Interrupted,
            GetCredentialUnsupportedException() to GoogleAnswer.Unavailable,
            GetCredentialUnknownException() to GoogleAnswer.Unavailable,
            GetCredentialCustomException("another") to GoogleAnswer.Unavailable,
        )
        expected.forEach { (failure, answer) -> assertEquals(answer, failure.toAnswer(), failure.javaClass.simpleName) }
    }

    // Leaving the account and erasing the phone go on in any case.
    @Test fun googleNeverStopsWhoIsLeaving() = runTest {
        val google = FakeCredentials()
        val choice = GoogleChoice { google }
        choice.forget()
        google.clearing = { it.onError(ClearCredentialUnknownException()) }
        choice.forget()
        google.clearing = { throw IllegalStateException("no services") }
        choice.forget()
        assertEquals(0, currentTime)
        google.clearing = { }
        choice.forget()
        assertEquals(5_000, currentTime, "no answer in time")
        assertEquals(4, google.cleared)
        GoogleChoice { throw IllegalStateException("no services") }.forget()
    }
}
