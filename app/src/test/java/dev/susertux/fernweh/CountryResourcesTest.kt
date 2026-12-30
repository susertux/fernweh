// SPDX-License-Identifier: Apache-2.0
package dev.susertux.fernweh

import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CountryResourcesTest {
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
    }

    @Test
    fun `Laender Codes und Namen sind positionsgleich und eindeutig`() {
        val codes = context.resources.getStringArray(R.array.country_codes)
        val names = context.resources.getStringArray(R.array.country_names)

        assertEquals(codes.size, names.size)
        assertEquals(codes.size, codes.toSet().size)
        assertEquals(names.size, names.toSet().size)

        val bqSeIndex = codes.indexOf("bq-se")
        assertTrue("Fehlender Code: bq-se", bqSeIndex >= 0)
        assertEquals("bq-se" to "Sint Eustatius", codes[bqSeIndex] to names[bqSeIndex])
        assertFalse("bq-se darf nicht mehr Saba anzeigen", names[bqSeIndex] == "Saba")
    }

    @Test
    fun `Fruehere Duplikate zeigen auf ihren eigenen Code`() {
        val codes = context.resources.getStringArray(R.array.country_codes)
        val names = context.resources.getStringArray(R.array.country_names)
        val expected = mapOf(
            "England (gb-eng)" to "gb-eng",
            "Guadeloupe (gp)" to "gp",
            "Martinique (mq)" to "mq",
            "Mayotte (yt)" to "yt",
            "Nordirland (gb-nir)" to "gb-nir",
            "Réunion (re)" to "re",
            "Schottland (gb-sct)" to "gb-sct",
            "St. Helena (sh)" to "sh",
            "St. Helena (sh-hl)" to "sh-hl",
            "Wales (gb-wls)" to "gb-wls"
        )

        expected.forEach { (name, code) ->
            val index = names.indexOf(name)
            assertTrue("Fehlender Anzeigename: $name", index >= 0)
            assertEquals(name, code, codes[index])
        }
    }
}
