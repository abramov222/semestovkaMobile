package com.example.itjobs.ui

import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.itjobs.ItJobsApplication
import com.example.itjobs.ui.details.VacancyDetailsViewModel
import com.example.itjobs.ui.favorites.FavoritesViewModel
import com.example.itjobs.ui.vacancies.VacanciesViewModel

object AppViewModelProvider {
    val Factory = viewModelFactory {
        initializer {
            val container = itJobsApplication().container
            VacanciesViewModel(
                repository = container.vacancyRepository,
                networkMonitor = container.networkMonitor,
                savedStateHandle = createSavedStateHandle()
            )
        }
        initializer {
            val container = itJobsApplication().container
            VacancyDetailsViewModel(
                repository = container.vacancyRepository,
                networkMonitor = container.networkMonitor,
                savedStateHandle = createSavedStateHandle()
            )
        }
        initializer {
            FavoritesViewModel(repository = itJobsApplication().container.vacancyRepository)
        }
    }
}

private fun CreationExtras.itJobsApplication(): ItJobsApplication =
    this[APPLICATION_KEY] as ItJobsApplication
