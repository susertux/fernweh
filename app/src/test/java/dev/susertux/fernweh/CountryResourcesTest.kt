package dev.susertux.fernweh

import android.content.Context
import org.junit.Assert.assertEquals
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
    }

    @Test
    fun `Fruehere Duplikate zeigen auf ihren eigenen Code`() {
        val codes = context.resources.getStringArray(R.array.country_codes)
        val names = context.resources.getStringArray(R.array.country_names)
        val expected = mapOf(
            "England (gb-eng)" to "gb-eng",
            "England (nf-england)" to "nf-england",
            "Guadeloupe (gp)" to "gp",
            "Guadeloupe (nf-guadeloupe)" to "nf-guadeloupe",
            "Martinique (mq)" to "mq",
            "Martinique (nf-martinique)" to "nf-martinique",
            "Mayotte (yt)" to "yt",
            "Mayotte (nf-mayotte)" to "nf-mayotte",
            "Nordirland (gb-nir)" to "gb-nir",
            "Nordirland (nf-nordirland)" to "nf-nordirland",
            "Réunion (re)" to "re",
            "Réunion (nf-reunion)" to "nf-reunion",
            "Schottland (gb-sct)" to "gb-sct",
            "Schottland (nf-schottland)" to "nf-schottland",
            "St. Helena (sh)" to "sh",
            "St. Helena (sh-hl)" to "sh-hl",
            "Wales (gb-wls)" to "gb-wls",
            "Wales (nf-wales)" to "nf-wales"
        )

        expected.forEach { (name, code) ->
            val index = names.indexOf(name)
            assertTrue("Fehlender Anzeigename: $name", index >= 0)
            assertEquals(name, code, codes[index])
        }
    }
}
