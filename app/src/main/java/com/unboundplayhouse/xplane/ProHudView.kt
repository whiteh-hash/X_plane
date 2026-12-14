package com.unboundplayhouse.xplane

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.view.MotionEvent
import android.view.View
import kotlin.math.min

class ProHudView(context: Context, private val flight: FlightState) : View(context) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val cyan = Color.rgb(57, 220, 232)
    private val amber = Color.rgb(255, 177, 55)
    private val panel = Color.argb(210, 5, 17, 31)
    private val line = Color.argb(180, 78, 150, 177)

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        postInvalidateDelayed(33)
        val s = min(width / 960f, height / 540f)
        val save = canvas.save()
        canvas.scale(s, s)
        val w = width / s; val h = height / s
        drawPanel(canvas, 18f, 16f, 358f, 98f)
        text(canvas, "XPLANE  /  HAITI AIRSPACE", 34f, 39f, 13f, cyan, true)
        text(canvas, "IAS     " + flight.indicatedAirspeed.toInt() + " kt       ALT   " + flight.altitudeFeet.toInt() + " ft", 34f, 64f, 17f, Color.WHITE, true)
        text(canvas, "HDG   " + flight.headingDegrees.toInt() + "°      VS   " + flight.verticalSpeed.toInt() + " ft/min", 34f, 86f, 13f, Color.LTGRAY)
        text(canvas, flight.phase, 374f, 39f, 12f, amber, true)
        drawPanel(canvas, w-258f, 16f, w-18f, 220f)
        text(canvas, "NAV DISPLAY  /  HAITI", w-242f, 40f, 13f, cyan, true)
        text(canvas, "MTPP  →  MTCH", w-242f, 51f, 9f, amber, true)
        drawHaitiMap(canvas, w-242f, 55f, 205f, 130f)
        text(canvas, "PAP  →  CAP-HAÏTIEN  " + (flight.distanceMeters/130000f*100f).toInt().coerceIn(0,100) + "%", w-242f, 202f, 10f, Color.LTGRAY)
        drawButton(canvas,w-112f,184f,88f,25f,if(flight.cameraMode==0) "CAM: EXT" else "CAM: COCKPIT")
        drawPanel(canvas, w/2-92f, 18f, w/2+92f, 78f)
        text(canvas, "ATTITUDE  /  FLIGHT DIRECTOR", w/2-78f, 38f, 10f, cyan, true)
        drawHorizon(canvas, w/2, 59f)
        drawTape(canvas, w/2-286f, h/2-78f, "IAS", flight.indicatedAirspeed.toInt(), "KT")
        drawTape(canvas, w/2+224f, h/2-78f, "ALT", flight.altitudeFeet.toInt(), "FT")
        drawHeadingRibbon(canvas, w/2, 118f, flight.headingDegrees.toInt())
        drawPanel(canvas, 18f, h-112f, 402f, h-18f)
        text(canvas, "FLIGHT CONTROLS", 32f, h-88f, 12f, cyan, true)
        text(canvas, "HOLD TO CONTROL", 32f, h-79f, 8f, Color.LTGRAY)
        drawButton(canvas, 32f, h-73f, 82f, 48f, "PITCH DN")
        drawButton(canvas, 122f, h-73f, 82f, 48f, "PITCH UP")
        drawButton(canvas, 212f, h-73f, 82f, 48f, "BANK L")
        drawButton(canvas, 302f, h-73f, 82f, 48f, "BANK R")
        drawPanel(canvas, w-278f, h-112f, w-18f, h-18f)
        text(canvas, "THROTTLE  /  " + (flight.throttle*100).toInt() + "%", w-260f, h-88f, 12f, cyan, true)
        p.color = Color.DKGRAY; canvas.drawRoundRect(w-260f,h-72f,w-36f,h-61f,6f,6f,p)
        p.color = amber; canvas.drawRoundRect(w-260f,h-72f,w-260f+224f*flight.throttle,h-61f,6f,6f,p)
        drawButton(canvas,w-260f,h-52f,65f,28f,"FLAPS " + flight.flapSetting)
        drawButton(canvas,w-188f,h-52f,65f,28f,if(flight.gearDown) "GEAR DN" else "GEAR UP")
        drawButton(canvas,w-116f,h-52f,98f,28f,if(flight.paused) "RESUME" else "PAUSE")
        text(canvas, "ENGINE POWER", w-255f, 34f, 9f, amber, true)
        text(canvas, "THRUST  " + flight.enginePercent + "%     FLAPS  " + flight.flapSetting, w-255f, 49f, 9f, Color.WHITE)
        if (flight.stallWarning) text(canvas, "STALL  /  INCREASE SPEED", w-255f, 64f, 9f, Color.RED, true)
        if (flight.overspeedWarning) text(canvas, "OVERSPEED", w-255f, 76f, 9f, Color.RED, true)
        if (flight.crash || flight.missionComplete) {
            drawPanel(canvas,w/2-180f,h/2-54f,w/2+180f,h/2+54f)
            text(canvas,if(flight.crash) "FLIGHT INCIDENT" else "MISSION COMPLETE",w/2-145f,h/2-8f,22f,if(flight.crash) Color.RED else cyan,true)
            text(canvas,"LANDING SCORE  " + flight.landingScore + " / 100",w/2-95f,h/2+25f,13f,Color.WHITE,true)
        }
        canvas.restoreToCount(save)
    }

    private fun drawPanel(c: Canvas,l:Float,t:Float,r:Float,b:Float) {
        p.color=panel; p.style=Paint.Style.FILL; c.drawRoundRect(l,t,r,b,12f,12f,p)
        p.color=line; p.style=Paint.Style.STROKE; p.strokeWidth=1.2f; c.drawRoundRect(l,t,r,b,12f,12f,p); p.style=Paint.Style.FILL
    }
    private fun text(c:Canvas,str:String,x:Float,y:Float,size:Float,color:Int,bold:Boolean=false) {
        p.color=color; p.textSize=size; p.typeface=if(bold) android.graphics.Typeface.create("sans-serif-condensed",1) else android.graphics.Typeface.create("sans-serif",0)
        c.drawText(str,x,y,p)
    }
    private fun drawButton(c:Canvas,x:Float,y:Float,w:Float,h:Float,label:String) {
        p.color=Color.argb(225,18,39,57); c.drawRoundRect(x,y,x+w,y+h,7f,7f,p)
        p.color=amber; p.style=Paint.Style.STROKE; p.strokeWidth=1f; c.drawRoundRect(x,y,x+w,y+h,7f,7f,p); p.style=Paint.Style.FILL
        p.color=Color.WHITE; p.textSize=10f; p.typeface=android.graphics.Typeface.DEFAULT_BOLD
        c.drawText(label,x+8f,y+h/2+4f,p)
    }
    private fun drawTape(c:Canvas,x:Float,y:Float,label:String,value:Int,unit:String) {
        drawPanel(c,x,y,x+62f,y+158f)
        text(c,label,x+12f,y+19f,10f,cyan,true)
        p.color=Color.WHITE; p.strokeWidth=1f
        for(i in -3..3) {
            val yy=y+42f+i*15f
            c.drawLine(x+42f,yy,x+55f,yy,p)
        }
        p.color=amber; c.drawRect(x+4f,y+78f,x+58f,y+102f,p)
        p.color=Color.rgb(7,20,32); c.drawRect(x+6f,y+80f,x+56f,y+100f,p)
        text(c,value.toString(),x+9f,y+95f,13f,Color.WHITE,true)
        text(c,unit,x+15f,y+137f,9f,Color.LTGRAY)
    }
    private fun drawHeadingRibbon(c:Canvas,cx:Float,y:Float,heading:Int) {
        drawPanel(c,cx-116f,y,cx+116f,y+29f)
        val marks=listOf(-2,-1,0,1,2)
        marks.forEach { offset ->
            val deg=(heading+offset*10+360)%360
            val label=when(deg/10){0->"N";9->"E";18->"S";27->"W";else->deg.toString()}
            text(c,label,cx+offset*42f-5f,y+19f,10f,if(offset==0) amber else Color.WHITE,true)
        }
        p.color=amber; c.drawCircle(cx,y+3f,3f,p)
    }
    private fun drawHorizon(c:Canvas,cx:Float,cy:Float) {
        p.color=Color.WHITE; p.style=Paint.Style.STROKE; p.strokeWidth=1.4f
        c.drawCircle(cx,cy,13f,p); c.drawLine(cx-24f,cy,cx-8f,cy,p); c.drawLine(cx+8f,cy,cx+24f,cy,p)
        p.color=amber; c.drawLine(cx-7f,cy,cx+7f,cy,p); p.style=Paint.Style.FILL
    }
    private fun drawHaitiMap(c:Canvas,x:Float,y:Float,w:Float,h:Float) {
        val path=Path().apply {
            moveTo(x+w*.03f,y+h*.52f); lineTo(x+w*.14f,y+h*.38f); lineTo(x+w*.29f,y+h*.31f)
            lineTo(x+w*.44f,y+h*.21f); lineTo(x+w*.66f,y+h*.18f); lineTo(x+w*.84f,y+h*.27f)
            lineTo(x+w*.97f,y+h*.43f); lineTo(x+w*.89f,y+h*.55f); lineTo(x+w*.77f,y+h*.57f)
            lineTo(x+w*.65f,y+h*.67f); lineTo(x+w*.49f,y+h*.62f); lineTo(x+w*.38f,y+h*.77f)
            lineTo(x+w*.27f,y+h*.94f); lineTo(x+w*.16f,y+h*.84f); lineTo(x+w*.20f,y+h*.68f)
            lineTo(x+w*.11f,y+h*.62f); close()
        }
        p.color=Color.argb(45,40,220,142); c.drawPath(path,p)
        p.color=Color.rgb(39,220,139); p.style=Paint.Style.STROKE; p.strokeWidth=2f; c.drawPath(path,p); p.style=Paint.Style.FILL
        val places = listOf(Triple("PAP",.59f,.62f),Triple("CAP",.84f,.30f),Triple("GNA",.43f,.38f),Triple("JAK",.68f,.70f),Triple("CYA",.22f,.82f))
        places.forEach { item ->
            val px=x+w*item.second; val py=y+h*item.third
            p.color=amber; c.drawCircle(px,py,3f,p); text(c,item.first,px+4f,py-4f,8f,Color.WHITE,true)
        }
        p.color=amber; p.style=Paint.Style.STROKE; p.strokeWidth=1.5f
        c.drawLine(x+w*.59f,y+h*.62f,x+w*.84f,y+h*.30f,p)
        p.style=Paint.Style.FILL
        val progress=(flight.distanceMeters/130000f).coerceIn(0f,1f)
        val aircraftX=x+w*(.59f+(.84f-.59f)*progress)
        val aircraftY=y+h*(.62f+(.30f-.62f)*progress)
        p.color=Color.WHITE; c.drawCircle(aircraftX,aircraftY,4f,p)
        p.color=cyan; c.drawCircle(aircraftX,aircraftY,6f,p)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val scale = min(width / 960f, height / 540f)
        val x = event.x / scale
        val y = event.y / scale
        val w = width / scale
        val h = height / scale
        if (event.action == MotionEvent.ACTION_DOWN) {
            if (y in 175f..218f && x > w-125f) {\n                flight.cameraMode = (flight.cameraMode+1)%2\n            } else if (y > h-58f && x > w-278f) {
                when {
                    x > w-140f -> flight.paused = !flight.paused
                    x > w-205f -> flight.gearDown = !flight.gearDown
                    else -> flight.flapSetting = (flight.flapSetting+1)%4
                }
            } else if (y > h-82f && x > w-278f) {
                flight.throttle = ((x-(w-260f))/224f).coerceIn(0f,1f)
            } else if (y > h-115f && x < 402f) {
                when {
                    x < 112f -> flight.pitch = -0.12f
                    x < 202f -> flight.pitch = 0.12f
                    x < 292f -> flight.roll = -0.18f
                    else -> flight.roll = 0.18f
                }
            }
            invalidate()
            return true
        }
        if (event.action == MotionEvent.ACTION_MOVE) {
            if (y > h-82f && x > w-278f && y < h-55f) {
                flight.throttle = ((x-(w-260f))/224f).coerceIn(0f,1f)
            } else if (y > h-115f && x < 402f) {
                when {
                    x < 112f -> flight.pitch = -0.12f
                    x < 202f -> flight.pitch = 0.12f
                    x < 292f -> flight.roll = -0.18f
                    else -> flight.roll = 0.18f
                }
            }
            invalidate()
            return true
        }
        if (event.action == MotionEvent.ACTION_UP || event.action == MotionEvent.ACTION_CANCEL) {
            flight.pitch = 0f
            flight.roll = 0f
            invalidate()
            return true
        }
        return true
    }
}
