package ru.nto.guestmanagement.mobile.ui.refresh

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

/**
 * Вызывает [onResume] при каждом возвращении на экран: первый показ, возврат из деталей/формы и из фона.
 * Реализация подписывается на жизненный цикл при входе в композицию, поэтому добавление наблюдателя
 * на уже возобновлённом экране сразу доставляет `ON_RESUME`.
 */
@Composable
fun ResumeEffect(onResume: () -> Unit) {
    val callback by rememberUpdatedState(onResume)
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) callback()
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
}
