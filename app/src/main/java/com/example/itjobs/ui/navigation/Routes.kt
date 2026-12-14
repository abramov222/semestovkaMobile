package com.example.itjobs.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
object VacanciesRoute

@Serializable
object FavoritesRoute

// Заголовок передается вместе с id, чтобы показать его в шапке до загрузки данных.
@Serializable
data class VacancyDetailsRoute(val id: Long, val title: String)
