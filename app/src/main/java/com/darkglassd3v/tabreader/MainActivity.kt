package com.darkglassd3v.tabreader

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import androidx.core.content.IntentCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.darkglassd3v.tabreader.logic.KeyPresses
import com.darkglassd3v.tabreader.logic.PageTurn
import com.darkglassd3v.tabreader.logic.Press
import com.darkglassd3v.tabreader.logic.Step
import com.darkglassd3v.tabreader.logic.Turn
import com.darkglassd3v.tabreader.ui.TabReaderApp

class MainActivity : ComponentActivity() {

    /** Zip arrivato da «Apri con» o «Condividi», in attesa di essere importato. */
    val incomingZip = mutableStateOf<Uri?>(null)

    /** Chi gira pagina quando arriva un tasto del pedale o del volume: solo il visore aperto. */
    var onTurn: ((Turn, Press) -> Step)? = null
    private val keys = KeyPresses()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.i(TAG, "Tab Reader ${BuildConfig.VERSION_NAME}")
        enableEdgeToEdge()
        // Sul palco: schermo sempre acceso e luminosità al massimo finché l'app è aperta.
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.attributes = window.attributes.apply {
            screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_FULL
        }
        // alla ricreazione l'intent è lo stesso di prima: non va importato di nuovo
        if (savedInstanceState == null) handle(intent)
        setContent { TabReaderApp(this) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    private fun handle(intent: Intent?) {
        val uri = when (intent?.action) {
            Intent.ACTION_VIEW -> intent.data
            Intent.ACTION_SEND -> IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
            else -> null
        }
        if (uri != null) incomingZip.value = uri
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val handler = onTurn
        val turn = PageTurn.forKey(event.keyCode)
        if (handler != null && turn != null) {
            // pagina al rilascio del tasto; tenuto giù, o due pressioni a fine brano, cambia brano
            val press = when (event.action) {
                KeyEvent.ACTION_DOWN -> keys.down(turn, event.repeatCount, event.eventTime - event.downTime)
                KeyEvent.ACTION_UP -> keys.up(turn, event.eventTime, event.eventTime - event.downTime)
                else -> null
            }
            if (press != null) keys.stepped(turn, handler(turn, press), event.eventTime)
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    /** Nel visore le barre di sistema spariscono; si riaprono trascinando dal bordo. */
    fun setStageMode(on: Boolean) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        if (on) {
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    private companion object {
        const val TAG = "TabReader"
    }
}
