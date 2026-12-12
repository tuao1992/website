package com.weldrite.app.ui

import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.CreationExtras
import com.weldrite.app.WeldriteApplication
import com.weldrite.app.core.AppContainer

/** The app's dependency container, for ViewModel factories. */
val CreationExtras.container: AppContainer
    get() = (checkNotNull(this[APPLICATION_KEY]) as WeldriteApplication).container
