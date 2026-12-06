package io.onehome.launcher
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
class MainActivity : ComponentActivity() {
    private val appRepository by lazy { AppRepository(this) }
    private val widgetRepository by lazy { WidgetHostRepository(this) }
    private val widgetIds = mutableStateListOf<Int>()
    private lateinit var widgetFlowLauncher: androidx.activity.result.ActivityResultLauncher<Intent>
    private var pendingWidgetId: Int? = null
    private var widgetFlowStage = 0
    private val refreshVersion = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingWidgetId = savedInstanceState?.getInt("pending_widget_id")?.takeIf { it > 0 }
        widgetFlowStage = savedInstanceState?.getInt("widget_flow_stage") ?: 0
        widgetFlowLauncher = registerForActivityResult(
            androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
        ) { result -> handleWidgetFlowResult(result.resultCode, result.data) }
        widgetIds.addAll(widgetRepository.ids())
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        configureSystemBars()
        setContent {
            HomeScreen(
                appRepository,
                ::launchApp,
                widgetRepository.host,
                widgetIds,
                ::addWidget,
                ::removeWidget,
                refreshVersion.intValue
            )
        }
        window.decorView.post { hideSystemBars() }
    }

    override fun onResume() {
        super.onResume()
        refreshVersion.intValue += 1
    }

    override fun onSaveInstanceState(outState: Bundle) {
        pendingWidgetId?.let { outState.putInt("pending_widget_id", it) }
        outState.putInt("widget_flow_stage", widgetFlowStage)
        super.onSaveInstanceState(outState)
    }

    override fun onStart() {
        super.onStart()
        widgetRepository.startListening()
    }

    override fun onStop() {
        widgetRepository.stopListening()
        super.onStop()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    @Suppress("DEPRECATION")
    private fun configureSystemBars() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            window.setDecorFitsSystemWindows(false)
        } else {
            window.decorView.systemUiVisibility = immersiveSystemUiFlags()
        }
    }

    @Suppress("DEPRECATION")
    private fun hideSystemBars() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            window.decorView.windowInsetsController?.let { controller ->
                controller.systemBarsBehavior =
                    android.view.WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(android.view.WindowInsets.Type.systemBars())
            }
        } else {
            window.decorView.systemUiVisibility = immersiveSystemUiFlags()
        }
    }

    @Suppress("DEPRECATION")
    private fun immersiveSystemUiFlags(): Int =
        android.view.View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
            android.view.View.SYSTEM_UI_FLAG_FULLSCREEN or
            android.view.View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
            android.view.View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
            android.view.View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
            android.view.View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION

    private fun addWidget() {
        val id = widgetRepository.allocateId()
        pendingWidgetId = id
        widgetFlowStage = 0
        try {
            widgetFlowLauncher.launch(
                Intent(android.appwidget.AppWidgetManager.ACTION_APPWIDGET_PICK)
                    .putExtra(android.appwidget.AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            )
        } catch (_: android.content.ActivityNotFoundException) {
            widgetRepository.deleteId(id)
            pendingWidgetId = null
            Toast.makeText(this, "No widget picker is available on this device", Toast.LENGTH_SHORT).show()
        }
    }

    private fun handleWidgetFlowResult(resultCode: Int, data: Intent?) {
        val id = pendingWidgetId ?: return
        val returnedId = data?.getIntExtra(android.appwidget.AppWidgetManager.EXTRA_APPWIDGET_ID, id) ?: id
        android.util.Log.d("OneHomeWidgetFlow", "result=$resultCode stage=$widgetFlowStage pending=$id returned=$returnedId data=${data != null}")
        if (resultCode != RESULT_OK) {
            widgetRepository.deleteId(id)
            pendingWidgetId = null
            return
        }

        when (widgetFlowStage) {
            0 -> {
                pendingWidgetId = returnedId
                val info = widgetRepository.info(returnedId)
                android.util.Log.d("OneHomeWidgetFlow", "picker provider=${info?.provider} configure=${info?.configure}")
                if (info == null) {
                    cancelPendingWidget()
                    return
                }
                if (widgetRepository.bindIfAllowed(returnedId, info.provider)) {
                    configureOrFinishWidget(returnedId, info)
                } else {
                    widgetFlowStage = 1
                    widgetFlowLauncher.launch(
                        Intent(android.appwidget.AppWidgetManager.ACTION_APPWIDGET_BIND)
                            .putExtra(android.appwidget.AppWidgetManager.EXTRA_APPWIDGET_ID, returnedId)
                            .putExtra(android.appwidget.AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
                    )
                }
            }
            1 -> {
                val info = widgetRepository.info(returnedId)
                android.util.Log.d("OneHomeWidgetFlow", "bind result provider=${info?.provider} configure=${info?.configure}")
                if (info == null) cancelPendingWidget() else configureOrFinishWidget(returnedId, info)
            }
            else -> finishPendingWidget(returnedId)
        }
    }

    private fun configureOrFinishWidget(id: Int, info: android.appwidget.AppWidgetProviderInfo) {
        val configure = info.configure
        if (configure == null) {
            finishPendingWidget(id)
        } else {
            widgetFlowStage = 2
            widgetFlowLauncher.launch(
                Intent(android.appwidget.AppWidgetManager.ACTION_APPWIDGET_CONFIGURE)
                    .setComponent(configure)
                    .putExtra(android.appwidget.AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            )
        }
    }

    private fun finishPendingWidget(id: Int) {
        pendingWidgetId = null
        widgetIds.clear()
        widgetIds.addAll(widgetRepository.ids())
    }

    private fun cancelPendingWidget() {
        pendingWidgetId?.let(widgetRepository::deleteId)
        pendingWidgetId = null
    }

    private fun removeWidget(id: Int) {
        widgetRepository.deleteId(id)
        widgetIds.remove(id)
    }

    private fun launchApp(app: LauncherApp) = appRepository.launch(app)

}
