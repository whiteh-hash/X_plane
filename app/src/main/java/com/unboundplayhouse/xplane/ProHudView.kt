package com.unboundplayhouse.xplane

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.view.MotionEvent
import android.view.View
import kotlin.math.min

class ProHudView(context: Context, private val flight: FlightState, private val audio: FlightAudio? = null, private val onReturnToHangar: () -> Unit = {}) : View(context) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val cyan = Color.rgb(57, 220, 232)
    private val amber = Color.rgb(255, 177, 55)
    private val panel = Color.argb(210, 5, 17, 31)
    private val line = Color.argb(180, 78, 150, 177)

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        postInvalidateDelayed(33)
        if(flight.paused) audio?.pause() else { audio?.resume(); audio?.update(flight.throttle,flight.stallWarning,flight.overspeedWarning) }
        val s = min(width / 960f, height / 540f)
        val save = canvas.save()
        canvas.scale(s, s)
        val w = width / s; val h = height / s
        drawPanel(canvas, 18f, 16f, 358f, 98f)
        text(canvas, "XPLANE  /  HAITI AIRSPACE", 34f, 39f, 13f, cyan, true)
        text(canvas, "IAS     " + flight.indicatedAirspeed.toInt() + " kt       ALT   " + flight.altitudeFeet.toInt() + " ft", 34f, 64f, 17f, Color.WHITE, true)
        text(canvas, "GS " + flight.groundSpeedKnots.toInt() + " kt  HDG " + flight.headingDegrees.toInt() + "°  VS " + flight.verticalSpeed.toInt(), 34f, 84f, 11f, Color.LTGRAY)
        text(canvas, "FPS " + flight.renderFps + "   FRAME " + flight.frameTimeMs + " ms   HEAP " + flight.heapUsedMb + " MB", 34f, 96f, 9f, cyan)
        text(canvas, flight.phase, 374f, 39f, 12f, amber, true)
        text(canvas, flight.modelDiagnostics.take(105), 390f, 56f, 8f, if(flight.modelDiagnostics.contains("Exception") || flight.modelDiagnostics.contains("failed")) Color.RED else cyan)
        drawPanel(canvas, w-258f, 16f, w-18f, 260f)
        text(canvas, "NAV DISPLAY  /  HAITI", w-242f, 40f, 13f, cyan, true)
        text(canvas, flight.currentMission.departureAirportCode + "  →  " + flight.currentMission.arrivalAirportCode, w-242f, 51f, 9f, amber, true)
        drawHaitiMap(canvas, w-242f, 55f, 205f, 130f)
        text(canvas, flight.currentMission.departureName + "  →  " + flight.currentMission.arrivalName + "  " + (flight.routeProgress*100f).toInt() + "%", w-242f, 202f, 9f, Color.LTGRAY)
        text(canvas,"PORT-AU-PRINCE  •  CAP-HAÏTIEN",w-242f,235f,8f,Color.LTGRAY)
        text(canvas,"GONAÏVES  •  JACMEL  •  LES CAYES",w-242f,248f,8f,Color.LTGRAY)
        drawButton(canvas,w-112f,184f,88f,25f,if(flight.cameraMode==0) "CAM: EXT" else "CAM: COCKPIT")
        drawPanel(canvas, w/2-92f, 18f, w/2+92f, 78f)
        text(canvas, "ATTITUDE  /  FLIGHT DIRECTOR", w/2-78f, 38f, 10f, cyan, true)
        drawHorizon(canvas, w/2, 59f, flight.pitch, flight.roll)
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
        drawButton(canvas,w-188f,h-52f,65f,28f,if(flight.selectedAircraft==0) "GEAR FIXED" else if(flight.gearDown) "GEAR DN" else "GEAR UP")
        drawButton(canvas,w-116f,h-52f,98f,28f,if(flight.paused) "RESUME" else "PAUSE")
        text(canvas, "ENGINE POWER", w-255f, 34f, 9f, amber, true)
        text(canvas, "THRUST  " + flight.enginePercent + "%   WIND " + flight.windDirectionDegrees.toInt() + "°/" + flight.windSpeedKnots.toInt() + "kt", w-255f, 49f, 9f, Color.WHITE)
        if (flight.stallWarning) text(canvas, "STALL  /  INCREASE SPEED", w-255f, 64f, 9f, Color.RED, true)
        if (flight.overspeedWarning) text(canvas, "OVERSPEED", w-255f, 76f, 9f, Color.RED, true)
        if (flight.crash || flight.missionComplete) {
            drawPanel(canvas,w/2-180f,h/2-54f,w/2+180f,h/2+54f)
            text(canvas,if(flight.crash) "FLIGHT INCIDENT" else "MISSION COMPLETE",w/2-145f,h/2-8f,22f,if(flight.crash) Color.RED else cyan,true)
            text(canvas,"LANDING SCORE  " + flight.landingScore + " / 100",w/2-95f,h/2+25f,13f,Color.WHITE,true)
            text(canvas,"TAP LEFT: HANGAR   •   TAP RIGHT: REPLAY",w/2-148f,h/2+43f,10f,amber,true)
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
    private fun drawHorizon(c:Canvas,cx:Float,cy:Float,pitch:Float,roll:Float) {
        val save=c.save()
        c.rotate(Math.toDegrees(roll.toDouble()).toFloat(),cx,cy)
        val horizonY=cy+(pitch*28f).coerceIn(-24f,24f)
        p.color=Color.WHITE; p.style=Paint.Style.STROKE; p.strokeWidth=1.2f
        c.drawLine(cx-37f,horizonY,cx-9f,horizonY,p)
        c.drawLine(cx+9f,horizonY,cx+37f,horizonY,p)
        c.drawLine(cx-24f,horizonY-8f,cx-15f,horizonY-8f,p)
        c.drawLine(cx+15f,horizonY-8f,cx+24f,horizonY-8f,p)
        p.color=amber; p.strokeWidth=2f
        c.drawCircle(cx,cy,3f,p); c.drawLine(cx-8f,cy,cx+8f,cy,p)
        c.restoreToCount(save)
        p.style=Paint.Style.FILL
    }
    private fun drawHaitiMap(c: Canvas, x: Float, y: Float, w: Float, h: Float) {
        val mapLeft=x+12f
        val mapWidth=w-24f
        val path=Path()
        val outline=HaitiMapData.mainland
        for(i in outline.indices step 2) {
            val px=mapLeft+outline[i]*mapWidth
            val py=y+outline[i+1]*h
            if(i==0) path.moveTo(px,py) else path.lineTo(px,py)
        }
        path.close()
        p.color=Color.argb(52,40,220,142)
        c.drawPath(path,p)
        p.color=Color.rgb(39,220,139)
        p.style=Paint.Style.STROKE; p.strokeWidth=2f
        c.drawPath(path,p); p.style=Paint.Style.FILL

        val pap=HaitiMapData.places.first { it.code==flight.currentMission.departurePlaceCode }
        val cap=HaitiMapData.places.first { it.code==flight.currentMission.arrivalPlaceCode }
        val papX=HaitiMapData.projectX(pap.lon,mapLeft,mapWidth)
        val papY=HaitiMapData.projectY(pap.lat,y,h)
        val capX=HaitiMapData.projectX(cap.lon,mapLeft,mapWidth)
        val capY=HaitiMapData.projectY(cap.lat,y,h)
        p.color=amber; p.style=Paint.Style.STROKE; p.strokeWidth=1.5f
        c.drawLine(papX,papY,capX,capY,p)
        p.style=Paint.Style.FILL

        HaitiMapData.places.forEach { place ->
            val px=HaitiMapData.projectX(place.lon,mapLeft,mapWidth)
            val py=HaitiMapData.projectY(place.lat,y,h)
            p.color=amber; c.drawCircle(px,py,2.7f,p)
            val label=if(place.code=="PAP") "PAP" else if(place.code=="CAP") "CAP" else place.code
            text(c,label,px+4f,py-3f,7f,Color.WHITE,true)
        }
        val progress=flight.routeProgress
        val aircraftX=papX+(capX-papX)*progress
        val aircraftY=papY+(capY-papY)*progress
        p.color=Color.WHITE; c.drawCircle(aircraftX,aircraftY,3.8f,p)
        p.color=cyan; p.style=Paint.Style.STROKE; p.strokeWidth=1.2f
        c.drawCircle(aircraftX,aircraftY,6f,p); p.style=Paint.Style.FILL
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val scale = min(width / 960f, height / 540f)
        val x = event.x / scale
        val y = event.y / scale
        val w = width / scale
        val h = height / scale
        if (event.action == MotionEvent.ACTION_DOWN && (flight.crash || flight.missionComplete)) {
            if(x < w/2f) {
                flight.paused=true
                audio?.pause()
                onReturnToHangar()
            } else {
                flight.resetFlight()
                audio?.start()
            }
            invalidate()
            return true
        }
        if (event.action == MotionEvent.ACTION_DOWN) {
            if (y in 175f..218f && x > w-125f) {
                flight.cameraMode = (flight.cameraMode+1)%2
            } else if (y > h-58f && x > w-278f) {
                when {
                    x > w-140f -> flight.paused = !flight.paused
                    x > w-205f -> if(flight.selectedAircraft != 0) flight.gearDown = !flight.gearDown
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
