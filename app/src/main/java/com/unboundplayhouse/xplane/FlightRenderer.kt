package com.unboundplayhouse.xplane

import android.content.Context
import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import android.util.Log
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

class FlightRenderer(private val context: Context, private val flight: FlightState) : GLSurfaceView.Renderer {
    private var activeAircraftModel: GlbModel? = null
    private var loadedAircraftIndex = -1
    private var terminalModel: GlbModel? = null
    private var towerModel: GlbModel? = null
    private var palmTreeModel: GlbModel? = null
    private var cockpitModel: GlbModel? = null
    private var program = 0
    private var positionHandle = 0
    private var colorHandle = 0
    private var mvpHandle = 0
    private var modelHandle = 0
    private var normalHandle = 0
    private var normalBuffer: FloatBuffer? = null
    private var terrainBuffer: FloatBuffer? = null
    private var terrainNormals: FloatBuffer? = null
    private var terrainVertexCount = 0
    private val projection = FloatArray(16)
    private val view = FloatArray(16)
    private val model = FloatArray(16)
    private val viewModel = FloatArray(16)
    private val mvp = FloatArray(16)
    private var cubeBuffer: FloatBuffer? = null
    private var lastFrameNanos = 0L
    private var metricsWindowStart = 0L
    private var metricsFrames = 0
    private var drawingAircraft = false
    private var drawingWorld = false

    private val cubeVertices = floatArrayOf(
        -1f,-1f,-1f, 1f,-1f,-1f, 1f,1f,-1f, -1f,-1f,-1f, 1f,1f,-1f, -1f,1f,-1f,
        -1f,-1f,1f, 1f,1f,1f, 1f,-1f,1f, -1f,-1f,1f, -1f,1f,1f, 1f,1f,1f,
        -1f,-1f,-1f, -1f,-1f,1f, 1f,-1f,1f, -1f,-1f,-1f, 1f,-1f,1f, 1f,-1f,-1f,
        -1f,1f,-1f, 1f,1f,1f, -1f,1f,1f, -1f,1f,-1f, 1f,1f,-1f, 1f,1f,1f,
        -1f,-1f,-1f, -1f,1f,1f, -1f,-1f,1f, -1f,-1f,-1f, -1f,1f,-1f, -1f,1f,1f,
        1f,-1f,-1f, 1f,-1f,1f, 1f,1f,1f, 1f,-1f,-1f, 1f,1f,1f, 1f,1f,-1f
    )

    private val vertexShader = """
        #version 300 es
        uniform mat4 uMvp;
        uniform mat4 uModel;
        in vec3 aPosition;
        in vec3 aNormal;
        out vec3 vNormal;
        void main(){
            gl_Position=uMvp*vec4(aPosition,1.0);
            vNormal=normalize(mat3(uModel)*aNormal);
        }
    """.trimIndent()
    private val fragmentShader = """
        #version 300 es
        precision mediump float;
        uniform vec4 uColor;
        in vec3 vNormal;
        out vec4 outColor;
        void main(){
            vec3 lightDir=normalize(vec3(-0.42,0.82,0.38));
            float diffuse=max(dot(normalize(vNormal),lightDir),0.0);
            float illumination=0.34+0.66*diffuse;
            outColor=vec4(uColor.rgb*illumination,uColor.a);
        }
    """.trimIndent()

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES30.glClearColor(0.38f, 0.68f, 0.91f, 1f)
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        GLES30.glDisable(GLES30.GL_CULL_FACE)
        val vertex = compile(GLES30.GL_VERTEX_SHADER, vertexShader)
        val fragment = compile(GLES30.GL_FRAGMENT_SHADER, fragmentShader)
        program = GLES30.glCreateProgram()
        GLES30.glAttachShader(program, vertex)
        GLES30.glAttachShader(program, fragment)
        GLES30.glLinkProgram(program)
        val linked = IntArray(1)
        GLES30.glGetProgramiv(program, GLES30.GL_LINK_STATUS, linked, 0)
        if (linked[0] == 0) throw IllegalStateException("OpenGL program link failed: " + GLES30.glGetProgramInfoLog(program))
        positionHandle = GLES30.glGetAttribLocation(program, "aPosition")
        colorHandle = GLES30.glGetUniformLocation(program, "uColor")
        mvpHandle = GLES30.glGetUniformLocation(program, "uMvp")
        modelHandle = GLES30.glGetUniformLocation(program, "uModel")
        normalHandle = GLES30.glGetAttribLocation(program, "aNormal")
        cubeBuffer = ByteBuffer.allocateDirect(cubeVertices.size * 4)
            .order(ByteOrder.nativeOrder()).asFloatBuffer().apply { put(cubeVertices); position(0) }
        val cubeNormals = FloatArray(36 * 3)
        val faceNormals = arrayOf(
            floatArrayOf(0f,0f,-1f), floatArrayOf(0f,0f,1f),
            floatArrayOf(0f,-1f,0f), floatArrayOf(0f,1f,0f),
            floatArrayOf(-1f,0f,0f), floatArrayOf(1f,0f,0f)
        )
        for(face in 0..5) for(vertex in 0..5) {
            val offset=(face*6+vertex)*3
            cubeNormals[offset]=faceNormals[face][0]
            cubeNormals[offset+1]=faceNormals[face][1]
            cubeNormals[offset+2]=faceNormals[face][2]
        }
        normalBuffer = ByteBuffer.allocateDirect(cubeNormals.size*4)
            .order(ByteOrder.nativeOrder()).asFloatBuffer().apply { put(cubeNormals); position(0) }
        buildTerrainMesh()

