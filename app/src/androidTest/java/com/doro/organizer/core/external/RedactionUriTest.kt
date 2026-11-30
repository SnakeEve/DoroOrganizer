package com.doro.organizer.core.external

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.doro.organizer.data.maintenance.MaintenanceResult
import com.doro.organizer.testing.SENTINEL
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/**
 * testing.md I-39 and L-58 (a) (DEC-70, DEC-118 (9)) for the types that hold a `Uri` the JVM cannot build: every
 * launch kind's request and result, the picture kinds included, print only the kind, and a shared backup prints only
 * its class name.
 */
@RunWith(AndroidJUnit4::class)
class RedactionUriTest {
    @Test
    fun everyKindsRequestAndResult_printOnlyTheKind() {
        val uri = Uri.parse("content://x/$SENTINEL")
        for (kind in ExternalKind.entries) {
            val request = ExternalRequest(kind, Intent(Intent.ACTION_VIEW, uri), SENTINEL, Intent(SENTINEL))

            assertEquals("ExternalRequest(kind=$kind)", request.toString())
            assertEquals("ExternalResult(kind=$kind)", ExternalResult(kind, uri, Activity.RESULT_OK).toString())
        }
    }

    @Test
    fun aSharedBackup_printsOnlyItsClassName() {
        val shared = MaintenanceResult.BackupShared(Uri.parse("content://x/$SENTINEL"), SENTINEL)

        assertEquals("BackupShared", shared.toString())
    }
}
