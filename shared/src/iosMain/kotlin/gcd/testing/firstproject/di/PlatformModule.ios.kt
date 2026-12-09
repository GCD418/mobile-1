package gcd.testing.firstproject.di

import org.koin.core.module.Module
import org.koin.dsl.module

actual fun platformModule(): Module = module {
    // iOS platform bindings (Android is the active target in this project)
}
