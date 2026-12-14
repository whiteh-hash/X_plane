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
    private var drawingAircraft = false
    private var program = 0
    private var position = 0
    private var color = 0
    private var mvpHandle = 0
    private val projection = FloatArray(16)
    private val view = FloatArray(16)
    private val model = FloatArray(16)
    private val mvp = FloatArray(16)
    private var aspect = 1f
    private var frame = 0f
    private val vertexShader = """
        #version 300 es
        uniform mat4 uMvp;
        in vec3 aPosition;
        in vec4 aColor;
        out vec4 vColor;
        void main(){ gl_Position=uMvp*vec4(aPosition,1.0); vColor=aColor; }
    """.trimIndent()
    private val fragmentShader = """
        #version 300 es
        precision mediump float;
        in vec4 vColor;
        out vec4 outColor;
        void main(){ outColor=vColor; }
    """.trimIndent()

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES30.glClearColor(0.32f, 0.62f, 0.88f, 1f)
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        GLES30.glDisable(GLES30.GL_CULL_FACE)
        program = GLES30.glCreateProgram()
        val vs = compile(GLES30.GL_VERTEX_SHADER, vertexShader)
        val fs = compile(GLES30.GL_FRAGMENT_SHADER, fragmentShader)
        GLES30.glAttachShader(program, vs); GLES30.glAttachShader(program, fs)
        GLES30.glLinkProgram(program)
        position = GLES30.glGetAttribLocation(program, "aPosition")
        color = GLES30.glGetAttribLocation(program, "aColor")
        mvpHandle = GLES30.glGetUniformLocation(program, "uMvp")
        Matrix.setLookAtM(view, 0, 0f, 3.0f, 8.5f, 0f, 0f, 0f, 0f, 1f, 0f)
    }

    private fun compile(type: Int, source: String): Int {
        val shader = GLES30.glCreateShader(type)
        GLES30.glShaderSource(shader, source); GLES30.glCompileShader(shader)
        val status = IntArray(1); GLES30.glGetShaderiv(shader, GLES30.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) throw IllegalStateException("GLSL compile failed: " + GLES30.glGetShaderInfoLog(shader))
        return shader
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES30.glViewport(0, 0, width, height)
        aspect = width.toFloat() / height.coerceAtLeast(1)
        Matrix.perspectiveM(projection, 0, 54f, aspect, 0.1f, 120f)
    }

    override fun onDrawFrame(gl: GL10?) {
        if (!flight.paused) {
            frame += 0.012f
            flight.indicatedAirspeed = 55f + flight.throttle * 150f
            flight.altitudeFeet = (flight.altitudeFeet + flight.pitch * 8f).coerceAtLeast(0f)
            flight.headingDegrees = (flight.headingDegrees + flight.roll * 0.35f + 360f) % 360f
            flight.verticalSpeed = flight.pitch * 1800f
        }
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)
        GLES30.glUseProgram(program)
        drawBox(0f, -1.7f, -3f, 38f, 0.12f, 32f, floatArrayOf(0.12f,0.38f,0.25f,1f))
        drawBox(0f, -1.58f, -2.5f, 4.8f, 0.08f, 28f, floatArrayOf(0.18f,0.20f,0.22f,1f))
        drawBox(0f, -1.52f, -2.5f, 0.12f, 0.02f, 28f, floatArrayOf(0.92f,0.82f,0.35f,1f))
        drawAircraft()
    }

    private fun drawAircraft() {
        drawingAircraft = true
        drawBox(0f, 0f, 0f, 0.42f, 0.38f, 3.8f, floatArrayOf(0.88f,0.91f,0.94f,1f))
        drawBox(0f, -0.03f, 0.1f, 7.2f, 0.12f, 1.05f, floatArrayOf(0.78f,0.84f,0.90f,1f))
        drawBox(0f, 0.27f, 1.35f, 2.25f, 0.08f, 0.72f, floatArrayOf(0.18f,0.38f,0.68f,1f))
        drawBox(0f, 0.34f, 1.62f, 0.12f, 0.75f, 0.45f, floatArrayOf(0.16f,0.34f,0.63f,1f))
        drawBox(-1.42f, -0.38f, -0.35f, 0.62f, 0.58f, 0.75f, floatArrayOf(0.28f,0.31f,0.35f,1f))
        drawBox(1.42f, -0.38f, -0.35f, 0.62f, 0.58f, 0.75f, floatArrayOf(0.28f,0.31f,0.35f,1f))
        drawingAircraft = false
    }

    private fun drawBox(x: Float, y: Float, z: Float, sx: Float, sy: Float, sz: Float, rgba: FloatArray) {
        val p = floatArrayOf(
            -1f,-1f,-1f, 1f,-1f,-1f, 1f,1f,-1f, -1f,1f,-1f,
            -1f,-1f,1f, 1f,-1f,1f, 1f,1f,1f, -1f,1f,1f
        )
        val faces = intArrayOf(0,1,2,0,2,3, 4,6,5,4,7,6, 0,4,5,0,5,1, 3,2,6,3,6,7, 1,5,6,1,6,2, 0,3,7,0,7,4)
        val data = FloatArray(faces.size * 7)
        var k = 0
        for (idx in faces) {
            data[k++] = x + p[idx*3] * sx/2
            data[k++] = y + p[idx*3+1] * sy/2
            data[k++] = z + p[idx*3+2] * sz/2
            data[k++] = rgba[0]; data[k++] = rgba[1]; data[k++] = rgba[2]; data[k++] = rgba[3]
        }
        val buffer = ByteBuffer.allocateDirect(data.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        buffer.put(data).position(0)
        Matrix.setIdentityM(model, 0)
        if (drawingAircraft) {
            Matrix.rotateM(model, 0, Math.toDegrees(flight.roll.toDouble()).toFloat(), 0f, 0f, 1f)
            Matrix.rotateM(model, 0, Math.toDegrees(flight.pitch.toDouble()).toFloat(), 1f, 0f, 0f)
        }
        Matrix.multiplyMM(mvp, 0, view, 0, model, 0)
        val finalMvp = FloatArray(16)
        Matrix.multiplyMM(finalMvp, 0, projection, 0, mvp, 0)
        GLES30.glUniformMatrix4fv(mvpHandle, 1, false, finalMvp, 0)
        buffer.position(0); GLES30.glEnableVertexAttribArray(position)
        GLES30.glVertexAttribPointer(position, 3, GLES30.GL_FLOAT, false, 28, buffer)
        buffer.position(3); GLES30.glEnableVertexAttribArray(color)
        GLES30.glVertexAttribPointer(color, 4, GLES30.GL_FLOAT, false, 28, buffer)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, faces.size)
    }
}
