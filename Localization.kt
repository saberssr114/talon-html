package com.talon.vault.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import com.talon.vault.core.i18n.fmt
import com.talon.vault.core.i18n.t
import com.talon.vault.domain.model.Language

/** Current UI language; drives instant in-app language switches and RTL layout direction. */
val LocalLanguage = staticCompositionLocalOf { Language.EN }

@Composable
fun tr(key: String): String = LocalLanguage.current.t(key)

@Composable
fun tr(key: String, vararg args: Any): String = LocalLanguage.current.fmt(key, *args)
