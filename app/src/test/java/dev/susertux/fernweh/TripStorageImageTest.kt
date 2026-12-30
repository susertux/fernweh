// SPDX-License-Identifier: Apache-2.0
package dev.susertux.fernweh

import android.graphics.Bitmap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TripStorageImageTest {

    @Test
    fun `SampleSize begrenze bereits die Dekodierung`() {
        assertEquals(1, TripStorage.sampleSize(100, 50, 480))
        assertEquals(16, TripStorage.sampleSize(4000, 3000, 480))
        assertEquals(4, TripStorage.sampleSize(4000, 3000, 1280))
        assertEquals(1, TripStorage.sampleSize(0, 100, 480))
        assertEquals(1, TripStorage.sampleSize(100, 100, 0))
    }

    @Test
    fun `Decode Scaled File begrenzt die Ausgabe Kantenlaenge`() {
        val context = RuntimeEnvironment.getApplication()
        val file = File(context.filesDir, "scale-test.jpg")
        try {
            val bitmap = Bitmap.createBitmap(100, 50, Bitmap.Config.ARGB_8888)
            file.outputStream().use { output ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 100, output)
            }
            bitmap.recycle()
            assertTrue(file.length() > 0L)

            val scaled = TripStorage.decodeScaledFile(file, 10)

            assertNotNull(scaled)
            assertTrue(maxOf(scaled!!.width, scaled.height) <= 10)
        } finally {
            file.delete()
        }
    }

    @Test
    fun `Entfernter Regionalcode liefert null und es weiterhin ein Bitmap`() {
        val context = RuntimeEnvironment.getApplication()
        val trip = Trip(
            id = 99L,
            name = "Bestandsreise",
            departureMillis = 1_800_000_000_000L,
            hasImage = false,
            countryCode = "es-ib"
        )

        assertNull(TripStorage.loadBackground(context, trip, 480))

        val bitmap = TripStorage.loadBackground(context, trip.copy(countryCode = "es"), 480)
        assertNotNull(bitmap)
        bitmap?.let {
            assertTrue(it.width > 0 && it.height > 0)
            assertTrue(maxOf(it.width, it.height) <= 480)
            it.recycle()
        }
    }
}
