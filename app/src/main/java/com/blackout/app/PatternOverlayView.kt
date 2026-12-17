package com.blackout.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.view.MotionEvent
import android.view.View
import kotlin.math.min

class PatternOverlayView(context:Context, private val onPattern:(String)->Unit):View(context) {
    private val points=mutableListOf<Int>()
    private val paint=Paint(Paint.ANTI_ALIAS_FLAG)
    private var errorUntil=0L
    init { setBackgroundColor(0xFF000000.toInt()); isFocusable=true; isFocusableInTouchMode=true }
    fun showError() { errorUntil=System.currentTimeMillis()+1800; invalidate() }
    override fun onDraw(c:Canvas) {
        super.onDraw(c)
        val side=min(width,height)*0.78f
        val left=(width-side)/2f; val top=(height-side)/2f
        val cell=side/3f
        paint.color=0xFF9B8CFF.toInt(); paint.strokeWidth=7f; paint.style=Paint.Style.STROKE
        for(i in 0 until points.size-1) {
            val a=points[i]; val b=points[i+1]
            c.drawLine(left+(a%3+0.5f)*cell,top+(a/3+0.5f)*cell,left+(b%3+0.5f)*cell,top+(b/3+0.5f)*cell,paint)
        }
        for(i in 0..8) {
            val x=left+(i%3+0.5f)*cell; val y=top+(i/3+0.5f)*cell
            paint.style=Paint.Style.FILL
            paint.color=if(points.contains(i)) 0xFFB9AEFF.toInt() else 0xFF555555.toInt()
            c.drawCircle(x,y,cell*0.105f,paint)
        }
        paint.color=0xFFFFFFFF.toInt(); paint.textAlign=Paint.Align.CENTER; paint.textSize=42f; paint.style=Paint.Style.FILL
        c.drawText("BLACKOUT",width/2f,top-cell*0.55f,paint)
        paint.textSize=30f
        c.drawText(if(System.currentTimeMillis()<errorUntil) "Incorrect pattern" else "Draw your unlock pattern",width/2f,top+side+cell*0.55f,paint)
    }
    override fun onTouchEvent(e:MotionEvent):Boolean {
        val side=min(width,height)*0.78f; val left=(width-side)/2f; val top=(height-side)/2f; val cell=side/3f
        when(e.action) {
            MotionEvent.ACTION_DOWN -> { points.clear(); add(e.x,e.y,left,top,cell); invalidate(); return true }
            MotionEvent.ACTION_MOVE -> { add(e.x,e.y,left,top,cell); invalidate(); return true }
            MotionEvent.ACTION_UP -> {
                add(e.x,e.y,left,top,cell)
                if(points.size>=4) onPattern(points.joinToString("-"))
                points.clear(); invalidate(); return true
            }
        }
        return true
    }
    private fun add(x:Float,y:Float,left:Float,top:Float,cell:Float) {
        val col=((x-left)/cell).toInt(); val row=((y-top)/cell).toInt()
        if(col in 0..2 && row in 0..2) {
            val i=row*3+col
            if(!points.contains(i)) points.add(i)
        }
    }
}
