package com.doro.organizer.core.external

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.Lifecycle
import androidx.test.espresso.intent.Intents
import androidx.test.espresso.intent.Intents.intending
import androidx.test.espresso.intent.matcher.IntentMatchers.hasAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.doro.organizer.model.KeyMode
import com.doro.organizer.session.GateState
import com.doro.organizer.session.Resume
import com.doro.organizer.testing.GateScene
import com.doro.organizer.testing.GateTest
import com.doro.organizer.testing.appIntents
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith

/**
 * L-19 (`ExternalActivities` part): a launch that finds no activity is reported on `failures` and leaves no re-lock
 * exemption, so the next process ON_STOP locks (security.md § 7.7, architecture.md § Result launchers). The picture
 * kinds (DEC-118 (3), (12)(c)) open the document picker for JPEG and PNG, answered by Espresso-Intents.
 */
@RunWith(AndroidJUnit4::class)
class ExternalActivitiesTest : GateTest() {
    @Test
    fun aLaunchWithoutHandler_isAFailure_andLeavesNoExemption() = runBlocking<Unit> {
        scene.plant(KeyMode.PLAIN, lock = true)
        scene.gateway.succeed()
        scene.coldStart()
        scene.awaitGate(GateState.Ready)
        val external = app.container.externalActivities
        val failure = async(start = CoroutineStart.UNDISPATCHED) { withTimeout(GateScene.TIMEOUT_MS) { external.failures.first() } }
        GateScene.onMain { external.request(ExternalRequest(ExternalKind.Enroll, Intent(NO_SUCH_ACTION))) }
        assertEquals(ExternalKind.Enroll, failure.await())
        GateScene.onMain { scene.process.moveTo(Lifecycle.State.CREATED) }
        scene.awaitGate(GateState.Locked(Resume.Ready))
    }

    @Test
    fun aMissingHandler_andAMissingFallback_areReportedOnce() = runBlocking {
        scene.plant(KeyMode.PLAIN)
        scene.coldStart()
        scene.awaitGate(GateState.Ready)
        val external = app.container.externalActivities
        val failure = async(start = CoroutineStart.UNDISPATCHED) { withTimeout(GateScene.TIMEOUT_MS) { external.failures.first() } }
        val request = ExternalRequest(ExternalKind.Enroll, Intent(NO_SUCH_ACTION), fallbackIntent = Intent(NO_SUCH_ACTION + "_2"))
        GateScene.onMain { external.request(request) }
        assertEquals("both failed: reported once", ExternalKind.Enroll, failure.await())
    }

    @Test
    fun eachPictureKind_opensTheDocumentPickerForJpegAndPng_andItsPickWaitsInTheInboxUnderThatKind() = runBlocking<Unit> {
        scene.plant(KeyMode.PLAIN)
        scene.coldStart()
        scene.awaitGate(GateState.Ready)
        val external = app.container.externalActivities
        Intents.init()
        try {
            intending(hasAction(Intent.ACTION_OPEN_DOCUMENT))
                .respondWith(Instrumentation.ActivityResult(Activity.RESULT_OK, Intent().setData(DOCUMENT)))
            for (kind in listOf(ExternalKind.PictureBeforeUnlock, ExternalKind.PictureAfterUnlock)) {
                GateScene.onMain { external.request(ExternalRequest(kind)) }

                val waiting = withTimeout(GateScene.TIMEOUT_MS) { external.inbox.filterNotNull().first() }
                assertEquals(kind, waiting.kind)
                assertEquals(DOCUMENT, waiting.uri)
                assertEquals(Activity.RESULT_OK, waiting.resultCode)
                var taken: ExternalResult? = null
                GateScene.onMain { taken = external.take(kind) }
                assertSame(waiting, taken)
            }
            val sent = appIntents()
            assertEquals(2, sent.size)
            for (intent in sent) {
                assertEquals(Intent.ACTION_OPEN_DOCUMENT, intent.action)
                assertEquals(listOf("image/jpeg", "image/png"), intent.getStringArrayExtra(Intent.EXTRA_MIME_TYPES)?.toList())
            }
        } finally {
            Intents.release()
        }
    }

    private companion object {
        const val NO_SUCH_ACTION = "com.doro.organizer.test.NO_SUCH_ACTION"
        val DOCUMENT: Uri = Uri.parse("content://com.doro.organizer.test/picked-picture")
    }
}
