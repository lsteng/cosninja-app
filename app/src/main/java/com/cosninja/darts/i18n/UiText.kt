package com.cosninja.darts.i18n

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource

/**
 * Locale-aware UI text holder so ViewModels and network callbacks never bake a fixed locale string
 * into UI state; Compose resolves string resources dynamically against the active AppLanguage.
 */
sealed interface UiText {
    data class Dynamic(val value: String) : UiText
    data class Resource(
        @param:StringRes val resId: Int,
        val args: List<Any> = emptyList()
    ) : UiText {
        constructor(@StringRes resId: Int, vararg args: Any) : this(resId, args.toList())
    }

    @Composable
    fun asString(): String = when (this) {
        is Dynamic -> value
        is Resource -> if (args.isEmpty()) {
            stringResource(resId)
        } else {
            val resolvedArgs = args.map { arg ->
                if (arg is UiText) arg.asString() else arg
            }
            stringResource(resId, *resolvedArgs.toTypedArray())
        }
    }

    fun asString(context: Context): String = when (this) {
        is Dynamic -> value
        is Resource -> if (args.isEmpty()) {
            context.getString(resId)
        } else {
            val resolvedArgs = args.map { arg ->
                if (arg is UiText) arg.asString(context) else arg
            }
            context.getString(resId, *resolvedArgs.toTypedArray())
        }
    }
}
