package io.github.ngth1010v.outgo.ui

import androidx.compose.runtime.staticCompositionLocalOf
import io.github.ngth1010v.outgo.di.AppContainer

val LocalAppContainer = staticCompositionLocalOf<AppContainer> {
    error("LocalAppContainer not provided — wrap the app in CompositionLocalProvider from MainActivity")
}
