package com.unboundplayhouse.xplane

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import android.view.MotionEvent
import android.view.View
import kotlin.math.min

class HangarMenuView(
    context: Context,
    private val flight: FlightState,
    private val onLaunch: () -> Unit
) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val cyan = Color.rgb(72,220,232)
    private val amber = Color.rgb(255,180,66)
    private val white = Color.rgb(238,245,250)
    private val aircraft = arrayOf(
        "HIGH-WING BUSH PLANE",
        "VINTAGE TWIN PROPELLER",
        "COMMERCIAL PASSENGER JET",
        "REGIONAL TWIN JET"
    )
    private val descriptions = arrayOf(
        "Single-engine backcountry trainer  •  Beginner",
        "Twin-engine classic airliner  •  Intermediate",
        "Twin-engine passenger jet  •  Advanced",
        "Short-haul regional jet  •  Advanced"
    )

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val s = min(width/960f,height/540f)
        val save=canvas.save()
        canvas.scale(s,s)
        val w=width/s; val h=height/s
        paint.shader=LinearGradient(0f,0f,w,h,Color.rgb(4,15,29),Color.rgb(10,43,61),Shader.TileMode.CLAMP)
        canvas.drawRect(0f,0f,w,h,paint); paint.shader=null
        paint.color=Color.argb(35,72,220,232)
        for(i in 0..12) canvas.drawLine(w*.55f+i*42f,0f,w*.25f+i*42f,h,paint)
        panel(canvas,28f,26f,390f,122f)
        label(canvas,"UNBOUND PLAYHOUSE  /  FLIGHT DIVISION",48f,54f,12f,cyan,true)
        label(canvas,"X  /  PLANE",48f,101f,43f,white,true)
        label(canvas,"HAITI AIRSPACE  •  FLIGHT OPERATIONS",50f,121f,11f,amber,true)
        panel(canvas,w-330f,28f,w-28f,198f)
        label(canvas,"MISSION BRIEFING",w-306f,57f,14f,cyan,true)
        val mission=flight.currentMission
        label(canvas,(flight.selectedMission+1).toString().padStart(2,'0')+"  "+mission.departureName+"  →  "+mission.arrivalName,w-306f,91f,13f,white,true)
        label(canvas,mission.departureAirportCode+"  /  "+mission.departureName,w-306f,117f,10f,white,false)
        label(canvas,mission.arrivalAirportCode+"  /  "+mission.arrivalName,w-306f,140f,10f,white,false)
        label(canvas,"DISTANCE  "+(mission.distanceMeters/1000f).toInt()+" KM     •     HAITI",w-306f,174f,11f,amber,true)
        panel(canvas,28f,h-194f,w-28f,h-28f)
        label(canvas,"AIRCRAFT SELECTION",50f,h-160f,13f,cyan,true)
        label(canvas,aircraft[flight.selectedAircraft],50f,h-116f,23f,white,true)
        label(canvas,descriptions[flight.selectedAircraft],50f,h-91f,12f,white,false)
        button(canvas,50f,h-76f,188f,43f,"CHANGE AIRCRAFT")
        button(canvas,250f,h-76f,178f,43f,"CHANGE ROUTE")
        button(canvas,w-250f,h-76f,196f,43f,"START FLIGHT")
        label(canvas,"MOBILE FLIGHT SIMULATOR  •  OFFLINE PLAY  •  ANDROID",50f,h-43f,9f,Color.LTGRAY,false)
        canvas.restoreToCount(save)
    }

    private fun panel(c:Canvas,l:Float,t:Float,r:Float,b:Float) {
        paint.color=Color.argb(218,3,13,25); c.drawRoundRect(l,t,r,b,15f,15f,paint)
        paint.color=Color.argb(190,62,157,180); paint.style=Paint.Style.STROKE; paint.strokeWidth=1.2f
        c.drawRoundRect(l,t,r,b,15f,15f,paint); paint.style=Paint.Style.FILL
    }
    private fun label(c:Canvas,value:String,x:Float,y:Float,size:Float,color:Int,bold:Boolean) {
        paint.color=color; paint.textSize=size
        paint.typeface=if(bold) Typeface.create("sans-serif-condensed",Typeface.BOLD) else Typeface.create("sans-serif",Typeface.NORMAL)
        c.drawText(value,x,y,paint)
    }
    private fun button(c:Canvas,x:Float,y:Float,w:Float,h:Float,value:String) {
        paint.color=Color.rgb(13,42,60); c.drawRoundRect(x,y,x+w,y+h,8f,8f,paint)
        paint.color=amber; paint.style=Paint.Style.STROKE; paint.strokeWidth=1.4f
        c.drawRoundRect(x,y,x+w,y+h,8f,8f,paint); paint.style=Paint.Style.FILL
        label(c,value,x+15f,y+h/2f+5f,12f,white,true)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if(event.action!=MotionEvent.ACTION_UP) return true
        val s=min(width/960f,height/540f)
        val x=event.x/s; val y=event.y/s; val w=width/s; val h=height/s
        if(y>h-90f && x<240f) flight.selectedAircraft=(flight.selectedAircraft+1)%aircraft.size
        else if(y>h-90f && x in 240f..460f) flight.selectedMission=(flight.selectedMission+1)%HaitiMissions.all.size
        else if(y>h-90f && x>w-270f) onLaunch()
        invalidate()
        return true
    }
}
