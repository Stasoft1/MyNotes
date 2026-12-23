package ru.stasoft.mynotes

import android.os.Build
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.core.view.WindowCompat
import androidx.compose.ui.platform.LocalContext
import androidx.fragment.app.FragmentActivity
import ru.stasoft.mynotes.reminders.ReminderNotifier
import ru.stasoft.mynotes.ui.AppRoot
import ru.stasoft.mynotes.ui.AppViewModel

class MainActivity : FragmentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Скриншоты разрешены, но в списке недавних приложений содержимое не показывается.
        if (android.os.Build.VERSION.SDK_INT >= 33) setRecentsScreenshotEnabled(false)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            MyNotesTheme(vm.themeMode) {
                androidx.compose.runtime.CompositionLocalProvider(
                    ru.stasoft.mynotes.ui.LocalButtonStyle provides vm.buttonStyle,
                    ru.stasoft.mynotes.ui.LocalAnimations provides vm.animationsEnabled,
                    ru.stasoft.mynotes.ui.LocalRowDensity provides vm.rowDensity,
                    ru.stasoft.mynotes.ui.LocalCheckSpacing provides vm.checkSpacing,
                    ru.stasoft.mynotes.ui.LocalIconStyle provides vm.effectiveIconStyle,
                ) {
                    if (vm.animationsEnabled) {
                        AppRoot(vm)
                    } else {
                        androidx.compose.runtime.CompositionLocalProvider(
                            androidx.compose.foundation.LocalIndication provides NoIndication,
                        ) { AppRoot(vm) }
                    }
                }
            }
        }
        handleIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        val id = intent?.getLongExtra(ReminderNotifier.EXTRA_OPEN_NOTE_ID, -1L) ?: -1L
        if (id > 0) vm.openById(id)
    }

    override fun onStop() {
        super.onStop()
        vm.onBackground()
    }

    override fun onStart() {
        super.onStart()
        vm.onForeground()
    }
}

/** Индикатор нажатия без «волны»: рисует содержимое и больше ничего. Нужен, когда анимация выключена. */
private object NoIndication : androidx.compose.foundation.IndicationNodeFactory {
    override fun create(interactionSource: androidx.compose.foundation.interaction.InteractionSource): androidx.compose.ui.node.DelegatableNode =
        object : androidx.compose.ui.Modifier.Node(), androidx.compose.ui.node.DrawModifierNode {
            override fun androidx.compose.ui.graphics.drawscope.ContentDrawScope.draw() {
                drawContent()
            }
        }

    override fun equals(other: Any?): Boolean = other === this

    override fun hashCode(): Int = System.identityHashCode(this)
}

@Composable
private fun MyNotesTheme(mode: Int, content: @Composable () -> Unit) {
    val dark = when (mode) {
        1 -> false
        2 -> true
        else -> isSystemInDarkTheme()
    }
    val ctx = LocalContext.current
    val view = androidx.compose.ui.platform.LocalView.current
    SideEffect {
        val window = (view.context as? android.app.Activity)?.window
        if (window != null) {
            val bars = WindowCompat.getInsetsController(window, view)
            bars.isAppearanceLightStatusBars = !dark
            bars.isAppearanceLightNavigationBars = !dark
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                window.isNavigationBarContrastEnforced = false
            }
            window.navigationBarColor = if (Build.VERSION.SDK_INT >= 35) {
                android.graphics.Color.TRANSPARENT
            } else if (dark) {
                android.graphics.Color.rgb(16, 18, 24)
            } else {
                android.graphics.Color.rgb(247, 247, 251)
            }
        }
    }
    val scheme = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
    } else {
        if (dark) darkColorScheme() else lightColorScheme()
    }
    MaterialTheme(colorScheme = scheme, content = content)
}
