package com.example.itjobs.data

import com.example.itjobs.data.remote.HabrCareerApi
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.converter.scalars.ScalarsConverterFactory

class HabrCareerApiTest {

    private lateinit var server: MockWebServer
    private lateinit var api: HabrCareerApi

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        val json = Json { ignoreUnknownKeys = true; coerceInputValues = true; explicitNulls = false }
        api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(ScalarsConverterFactory.create())
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(HabrCareerApi::class.java)
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun getVacancies_parsesListAndMeta() = runTest {
        server.enqueue(MockResponse().setBody(LIST_JSON))

        val response = api.getVacancies("kotlin", 1, null, true, null, "date")

        assertEquals(1, response.list.size)
        val vacancy = response.list.first()
        assertEquals(1000150000L, vacancy.id)
        assertEquals("Android-разработчик", vacancy.title)
        assertEquals("Ромашка", vacancy.company?.title)
        assertEquals("от 200 000 ₽", vacancy.salary?.formatted)
        assertEquals(listOf("Kotlin", "Jetpack Compose"), vacancy.skills.map { it.title })
        assertEquals(57, response.meta.totalResults)
        assertEquals(3, response.meta.totalPages)
    }

    @Test
    fun getVacancies_skipsEmptyParameters() = runTest {
        server.enqueue(MockResponse().setBody(LIST_JSON))

        api.getVacancies("kotlin", 2, null, true, null, null)

        val url = server.takeRequest().requestUrl!!
        assertEquals("/api/frontend/vacancies", url.encodedPath)
        assertEquals("kotlin", url.queryParameter("q"))
        assertEquals("2", url.queryParameter("page"))
        assertEquals("true", url.queryParameter("remote"))
        assertNull(url.queryParameter("qid"))
        assertNull(url.queryParameter("with_salary"))
        assertNull(url.queryParameter("sort"))
    }

    @Test
    fun getVacancyPage_returnsHtmlAsString() = runTest {
        server.enqueue(MockResponse().setBody("<html>ok</html>").setHeader("Content-Type", "text/html"))

        val html = api.getVacancyPage(42)

        assertEquals("<html>ok</html>", html)
        assertEquals("/vacancies/42", server.takeRequest().path)
    }

    @Test
    fun safeCall_mapsServerErrorToResult() = runTest {
        server.enqueue(MockResponse().setResponseCode(503))

        val result = safeCall { api.getVacancies(null, 1, null, null, null, null) }

        assertTrue(result is NetworkResult.Error)
        assertEquals(ErrorReason.Server, (result as NetworkResult.Error).reason)
    }

    @Test
    fun safeCall_mapsBrokenJsonToBadResponse() = runTest {
        server.enqueue(MockResponse().setBody("{\"list\": [{\"id\": \"не число\"}]}"))

        val result = safeCall { api.getVacancies(null, 1, null, null, null, null) }

        assertEquals(ErrorReason.BadResponse, (result as NetworkResult.Error).reason)
    }

    private companion object {
        const val LIST_JSON = """
        {
          "list": [{
            "id": 1000150000,
            "title": "Android-разработчик",
            "remoteWork": true,
            "qualification": "Middle",
            "publishedDate": {"date": "2026-12-10T10:00:00+03:00", "title": "10 декабря"},
            "company": {"title": "Ромашка", "alias_name": "romashka", "logo": {"src": "https://habr.com/logo.png"}, "rating": null},
            "salary": {"from": 200000, "to": null, "currency": "rur", "formatted": "от 200 000 ₽"},
            "divisions": [{"title": "Мобильная разработка"}],
            "skills": [{"title": "Kotlin"}, {"title": "Jetpack Compose"}],
            "locations": [{"title": "Москва"}],
            "unknownField": 1
          }],
          "meta": {"totalResults": 57, "perPage": 25, "currentPage": 1, "totalPages": 3}
        }
        """
    }
}
