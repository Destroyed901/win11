package com.novadesk.app

import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.compose.viewModel

class MainActivity : FragmentActivity() {

    private var activeViewModel: NovaDesktopViewModel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureImmersiveDesktopMode()

        setContent {
            val vm: NovaDesktopViewModel = viewModel()
            activeViewModel = vm
            NovaDesktopRoot(viewModel = vm)
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) configureImmersiveDesktopMode()
    }

    private fun configureImmersiveDesktopMode() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.statusBars())
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val vm = activeViewModel
        if (vm != null) {
            if (event.action == KeyEvent.ACTION_UP &&
                (event.keyCode == KeyEvent.KEYCODE_ALT_LEFT || event.keyCode == KeyEvent.KEYCODE_ALT_RIGHT)
            ) {
                if (vm.windowManager.showAltTabOverlay.value) {
                    vm.windowManager.commitAltTabSelection()
                    return true
                }
            }
            if (event.action == KeyEvent.ACTION_DOWN) {
                val ctrl = event.isCtrlPressed
                val alt = event.isAltPressed
                when {
                    event.keyCode == KeyEvent.KEYCODE_META_LEFT ||
                    event.keyCode == KeyEvent.KEYCODE_META_RIGHT ||
                    (ctrl && event.keyCode == KeyEvent.KEYCODE_ESCAPE) -> {
                        vm.toggleStartMenu()
                        return true
                    }
                    alt && event.keyCode == KeyEvent.KEYCODE_TAB -> {
                        vm.windowManager.cycleAltTab()
                        return true
                    }
                    ctrl && event.keyCode == KeyEvent.KEYCODE_W -> {
                        vm.closeFocusedWindow()
                        return true
                    }
                    ctrl && event.keyCode == KeyEvent.KEYCODE_L -> {
                        vm.lockDesktop()
                        return true
                    }
                    alt && event.keyCode == KeyEvent.KEYCODE_DPAD_LEFT -> {
                        vm.snapFocusedWindowLeft()
                        return true
                    }
                    alt && event.keyCode == KeyEvent.KEYCODE_DPAD_RIGHT -> {
                        vm.snapFocusedWindowRight()
                        return true
                    }
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }
}
