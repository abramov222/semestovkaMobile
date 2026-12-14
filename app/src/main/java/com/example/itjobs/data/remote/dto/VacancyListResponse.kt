package com.example.itjobs.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class VacancyListResponse(
    val list: List<VacancyDto> = emptyList(),
    val meta: MetaDto = MetaDto()
)

@Serializable
data class MetaDto(
    val totalResults: Int = 0,
    val perPage: Int = 25,
    val currentPage: Int = 1,
    val totalPages: Int = 0
)

@Serializable
data class VacancyDto(
    val id: Long,
    val title: String,
    val remoteWork: Boolean = false,
    val qualification: String? = null,
    val publishedDate: PublishedDateDto? = null,
    val company: CompanyDto? = null,
    val salary: SalaryDto? = null,
    val predictedSalary: SalaryDto? = null,
    val divisions: List<TitleDto> = emptyList(),
    val skills: List<TitleDto> = emptyList(),
    val locations: List<TitleDto> = emptyList()
)

@Serializable
data class PublishedDateDto(
    val date: String? = null,
    val title: String? = null
)

@Serializable
data class CompanyDto(
    val title: String? = null,
    @SerialName("alias_name") val alias: String? = null,
    val logo: LogoDto? = null,
    val rating: RatingDto? = null
)

@Serializable
data class LogoDto(val src: String? = null)

@Serializable
data class RatingDto(val value: String? = null)

@Serializable
data class SalaryDto(
    val from: Long? = null,
    val to: Long? = null,
    val currency: String? = null,
    val formatted: String? = null
)

@Serializable
data class TitleDto(val title: String = "")