        Matrix.setLookAtM(view, 0, 0f, 3.0f, 8.5f, 0f, 0f, 0f, 0f, 1f, 0f)
        activeAircraftModel = null
        loadedAircraftIndex = -1
        val modelResults = mutableListOf<String>()
        fun loadStatic(label:String,path:String):GlbModel? = try {
            GlbModel(context,path).also { modelResults += label + ": OK" }
        } catch (error:Throwable) {
            val message = label + ": " + error.javaClass.simpleName + " " + (error.message ?: "no details")
            modelResults += message
            Log.e("XPlaneAssets",message,error)
            null
        }
        terminalModel = loadStatic("TERMINAL","aircraft/airport-terminal.glb")
        towerModel = loadStatic("TOWER","aircraft/airport-control-tower.glb")
        palmTreeModel = loadStatic("PALM","aircraft/palm-tree.glb")
        cockpitModel = loadStatic("COCKPIT","aircraft/airliner-cockpit.glb")
        flight.modelDiagnostics = modelResults.joinToString(" | ")
    }

    private fun compile(type: Int, source: String): Int {
        val shader = GLES30.glCreateShader(type)
        GLES30.glShaderSource(shader, source)
        GLES30.glCompileShader(shader)
        val status = IntArray(1)
        GLES30.glGetShaderiv(shader, GLES30.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) throw IllegalStateException("GLSL compile failed: " + GLES30.glGetShaderInfoLog(shader))
        return shader
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES30.glViewport(0, 0, width, height)
        Matrix.perspectiveM(projection, 0, 54f, width.toFloat() / height.coerceAtLeast(1), 0.1f, 160f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = if (lastFrameNanos == 0L) 0.016f else ((now - lastFrameNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastFrameNanos = now
        flight.update(dt)
        metricsFrames++
        if(metricsWindowStart==0L) metricsWindowStart=now
        val metricsElapsed=now-metricsWindowStart
        if(metricsElapsed>=1_000_000_000L) {
            flight.renderFps=(metricsFrames*1_000_000_000L/metricsElapsed).toInt()
            val runtime=Runtime.getRuntime()
            flight.heapUsedMb=((runtime.totalMemory()-runtime.freeMemory())/1_048_576L).toInt()
            flight.frameTimeMs=if(flight.renderFps>0) 1000/flight.renderFps else 0
            metricsFrames=0
            metricsWindowStart=now
        }
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)
        if (flight.cameraMode == 1) {
            Matrix.setLookAtM(view,0,0f,1.0f,2.5f,0f,1.0f,-20f,0f,1f,0f)
        } else {
            Matrix.setLookAtM(view,0,0f,3.0f,8.5f,0f,0f,0f,0f,1f,0f)
        }
        GLES30.glUseProgram(program)
        val vertices = cubeBuffer ?: return
        GLES30.glEnableVertexAttribArray(positionHandle)
        vertices.position(0)
        GLES30.glVertexAttribPointer(positionHandle, 3, GLES30.GL_FLOAT, false, 12, vertices)
        val normals = normalBuffer ?: return
        GLES30.glEnableVertexAttribArray(normalHandle)
        normals.position(0)
        GLES30.glVertexAttribPointer(normalHandle,3,GLES30.GL_FLOAT,false,12,normals)
        drawScenery()
        if (flight.cameraMode == 0) {
            val aircraftIndex=flight.selectedAircraft.coerceIn(0,3)
            if (loadedAircraftIndex != aircraftIndex) {
                activeAircraftModel?.release()
                val assetPath=when(aircraftIndex) {
                    0 -> "aircraft/high-wing-bush-plane.glb"
                    1 -> "aircraft/vintage-propeller-airliner.glb"
                    2 -> "aircraft/commercial-passenger-airliner.glb"
                    else -> "aircraft/regional-jet-airliner.glb"
                }
                activeAircraftModel=try {
                    GlbModel(context,assetPath).also {
                        flight.modelDiagnostics = flight.modelDiagnostics + " | AIRCRAFT: OK"
                        Log.i("XPlaneAssets","Loaded " + assetPath)
                    }
                } catch (error:Throwable) {
                    val message="AIRCRAFT: " + error.javaClass.simpleName + " " + (error.message ?: "no details")
                    flight.modelDiagnostics = flight.modelDiagnostics + " | " + message
                    Log.e("XPlaneAssets","Failed to load " + assetPath + ": " + message,error)
                    null
                }
                loadedAircraftIndex=aircraftIndex
            }
            val model=activeAircraftModel
            if(model!=null) model.draw(flight,view,projection) else drawAircraft()
        } else {
            cockpitModel?.drawCockpit(view,projection)
        }
        GLES30.glDisableVertexAttribArray(normalHandle)
        GLES30.glDisableVertexAttribArray(positionHandle)
    }

    private fun terrainHeight(x: Float, z: Float): Float {
        val runwayZone = kotlin.math.abs(x) < 8f && z in -52f..34f
        if (runwayZone) return -1.7f
        val broad = kotlin.math.sin(x*0.055f)*kotlin.math.cos(z*0.047f)*3.8f
        val ridge = kotlin.math.sin((x+z)*0.105f)*1.35f
        val detail = kotlin.math.cos(x*0.19f+z*0.08f)*0.42f
        val fade = (kotlin.math.abs(x)-7f).coerceAtLeast(0f).coerceAtMost(1f)
        return -1.7f + (broad+ridge+detail)*fade
    }

    private fun buildTerrainMesh() {
        val segmentsX=49
        val segmentsZ=49
        val minX=-90f; val maxX=90f; val minZ=-105f; val maxZ=65f
        val vertices=FloatArray((segmentsX-1)*(segmentsZ-1)*6*3)
        val normals=FloatArray(vertices.size)
        var cursor=0
        fun emit(x:Float,z:Float) {
            val y=terrainHeight(x,z)
            val dx=(terrainHeight(x+0.25f,z)-terrainHeight(x-0.25f,z))*2f
            val dz=(terrainHeight(x,z+0.25f)-terrainHeight(x,z-0.25f))*2f
            val length=kotlin.math.sqrt(dx*dx+1f+dz*dz)
            vertices[cursor]=x; vertices[cursor+1]=y; vertices[cursor+2]=z
            normals[cursor]= -dx/length; normals[cursor+1]=1f/length; normals[cursor+2]= -dz/length
            cursor+=3
        }
        for(row in 0 until segmentsZ-1) {
            val z0=minZ+(maxZ-minZ)*row/(segmentsZ-1)
            val z1=minZ+(maxZ-minZ)*(row+1)/(segmentsZ-1)
            for(col in 0 until segmentsX-1) {
                val x0=minX+(maxX-minX)*col/(segmentsX-1)
                val x1=minX+(maxX-minX)*(col+1)/(segmentsX-1)
                emit(x0,z0); emit(x1,z0); emit(x1,z1)
                emit(x0,z0); emit(x1,z1); emit(x0,z1)
            }
        }
        terrainVertexCount=vertices.size/3
        terrainBuffer=ByteBuffer.allocateDirect(vertices.size*4).order(ByteOrder.nativeOrder())
            .asFloatBuffer().apply { put(vertices); position(0) }
        terrainNormals=ByteBuffer.allocateDirect(normals.size*4).order(ByteOrder.nativeOrder())
            .asFloatBuffer().apply { put(normals); position(0) }
    }

    private fun drawTerrain() {
        val vertices=terrainBuffer ?: return
        val normals=terrainNormals ?: return
        drawingWorld=true
        Matrix.setIdentityM(model,0)
        Matrix.rotateM(model,0,8f-flight.headingDegrees,0f,1f,0f)
        Matrix.translateM(model,0,0f,-flight.altitudeFeet/1150f,(flight.distanceMeters*0.075f)%8f)
        Matrix.multiplyMM(viewModel,0,view,0,model,0)
        Matrix.multiplyMM(mvp,0,projection,0,viewModel,0)
        GLES30.glUniformMatrix4fv(mvpHandle,1,false,mvp,0)
        GLES30.glUniformMatrix4fv(modelHandle,1,false,model,0)
        GLES30.glUniform4f(colorHandle,0.16f,0.34f,0.22f,1f)
        vertices.position(0); normals.position(0)
        GLES30.glVertexAttribPointer(positionHandle,3,GLES30.GL_FLOAT,false,12,vertices)
        GLES30.glVertexAttribPointer(normalHandle,3,GLES30.GL_FLOAT,false,12,normals)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLES,0,terrainVertexCount)
        drawingWorld=false
        val cube=cubeBuffer ?: return
        val cubeNormals=normalBuffer ?: return
        cube.position(0); cubeNormals.position(0)
        GLES30.glVertexAttribPointer(positionHandle,3,GLES30.GL_FLOAT,false,12,cube)
        GLES30.glVertexAttribPointer(normalHandle,3,GLES30.GL_FLOAT,false,12,cubeNormals)
    }

    private fun restoreCubeProgramAndBuffers() {
        GLES30.glUseProgram(program)
        val vertices=cubeBuffer ?: return
        val normals=normalBuffer ?: return
        vertices.position(0); normals.position(0)
        GLES30.glEnableVertexAttribArray(positionHandle)
        GLES30.glEnableVertexAttribArray(normalHandle)
        GLES30.glVertexAttribPointer(positionHandle,3,GLES30.GL_FLOAT,false,12,vertices)
        GLES30.glVertexAttribPointer(normalHandle,3,GLES30.GL_FLOAT,false,12,normals)
    }

    private fun drawScenery() {
        drawingWorld = true
        val groundY = -1.7f
        val scroll = (flight.distanceMeters * 0.075f) % 8f
        val asphalt = floatArrayOf(0.16f,0.18f,0.20f,1f)
        drawTerrain()
        drawingWorld = true
        drawBox(0f, groundY+0.10f, -5f, 7.5f, 0.12f, 66f, asphalt)
        drawBox(0f, groundY+0.17f, -5f, 0.16f, 0.025f, 65f, floatArrayOf(0.94f,0.84f,0.48f,1f))
        for (i in 0..9) {
            val z = -36f + i*7.5f + scroll
            drawBox(0f, groundY+0.18f, z, 0.24f, 0.025f, 3.1f, floatArrayOf(0.96f,0.96f,0.91f,1f))
        }
        val runwayWhite=floatArrayOf(0.94f,0.95f,0.91f,1f)
        val runwayLight=floatArrayOf(0.88f,0.92f,0.98f,1f)
        for(i in 0..11) {
            val z=-43f+i*6.8f+scroll
            drawBox(-3.55f,groundY+0.22f,z,0.09f,0.07f,0.09f,runwayLight)
            drawBox(3.55f,groundY+0.22f,z,0.09f,0.07f,0.09f,runwayLight)
        }
        for(i in 0..7) {
            val x=-2.8f+i*0.8f
            drawBox(x,groundY+0.19f,-36f+scroll,0.34f,0.025f,2.2f,runwayWhite)
            drawBox(x,groundY+0.19f,27f+scroll,0.34f,0.025f,2.2f,runwayWhite)
        }
        drawBox(0f,groundY+0.19f,-27f+scroll,0.18f,0.025f,7.5f,runwayWhite)
        drawBox(0f,groundY+0.19f,18f+scroll,0.18f,0.025f,7.5f,runwayWhite)
        val arrivalAirport = flight.routeProgress >= 0.85f
        val terminalX = if(arrivalAirport) 18f else -18f
        val towerX = if(arrivalAirport) 32f else -32f
        if (terminalModel != null) {
            terminalModel?.drawStatic(flight,view,projection,terminalX,groundY,-27f,15f)
        } else {
            drawBox(terminalX,groundY+0.65f,-27f,9f,1.2f,7f,floatArrayOf(0.68f,0.72f,0.75f,1f))
            drawBox(terminalX,groundY+1.35f,-27f,9.2f,0.25f,7.2f,floatArrayOf(0.24f,0.31f,0.38f,1f))
        }
        if (towerModel != null) {
            towerModel?.drawStatic(flight,view,projection,towerX,groundY,-20f,4.5f)
        } else {
            drawBox(towerX,groundY+1.8f,-20f,1.5f,3.6f,1.5f,floatArrayOf(0.72f,0.74f,0.76f,1f))
            drawBox(towerX,groundY+3.8f,-20f,2f,0.45f,2f,floatArrayOf(0.18f,0.55f,0.68f,1f))
        }
        restoreCubeProgramAndBuffers()
        drawBox(11f, groundY+0.7f, -28f, 9f, 1.4f, 8f, floatArrayOf(0.64f,0.67f,0.69f,1f))
        drawBox(11f, groundY+1.48f, -28f, 9.2f, 0.18f, 8.2f, floatArrayOf(0.20f,0.28f,0.35f,1f))
        for (i in 0..7) {
            val tx = if (i%2==0) -25f else 25f
            val tz = -10f - (i/2)*9f
            if(palmTreeModel!=null) {
                palmTreeModel?.drawStatic(flight,view,projection,tx,groundY,tz,3.0f,(i*37f)%360f)
            } else {
                drawBox(tx,groundY+0.7f,tz,0.32f,1.4f,0.32f,floatArrayOf(0.31f,0.20f,0.12f,1f))
                drawBox(tx,groundY+1.65f,tz,1.5f,1.4f,1.5f,floatArrayOf(0.08f,0.35f,0.19f,1f))
            }
        }
        restoreCubeProgramAndBuffers()
        drawingWorld = false
    }

    private fun drawAircraft() {
        drawingAircraft = true
        val fuselage = floatArrayOf(0.90f,0.92f,0.94f,1f)
        val wing = floatArrayOf(0.78f,0.84f,0.90f,1f)
        val blue = floatArrayOf(0.10f,0.30f,0.57f,1f)
        val glass = floatArrayOf(0.025f,0.10f,0.17f,1f)
        val dark = floatArrayOf(0.17f,0.19f,0.22f,1f)
        when (flight.selectedAircraft) {
            0 -> { // single-engine high-wing trainer
                drawBox(0f,0f,0f,.34f,.34f,3.25f,fuselage)
                drawBox(0f,.04f,1.43f,.30f,.24f,.62f,fuselage)
                drawBox(0f,.18f,1.10f,.29f,.16f,.58f,glass)
                drawBox(0f,.48f,-.05f,7.6f,.10f,.72f,wing)
                drawBox(0f,.30f,-1.34f,2.15f,.09f,.48f,wing)
                drawBox(0f,.40f,-1.50f,.12f,.66f,.42f,blue)
                drawBox(0f,0f,1.83f,.08f,.08f,.12f,dark)
                drawBox(0f,0f,2.02f,.10f,.72f,.06f,amberColor())
                drawBox(-.30f,-.34f,-.35f,.10f,.48f,.10f,dark)
                drawBox(.30f,-.34f,-.35f,.10f,.48f,.10f,dark)
            }
            1 -> { // twin turboprop regional aircraft
                drawBox(0f,0f,-.05f,.42f,.38f,3.45f,fuselage)
                drawBox(0f,.05f,1.48f,.36f,.28f,.72f,fuselage)
                drawBox(0f,.19f,1.20f,.34f,.12f,.52f,glass)
                drawBox(0f,-.04f,.05f,8.0f,.12f,.92f,wing)
                drawBox(0f,.26f,-1.40f,2.55f,.09f,.56f,wing)
                drawBox(0f,.34f,-1.57f,.14f,.76f,.54f,blue)
                for(side in listOf(-1f,1f)) {
                    drawBox(side*2.05f,-.10f,.10f,.54f,.54f,.94f,blue)
                    drawBox(side*2.05f,-.10f,.64f,.40f,.40f,.10f,dark)
                    drawBox(side*2.05f,-.10f,.76f,.06f,.68f,.05f,wing)
                }
                if(flight.gearDown) {
                    drawBox(-1.25f,-.43f,.18f,.12f,.48f,.12f,dark)
                    drawBox(1.25f,-.43f,.18f,.12f,.48f,.12f,dark)
                    drawBox(0f,-.43f,-1.20f,.12f,.42f,.12f,dark)
                }
            }
            else -> { // twin-engine passenger jet
                drawBox(0f,0f,-.05f,.48f,.42f,3.35f,fuselage)
                drawBox(0f,-.015f,1.48f,.34f,.30f,.95f,fuselage)
                drawBox(0f,-.02f,1.88f,.20f,.18f,.34f,fuselage)
                drawBox(0f,.18f,1.35f,.34f,.12f,.50f,glass)
                drawBox(0f,-.12f,-1.20f,.52f,.20f,.85f,blue)
                drawBox(0f,-.03f,.1f,7.2f,.12f,1.05f,wing)
                drawBox(0f,.27f,-1.38f,2.45f,.08f,.58f,wing)
                drawBox(0f,.34f,-1.53f,.13f,.78f,.56f,blue)
                drawBox(-1.55f,-.25f,-.05f,.72f,.55f,.92f,blue)
                drawBox(1.55f,-.25f,-.05f,.72f,.55f,.92f,blue)
                drawBox(-1.55f,-.25f,.42f,.54f,.34f,.14f,glass)
                drawBox(1.55f,-.25f,.42f,.54f,.34f,.14f,glass)
                drawBox(-.25f,-.36f,-.55f,.16f,.62f,.16f,dark)
                drawBox(.25f,-.36f,-.55f,.16f,.62f,.16f,dark)
                if(flight.gearDown) {
                    drawBox(-1.28f,-.48f,.15f,.12f,.55f,.12f,dark)
                    drawBox(1.28f,-.48f,.15f,.12f,.55f,.12f,dark)
                    drawBox(0f,-.48f,-1.25f,.12f,.48f,.12f,dark)
                }
            }
        }
        drawingAircraft = false
    }

    private fun amberColor() = floatArrayOf(0.92f,0.62f,0.12f,1f)

    private fun drawBox(x: Float, y: Float, z: Float, sx: Float, sy: Float, sz: Float, rgba: FloatArray) {
        Matrix.setIdentityM(model, 0)
        if (drawingAircraft) {
            Matrix.rotateM(model, 0, 180f, 0f, 1f, 0f)
            Matrix.rotateM(model, 0, Math.toDegrees(flight.roll.toDouble()).toFloat(), 0f, 0f, 1f)
            Matrix.rotateM(model, 0, Math.toDegrees(flight.pitch.toDouble()).toFloat(), 1f, 0f, 0f)
        }
        if (drawingWorld) {
            Matrix.rotateM(model, 0, 8f - flight.headingDegrees, 0f, 1f, 0f)
            Matrix.translateM(model, 0, 0f, -flight.altitudeFeet / 1150f, (flight.distanceMeters * 0.075f) % 8f)
        }
        Matrix.translateM(model, 0, x, y, z)
        Matrix.scaleM(model, 0, sx/2f, sy/2f, sz/2f)
        Matrix.multiplyMM(viewModel, 0, view, 0, model, 0)
        Matrix.multiplyMM(mvp, 0, projection, 0, viewModel, 0)
        GLES30.glUniformMatrix4fv(mvpHandle, 1, false, mvp, 0)
        GLES30.glUniformMatrix4fv(modelHandle, 1, false, model, 0)
        GLES30.glUniform4fv(colorHandle, 1, rgba, 0)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, 36)
    }
}
