package io.onehome.launcher

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.widget.*
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController

class MainActivity : Activity() {
    private fun dp(n:Int) = (n * resources.displayMetrics.density).toInt()
    private fun glass() = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(0x66ffffff,0x22ffffff)).apply {
        cornerRadius = dp(26).toFloat(); setStroke(dp(1),0x55ffffff)
    }
    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        showHome()
    }
    private fun showHome() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24),dp(32),dp(24),dp(24))
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,intArrayOf(0xff263c54.toInt(),0xff51445f.toInt(),0xff18252d.toInt()))
        }
        val clock = TextClock(this).apply { format12Hour="h:mm"; format24Hour="HH:mm"; textSize=64f; setTextColor(Color.WHITE); gravity=Gravity.CENTER }
        val date = TextClock(this).apply { format12Hour="EEEE, MMMM d"; format24Hour=format12Hour; textSize=18f; setTextColor(Color.WHITE); gravity=Gravity.CENTER }
        val header=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; background=glass(); setPadding(dp(12),dp(16),dp(12),dp(16)); addView(clock); addView(date) }
        root.addView(header)
        val title=TextView(this).apply { text="Applications"; textSize=22f; setTextColor(Color.WHITE); setPadding(0,dp(20),0,dp(12)) }
        root.addView(title)
        val scroll=ScrollView(this)
        val grid=GridLayout(this).apply { columnCount=if(resources.configuration.orientation==2) 6 else 3 }
        val query=Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps=packageManager.queryIntentActivities(query,0).filter { it.activityInfo.packageName != packageName }.sortedBy { it.loadLabel(packageManager).toString().lowercase() }
        for(app in apps) {
            val tile=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; gravity=Gravity.CENTER; background=glass(); setPadding(dp(8),dp(12),dp(8),dp(12)); isClickable=true; isFocusable=true }
            val icon=ImageView(this).apply { setImageDrawable(app.loadIcon(packageManager)) }
            tile.addView(icon,LinearLayout.LayoutParams(dp(48),dp(48)))
            tile.addView(TextView(this).apply { text=app.loadLabel(packageManager); textSize=12f; gravity=Gravity.CENTER; setTextColor(Color.WHITE); maxLines=2 })
            tile.setOnClickListener {
                try { startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setClassName(app.activityInfo.packageName,app.activityInfo.name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                catch(e:Exception) { Toast.makeText(this,"Unable to open app",Toast.LENGTH_SHORT).show() }
            }
            val params=GridLayout.LayoutParams().apply { width=0; height=dp(106); columnSpec=GridLayout.spec(GridLayout.UNDEFINED,1f); setMargins(dp(4),dp(4),dp(4),dp(4)) }
            grid.addView(tile,params)
        }
        scroll.addView(grid); root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        setContentView(root)
    }
}
