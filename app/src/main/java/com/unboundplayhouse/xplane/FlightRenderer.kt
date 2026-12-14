package com.unboundplayhouse.xplane

import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

class FlightRenderer(private val flight: FlightState) : GLSurfaceView.Renderer {
    private var program = 0
    private var positionHandle = 0
    private var colorHandle = 0
    private var mvpHandle = 0
    private val projection = FloatArray(16)
    private val view = FloatArray(16)
    private val model = FloatArray(16)
    private val viewModel = FloatArray(16)
    private val mvp = FloatArray(16)
    private var cubeBuffer: FloatBuffer? = null
    private var lastFrameNanos = 0L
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
        in vec3 aPosition;
        void main(){ gl_Position=uMvp*vec4(aPosition,1.0); }
    """.trimIndent()
    private val fragmentShader = """
        #version 300 es
        precision mediump float;
        uniform vec4 uColor;
        out vec4 outColor;
        void main(){ outColor=uColor; }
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
        cubeBuffer = ByteBuffer.allocateDirect(cubeVertices.size * 4)
            .order(ByteOrder.nativeOrder()).asFloatBuffer().apply { put(cubeVertices); position(0) }
        Matrix.setLookAtM(view, 0, 0f, 3.0f, 8.5f, 0f, 0f, 0f, 0f, 1f, 0f)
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
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)
        if (flight.cameraMode == 1) {
            Matrix.setLookAtM(view,0,0f,0.34f,1.25f,0f,0.20f,-24f,0f,1f,0f)
        } else {
            Matrix.setLookAtM(view,0,0f,3.0f,8.5f,0f,0f,0f,0f,1f,0f)
        }
        GLES30.glUseProgram(program)
        val vertices = cubeBuffer ?: return
        GLES30.glEnableVertexAttribArray(positionHandle)
        vertices.position(0)
        GLES30.glVertexAttribPointer(positionHandle, 3, GLES30.GL_FLOAT, false, 12, vertices)
        drawScenery()
        if (flight.cameraMode == 0) drawAircraft()
        GLES30.glDisableVertexAttribArray(positionHandle)
    }

    private fun drawScenery() {
        drawingWorld = true
        val groundY = -1.7f
        val scroll = (flight.distanceMeters * 0.075f) % 8f
        val green = floatArrayOf(0.12f,0.38f,0.25f,1f)
        val asphalt = floatArrayOf(0.16f,0.18f,0.20f,1f)
        drawBox(0f, groundY, -10f, 90f, 0.18f, 100f, green)
        drawBox(0f, groundY+0.10f, -5f, 7.5f, 0.12f, 66f, asphalt)
        drawBox(0f, groundY+0.17f, -5f, 0.16f, 0.025f, 65f, floatArrayOf(0.94f,0.84f,0.48f,1f))
        for (i in 0..9) {
            val z = -36f + i*7.5f + scroll
            drawBox(0f, groundY+0.18f, z, 0.24f, 0.025f, 3.1f, floatArrayOf(0.96f,0.96f,0.91f,1f))
        }
        drawBox(-10f, groundY+0.65f, -24f, 8f, 1.2f, 7f, floatArrayOf(0.68f,0.72f,0.75f,1f))
        drawBox(-10f, groundY+1.35f, -24f, 8.2f, 0.25f, 7.2f, floatArrayOf(0.24f,0.31f,0.38f,1f))
        drawBox(-16f, groundY+0.8f, -20f, 1.5f, 1.6f, 1.5f, floatArrayOf(0.72f,0.74f,0.76f,1f))
        drawBox(-16f, groundY+1.8f, -20f, 2.0f, 0.45f, 2.0f, floatArrayOf(0.18f,0.55f,0.68f,1f))
        drawBox(11f, groundY+0.7f, -28f, 9f, 1.4f, 8f, floatArrayOf(0.64f,0.67f,0.69f,1f))
        drawBox(11f, groundY+1.48f, -28f, 9.2f, 0.18f, 8.2f, floatArrayOf(0.20f,0.28f,0.35f,1f))
        for (i in 0..7) {
            val x = -34f + i*9f
            drawBox(x, groundY+2.2f, -48f, 8f, 4.5f+(i%3), 7f, floatArrayOf(0.17f,0.34f,0.26f,1f))
            val tx = if (i%2==0) -24f else 24f
            val tz = -12f - i*5f
            drawBox(tx, groundY+0.7f, tz, 0.32f, 1.4f, 0.32f, floatArrayOf(0.31f,0.20f,0.12f,1f))
            drawBox(tx, groundY+1.65f, tz, 1.5f, 1.4f, 1.5f, floatArrayOf(0.08f,0.35f,0.19f,1f))
        }
        drawingWorld = false
    }

    private fun drawAircraft() {
        drawingAircraft = true
        val fuselage = floatArrayOf(0.88f,0.91f,0.94f,1f)
        val wing = floatArrayOf(0.78f,0.84f,0.90f,1f)
        val blue = floatArrayOf(0.12f,0.32f,0.58f,1f)
        val glass = floatArrayOf(0.035f,0.12f,0.19f,1f)
        drawBox(0f, 0f, -0.05f, 0.48f, 0.42f, 3.35f, fuselage)
        drawBox(0f, -0.015f, 1.48f, 0.34f, 0.30f, 0.95f, fuselage)
        drawBox(0f, -0.02f, 1.88f, 0.20f, 0.18f, 0.34f, fuselage)
        drawBox(0f, 0.18f, 1.35f, 0.34f, 0.12f, 0.50f, glass)
        drawBox(0f, -0.12f, -1.20f, 0.52f, 0.20f, 0.85f, blue)
        drawBox(0f, -0.03f, 0.1f, 7.2f, 0.12f, 1.05f, wing)
        drawBox(0f, 0.27f, -1.38f, 2.45f, 0.08f, 0.58f, wing)
        drawBox(0f, 0.34f, -1.53f, 0.13f, 0.78f, 0.56f, blue)
        drawBox(-1.55f, -0.25f, -0.05f, 0.72f, 0.55f, 0.92f, blue)
        drawBox(1.55f, -0.25f, -0.05f, 0.72f, 0.55f, 0.92f, blue)
        drawBox(-1.55f, -0.25f, 0.42f, 0.54f, 0.34f, 0.14f, glass)
        drawBox(1.55f, -0.25f, 0.42f, 0.54f, 0.34f, 0.14f, glass)
        drawBox(-0.25f, -0.36f, -0.55f, 0.16f, 0.62f, 0.16f, floatArrayOf(0.24f,0.26f,0.29f,1f))
        drawBox(0.25f, -0.36f, -0.55f, 0.16f, 0.62f, 0.16f, floatArrayOf(0.24f,0.26f,0.29f,1f))
        if (flight.gearDown) {
            drawBox(-1.28f, -0.48f, 0.15f, 0.12f, 0.55f, 0.12f, floatArrayOf(0.18f,0.19f,0.20f,1f))
            drawBox(1.28f, -0.48f, 0.15f, 0.12f, 0.55f, 0.12f, floatArrayOf(0.18f,0.19f,0.20f,1f))
            drawBox(0f, -0.48f, -1.25f, 0.12f, 0.48f, 0.12f, floatArrayOf(0.18f,0.19f,0.20f,1f))
        }
        drawingAircraft = false
    }

    private fun drawBox(x: Float, y: Float, z: Float, sx: Float, sy: Float, sz: Float, rgba: FloatArray) {
        Matrix.setIdentityM(model, 0)
        if (drawingAircraft) {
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
        GLES30.glUniform4fv(colorHandle, 1, rgba, 0)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, 36)
    }
}
