package com.blackout.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.view.MotionEvent
import android.view.View
import kotlin.math.min

class SetupPatternPad(context: Context, private val onDone:(String)->Unit) : View(context) {
    private val points = mutableListOf<Int>()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var active = false
    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        val cell = min(width,height)/3f
        for (i in 0..8) {
            val x=(i%3+0.5f)*cell; val y=(i/3+0.5f)*cell
            paint.color=if(points.contains(i)) 0xFF9B8CFF.toInt() else 0xFF555555.toInt()
            paint.style=Paint.Style.FILL
            c.drawCircle(x,y,cell*0.11f,paint)
        }
        paint.color=0xFF9B8CFF.toInt(); paint.strokeWidth=8f; paint.style=Paint.Style.STROKE
        for (i in 0 until points.size-1) {
            val a=points[i]; val b=points[i+1]
            c.drawLine((a%3+0.5f)*cell,(a/3+0.5f)*cell,(b%3+0.5f)*cell,(b/3+0.5f)*cell,paint)
        }
    }
    override fun onTouchEvent(e:MotionEvent):Boolean {
        val cell=min(width,height)/3f
        when(e.action) {
            MotionEvent.ACTION_DOWN -> { points.clear(); active=true; add(e.x,e.y,cell); invalidate(); return true }
            MotionEvent.ACTION_MOVE -> { if(active) { add(e.x,e.y,cell); invalidate() }; return true }
            MotionEvent.ACTION_UP -> {
                if(active) {
                    active=false
                    if(points.size>=4) onDone(points.joinToString("-"))
                    points.clear(); invalidate()
                }
                return true
            }
        }
        return true
    }
    private fun add(x:Float,y:Float,cell:Float) {
        val col=(x/cell).toInt().coerceIn(0,2); val row=(y/cell).toInt().coerceIn(0,2)
        val i=row*3+col
        if(!points.contains(i)) points.add(i)
    }
}
