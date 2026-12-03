package com.muyu.app.core.common

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

/**
 * Creates a typed [ViewModelProvider.Factory] for single-constructor [ViewModel] instantiation
 * with manual dependency injection.
 */
inline fun <reified VM : ViewModel> appViewModelFactory(
    crossinline creator: () -> VM
): ViewModelProvider.Factory {
    return object : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(VM::class.java)) {
                "Expected ${VM::class.java.simpleName} but requested ${modelClass.simpleName}"
            }
            @Suppress("UNCHECKED_CAST")
            return creator() as T
        }
    }
}
