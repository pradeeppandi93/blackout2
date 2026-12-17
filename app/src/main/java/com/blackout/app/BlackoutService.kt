package com.blackout.app

import android.app.*
import android.content.*
import android.graphics.PixelFormat
import android.os.*
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import android.view.*
import android.widget.FrameLayout
import androidx.core.app.NotificationCompat

class BlackoutService : Service() {
    companion object {
        const val ACTION_START="com.blackout.app.START"
        const val CHANNEL="blackout_service"
        const val NOTIFICATION_ID=4102
    }
    private lateinit var prefs: android.content.SharedPreferences
    private val handler=Handler(Looper.getMainLooper())
    private var overlay: View?=null
    private var overlayAdded=false
    private var callActive=false
    private var unlockedAt=0L
    private var telephony:TelephonyManager?=null
    private var callCallback:TelephonyCallback?=null

    override fun onCreate() {
        super.onCreate()
        prefs=getSharedPreferences(Store.PREF, MODE_PRIVATE)
        createChannel()
        startForeground(NOTIFICATION_ID, notification())
        unlockedAt=SystemClock.elapsedRealtime()
        registerCallState()
        handler.post(tick)
    }
    override fun onStartCommand(intent:Intent?, flags:Int, startId:Int):Int {
        if(intent?.action==ACTION_START) {
            prefs.edit().putBoolean("paused",false).apply()
            if(prefs.getString("pattern_hash",null)==null) { stopSelf(); return START_NOT_STICKY }
            unlockedAt=SystemClock.elapsedRealtime()
            handler.removeCallbacks(tick); handler.post(tick)
        }
        return START_STICKY
    }
    private val tick=object:Runnable {
        override fun run() {
            if(!prefs.getBoolean("paused",false) && !callActive && !overlayAdded) {
                val timeout=prefs.getInt("idle_seconds",15).coerceAtLeast(1)*1000L
                if(SystemClock.elapsedRealtime()-unlockedAt>=timeout) showOverlay()
            }
            handler.postDelayed(this,500)
        }
    }
    private fun registerCallState() {
        telephony=getSystemService(TELEPHONY_SERVICE) as TelephonyManager
        if(Build.VERSION.SDK_INT>=31) {
            val cb=object:TelephonyCallback(), TelephonyCallback.CallStateListener {
                override fun onCallStateChanged(state:Int) { handleCallState(state) }
            }
            callCallback=cb
            try { telephony?.registerTelephonyCallback(mainExecutor,cb) } catch (_:SecurityException) {}
        } else {
            @Suppress("DEPRECATION")
            val listener=object:android.telephony.PhoneStateListener() {
                @Deprecated("Deprecated in Android")
                override fun onCallStateChanged(state:Int, number:String?) { handleCallState(state) }
            }
            @Suppress("DEPRECATION")
            try { telephony?.listen(listener,android.telephony.PhoneStateListener.LISTEN_CALL_STATE) } catch (_:SecurityException) {}
        }
    }
    private fun handleCallState(state:Int) {
        val was=callActive
        callActive=state!=TelephonyManager.CALL_STATE_IDLE
        if(callActive) removeOverlay()
        else if(was) {
            // User explicitly requested immediate blackout after a call, without another idle delay.
            showOverlay()
        }
    }
    private fun showOverlay() {
        if(overlayAdded || callActive || prefs.getBoolean("paused",false)) return
        if(!android.provider.Settings.canDrawOverlays(this)) return
        val view=PatternOverlayView(this) { value ->
            if(Store.hash(value)==prefs.getString("pattern_hash","")) {
                removeOverlay()
                unlockedAt=SystemClock.elapsedRealtime()
            } else {
                (overlay as? PatternOverlayView)?.showError()
            }
        }
        val type=if(Build.VERSION.SDK_INT>=26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE
        val flags=WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            WindowManager.LayoutParams.FLAG_FULLSCREEN or
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        val lp=WindowManager.LayoutParams(WindowManager.LayoutParams.MATCH_PARENT,WindowManager.LayoutParams.MATCH_PARENT,type,flags,PixelFormat.TRANSLUCENT)
        lp.gravity=Gravity.TOP or Gravity.START
        try {
            (getSystemService(WINDOW_SERVICE) as WindowManager).addView(view,lp)
            overlay=view; overlayAdded=true
        } catch (_:Exception) {}
    }
    private fun removeOverlay() {
        if(!overlayAdded) return
        try { (getSystemService(WINDOW_SERVICE) as WindowManager).removeView(overlay) } catch (_:Exception) {}
        overlay=null; overlayAdded=false
    }
    override fun onDestroy() {
        handler.removeCallbacks(tick); removeOverlay()
        if(Build.VERSION.SDK_INT>=31) {
            try { callCallback?.let { telephony?.unregisterTelephonyCallback(it) } } catch (_:Exception) {}
        }
        super.onDestroy()
    }
    override fun onBind(intent:Intent?):IBinder?=null
    private fun createChannel() {
        if(Build.VERSION.SDK_INT>=26) {
            val ch=NotificationChannel(CHANNEL,"Blackout protection",NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
        }
    }
    private fun notification()=NotificationCompat.Builder(this,CHANNEL)
        .setSmallIcon(android.R.drawable.ic_lock_lock).setContentTitle("Blackout is active")
        .setContentText("Monitoring inactivity and call state").setOngoing(true)
        .setPriority(NotificationCompat.PRIORITY_LOW).build()
}
