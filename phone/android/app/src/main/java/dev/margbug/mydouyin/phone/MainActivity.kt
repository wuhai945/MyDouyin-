package dev.margbug.mydouyin.phone

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.lifecycle.lifecycleScope
import dev.margbug.mydouyin.tv.ui.AppViewModel
import kotlinx.coroutines.launch

/**
 * The phone shell's only activity. It owns the same [AppViewModel] the TV shell uses: the Go core
 * starts in-process through [dev.margbug.mydouyin.tv.core.CoreBridge], and everything the UI shows
 * comes from the core's local HTTP API.
 */
class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Video is the whole app: never dim the screen while a page is open.
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent { PhoneApp(vm) }
        lifecycleScope.launch { vm.exitRequests.collect { finish() } }
    }

    override fun onStart() {
        super.onStart()
        vm.onStart()
    }

    override fun onStop() {
        // Release MediaCodec at once; background playback is not part of the phone port.
        vm.onStop()
        super.onStop()
    }

    @Deprecated("Deprecated in Java")
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        vm.trimMemory(level)
    }
}
