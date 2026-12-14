package com.example.itjobs.data

import com.example.itjobs.data.remote.VacancyPageParser
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VacancyPageParserTest {

    private val parser = VacancyPageParser(Json { ignoreUnknownKeys = true })

    @Test
    fun parse_readsJobPostingFromPage() {
        val html = """
            <html><head>
            <script type="application/ld+json">{
              "@context": "http://schema.org",
              "@type": "JobPosting",
              "title": "Android-разработчик",
              "description": "<p>Пишем на <strong>Kotlin</strong></p>",
              "employmentType": "FULL_TIME",
              "validThrough": "2027-01-10T12:00:00+03:00",
              "jobLocationType": "TELECOMMUTE",
              "hiringOrganization": {"@type": "Organization", "name": "Ромашка", "sameAs": "https://romashka.ru"}
            }</script>
            </head><body></body></html>
        """.trimIndent()

        val page = parser.parse(html)

        assertEquals("Android-разработчик", page.title)
        assertEquals("<p>Пишем на <strong>Kotlin</strong></p>", page.descriptionHtml)
        assertEquals("FULL_TIME", page.employmentType)
        assertEquals("2027-01-10T12:00:00+03:00", page.validThrough)
        assertEquals("https://romashka.ru", page.companySite)
        assertTrue(page.isRemote)
    }

    @Test
    fun parse_takesFirstValueWhenFieldIsArray() {
        val html = """<script type="application/ld+json">{"description": "x", "employmentType": ["PART_TIME", "FULL_TIME"]}</script>"""

        val page = parser.parse(html)

        assertEquals("PART_TIME", page.employmentType)
        assertEquals(false, page.isRemote)
    }

    @Test(expected = IllegalStateException::class)
    fun parse_throwsWhenPageHasNoVacancyData() {
        parser.parse("<html><body>Страница не найдена</body></html>")
    }
}
