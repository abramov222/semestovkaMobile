package com.example.itjobs.data.remote

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject

data class ParsedVacancyPage(
    val title: String?,
    val descriptionHtml: String,
    val employmentType: String?,
    val validThrough: String?,
    val companySite: String?,
    val isRemote: Boolean
)

class VacancyPageParser(private val json: Json) {

    // На странице вакансии есть разметка schema.org JobPosting, из нее берем описание.
    fun parse(html: String): ParsedVacancyPage {
        val raw = LD_JSON_REGEX.find(html)?.groupValues?.get(1)
            ?: throw IllegalStateException("На странице нет данных вакансии")
        val root = json.parseToJsonElement(raw).jsonObject
        return ParsedVacancyPage(
            title = root.string("title"),
            descriptionHtml = root.string("description").orEmpty(),
            employmentType = root.string("employmentType"),
            validThrough = root.string("validThrough"),
            companySite = (root["hiringOrganization"] as? JsonObject)?.string("sameAs"),
            isRemote = root.string("jobLocationType") == "TELECOMMUTE"
        )
    }

    private fun JsonObject.string(key: String): String? = when (val value: JsonElement? = this[key]) {
        is JsonPrimitive -> value.contentOrNull
        is JsonArray -> (value.firstOrNull() as? JsonPrimitive)?.contentOrNull
        else -> null
    }

    private companion object {
        val LD_JSON_REGEX = Regex(
            "<script type=\"application/ld\\+json\">(.*?)</script>",
            RegexOption.DOT_MATCHES_ALL
        )
    }
}
