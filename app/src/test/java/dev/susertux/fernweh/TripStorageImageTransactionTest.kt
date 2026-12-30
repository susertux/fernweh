// SPDX-License-Identifier: Apache-2.0
package dev.susertux.fernweh

import android.content.Context
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TripStorageImageTransactionTest {
    private lateinit var context: Context
    private val tripId = 42L

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        deleteFiles()
    }

    @After
    fun tearDown() {
        deleteFiles()
    }

    @Test
    fun `Pending Bild ersetzt das Ziel erst beim Commit`() {
        val target = TripStorage.backgroundFile(context, tripId)
        target.writeText("old")
        val pending = TripStorage.pendingBackgroundFile(context, tripId)
        pending.writeText("new")

        assertEquals("old", target.readText())
        assertTrue(TripStorage.commitPendingBackground(context, tripId))

        assertEquals("new", target.readText())
        assertFalse(pending.exists())
    }

    @Test
    fun `Delete Backup ueberlebt und Undo stellt das Bild wieder her`() {
        TripStorage.saveTrips(context, emptyList())
        val target = TripStorage.backgroundFile(context, tripId)
        target.writeText("image")

        val backup = requireNotNull(TripStorage.backupBackground(context, tripId))
        assertFalse(target.exists())
        assertEquals("image", backup.readText())

        TripStorage.deleteTrip(context, tripId)
        assertTrue(backup.exists())
        assertTrue(TripStorage.restoreBackground(context, tripId, backup))

        assertEquals("image", target.readText())
        assertFalse(backup.exists())
    }

    @Test
    fun `Cleanup entfernt nur Temp und Delete Dateien`() {
        val target = TripStorage.backgroundFile(context, tripId).apply { writeText("target") }
        val pending = TripStorage.pendingBackgroundFile(context, tripId).apply { writeText("pending") }
        val temp = TripStorage.pendingBackgroundTempFile(context, tripId).apply { writeText("temp") }
        val deleted = TripStorage.deletedBackgroundFile(context, tripId).apply { writeText("deleted") }

        TripStorage.cleanupTemporaryBackgrounds(context)

        assertTrue(target.exists())
        assertTrue(pending.exists())
        assertFalse(temp.exists())
        assertFalse(deleted.exists())
    }

    private fun deleteFiles() {
        listOf(
            TripStorage.backgroundFile(context, tripId),
            TripStorage.pendingBackgroundFile(context, tripId),
            TripStorage.pendingBackgroundTempFile(context, tripId),
            TripStorage.deletedBackgroundFile(context, tripId)
        ).forEach(File::delete)
    }
}
