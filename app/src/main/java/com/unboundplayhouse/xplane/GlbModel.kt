package com.unboundplayhouse.xplane

import android.content.Context
import android.graphics.BitmapFactory
import android.opengl.GLES30
import android.opengl.GLUtils
import android.opengl.Matrix
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.IntBuffer
import org.json.JSONObject

/** Minimal glTF 2.0 binary loader for the bundled static aircraft mesh. */
class GlbModel(context: Context, assetPath: String) {
    private val positions: FloatBuffer
    private val normals: FloatBuffer
    private val uvs: FloatBuffer
    private val indices: IntBuffer
    private val indexCount: Int
    private val textureId: Int
    private val program: Int
    private val positionLocation: Int
    private val normalLocation: Int
    private val uvLocation: Int
    private val mvpLocation: Int
    private val modelLocation: Int
    private val samplerLocation: Int
    private val modelMatrix=FloatArray(16)
    private val viewModel=FloatArray(16)
    private val mvp=FloatArray(16)

    init {
        val bytes=context.assets.open(assetPath).use { it.readBytes() }
        val glb=ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        require(glb.int==0x46546C67) { "Invalid GLB magic" }
        require(glb.int==2) { "Only glTF 2.0 is supported" }
        val totalLength=glb.int
        var jsonText=""
        var binary:ByteBuffer?=null
        while(glb.position()<totalLength) {
            val length=glb.int
            val type=glb.int
            val chunk=ByteArray(length)
            glb.get(chunk)
            when(type) {
                0x4E4F534A -> jsonText=String(chunk,Charsets.UTF_8).trimEnd(' ','\u0000')
                0x004E4942 -> binary=ByteBuffer.wrap(chunk).order(ByteOrder.LITTLE_ENDIAN)
            }
        }
        val json=JSONObject(jsonText)
        val bin=binary ?: error("GLB has no binary buffer")
        val views=json.getJSONArray("bufferViews")
        val accessors=json.getJSONArray("accessors")

        fun readFloatAccessor(name:String,components:Int):FloatArray {
            val primitive=json.getJSONArray("meshes").getJSONObject(0)
                .getJSONArray("primitives").getJSONObject(0)
            val accessorIndex=primitive.getJSONObject("attributes").getInt(name)
            val accessor=accessors.getJSONObject(accessorIndex)
            val view=views.getJSONObject(accessor.getInt("bufferView"))
            val count=accessor.getInt("count")
            val stride=view.optInt("byteStride",components*4)
            val offset=view.optInt("byteOffset",0)+accessor.optInt("byteOffset",0)
            val out=FloatArray(count*components)
            for(i in 0 until count) for(j in 0 until components) {
                out[i*components+j]=bin.getFloat(offset+i*stride+j*4)
            }
            return out
        }
        val pos=readFloatAccessor("POSITION",3)
        val nrm=try { readFloatAccessor("NORMAL",3) } catch (_:Exception) { FloatArray(pos.size) { if(it%3==1) 1f else 0f } }
        val tex=try { readFloatAccessor("TEXCOORD_0",2) } catch (_:Exception) { FloatArray(pos.size/3*2) }
        val primitive=json.getJSONArray("meshes").getJSONObject(0).getJSONArray("primitives").getJSONObject(0)
        val indexAccessor=accessors.getJSONObject(primitive.getInt("indices"))
        val indexView=views.getJSONObject(indexAccessor.getInt("bufferView"))
        val indexOffset=indexView.optInt("byteOffset",0)+indexAccessor.optInt("byteOffset",0)
        indexCount=indexAccessor.getInt("count")
        val componentType=indexAccessor.getInt("componentType")
        val indexArray=IntArray(indexCount)
        when(componentType) {
            5121 -> for(i in 0 until indexCount) indexArray[i]=bin.get(indexOffset+i).toInt() and 0xff
            5123 -> for(i in 0 until indexCount) indexArray[i]=bin.getShort(indexOffset+i*2).toInt() and 0xffff
            5125 -> for(i in 0 until indexCount) indexArray[i]=bin.getInt(indexOffset+i*4)
            else -> error("Unsupported GLB index component type $componentType")
        }
        positions=toFloatBuffer(pos)
        normals=toFloatBuffer(nrm)
        uvs=toFloatBuffer(tex)
        indices=ByteBuffer.allocateDirect(indexArray.size*4).order(ByteOrder.nativeOrder())
            .asIntBuffer().apply { put(indexArray); position(0) }

        textureId=loadBaseColorTexture(json,views,bin)
        program=linkProgram(VERTEX_SHADER,FRAGMENT_SHADER)
        positionLocation=GLES30.glGetAttribLocation(program,"aPosition")
        normalLocation=GLES30.glGetAttribLocation(program,"aNormal")
        uvLocation=GLES30.glGetAttribLocation(program,"aUv")
        mvpLocation=GLES30.glGetUniformLocation(program,"uMvp")
        modelLocation=GLES30.glGetUniformLocation(program,"uModel")
        samplerLocation=GLES30.glGetUniformLocation(program,"uTexture")
    }

    private fun toFloatBuffer(data:FloatArray):FloatBuffer =
        ByteBuffer.allocateDirect(data.size*4).order(ByteOrder.nativeOrder())
            .asFloatBuffer().apply { put(data); position(0) }

    private fun loadBaseColorTexture(json:JSONObject,views:org.json.JSONArray,bin:ByteBuffer):Int {
        return try {
            val material=json.getJSONArray("materials").getJSONObject(0)
            val texIndex=material.getJSONObject("pbrMetallicRoughness")
                .getJSONObject("baseColorTexture").getInt("index")
            val imageIndex=json.getJSONArray("textures").getJSONObject(texIndex).getInt("source")
            val image=json.getJSONArray("images").getJSONObject(imageIndex)
            val view=views.getJSONObject(image.getInt("bufferView"))
            val offset=view.optInt("byteOffset",0)
            val length=view.getInt("byteLength")
            val data=ByteArray(length)
            val copy=bin.duplicate(); copy.position(offset); copy.get(data)
            val bitmap=BitmapFactory.decodeByteArray(data,0,data.size) ?: return 0
            val ids=IntArray(1)
            GLES30.glGenTextures(1,ids,0)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D,ids[0])
            GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D,GLES30.GL_TEXTURE_MIN_FILTER,GLES30.GL_LINEAR_MIPMAP_LINEAR)
            GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D,GLES30.GL_TEXTURE_MAG_FILTER,GLES30.GL_LINEAR)
            GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D,GLES30.GL_TEXTURE_WRAP_S,GLES30.GL_REPEAT)
            GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D,GLES30.GL_TEXTURE_WRAP_T,GLES30.GL_REPEAT)
            GLUtils.texImage2D(GLES30.GL_TEXTURE_2D,0,bitmap,0)
            GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_2D)
            bitmap.recycle()
            ids[0]
        } catch (_:Exception) { 0 }
    }

    fun release() {
        if(textureId!=0) GLES30.glDeleteTextures(1,intArrayOf(textureId),0)
        GLES30.glDeleteProgram(program)
    }

    fun draw(flight:FlightState,view:FloatArray,projection:FloatArray) {
        Matrix.setIdentityM(modelMatrix,0)
        Matrix.rotateM(modelMatrix,0,180f+flight.headingDegrees-8f,0f,1f,0f)
        Matrix.rotateM(modelMatrix,0,Math.toDegrees(flight.roll.toDouble()).toFloat(),0f,0f,1f)
        Matrix.rotateM(modelMatrix,0,Math.toDegrees(flight.pitch.toDouble()).toFloat(),1f,0f,0f)
        Matrix.translateM(modelMatrix,0,0f,-0.10f,0f)
        Matrix.scaleM(modelMatrix,0,3.5f,3.5f,3.5f)
        render(view,projection)
    }

    fun drawCockpit(view:FloatArray,projection:FloatArray) {
        Matrix.setIdentityM(modelMatrix,0)
        Matrix.rotateM(modelMatrix,0,180f,0f,1f,0f)
        Matrix.scaleM(modelMatrix,0,2.5f,2.5f,2.5f)
        render(view,projection)
    }

    fun drawStatic(flight:FlightState,view:FloatArray,projection:FloatArray,x:Float,y:Float,z:Float,scale:Float,yaw:Float=0f) {
        Matrix.setIdentityM(modelMatrix,0)
        Matrix.rotateM(modelMatrix,0,8f-flight.headingDegrees,0f,1f,0f)
        Matrix.translateM(modelMatrix,0,0f,-flight.altitudeFeet/1150f,(flight.distanceMeters*0.075f)%8f)
        Matrix.translateM(modelMatrix,0,x,y,z)
        Matrix.rotateM(modelMatrix,0,yaw,0f,1f,0f)
        Matrix.scaleM(modelMatrix,0,scale,scale,scale)
        render(view,projection)
    }

    private fun render(view:FloatArray,projection:FloatArray) {
        GLES30.glUseProgram(program)
        Matrix.multiplyMM(viewModel,0,view,0,modelMatrix,0)
        Matrix.multiplyMM(mvp,0,projection,0,viewModel,0)
        GLES30.glUniformMatrix4fv(mvpLocation,1,false,mvp,0)
        GLES30.glUniformMatrix4fv(modelLocation,1,false,modelMatrix,0)
        positions.position(0); normals.position(0); uvs.position(0); indices.position(0)
        GLES30.glEnableVertexAttribArray(positionLocation)
        GLES30.glEnableVertexAttribArray(normalLocation)
        GLES30.glEnableVertexAttribArray(uvLocation)
        GLES30.glVertexAttribPointer(positionLocation,3,GLES30.GL_FLOAT,false,12,positions)
        GLES30.glVertexAttribPointer(normalLocation,3,GLES30.GL_FLOAT,false,12,normals)
        GLES30.glVertexAttribPointer(uvLocation,2,GLES30.GL_FLOAT,false,8,uvs)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D,textureId)
        GLES30.glUniform1i(samplerLocation,0)
        GLES30.glDrawElements(GLES30.GL_TRIANGLES,indexCount,GLES30.GL_UNSIGNED_INT,indices)
        GLES30.glDisableVertexAttribArray(uvLocation)
        GLES30.glDisableVertexAttribArray(normalLocation)
        GLES30.glDisableVertexAttribArray(positionLocation)
    }

    private fun linkProgram(vertexSource:String,fragmentSource:String):Int {
        fun compile(type:Int,source:String):Int {
            val shader=GLES30.glCreateShader(type)
            GLES30.glShaderSource(shader,source); GLES30.glCompileShader(shader)
            val status=IntArray(1); GLES30.glGetShaderiv(shader,GLES30.GL_COMPILE_STATUS,status,0)
            check(status[0]!=0) { GLES30.glGetShaderInfoLog(shader) }
            return shader
        }
        val vertex=compile(GLES30.GL_VERTEX_SHADER,vertexSource)
        val fragment=compile(GLES30.GL_FRAGMENT_SHADER,fragmentSource)
        val result=GLES30.glCreateProgram()
        GLES30.glAttachShader(result,vertex); GLES30.glAttachShader(result,fragment)
        GLES30.glLinkProgram(result)
        val status=IntArray(1); GLES30.glGetProgramiv(result,GLES30.GL_LINK_STATUS,status,0)
        check(status[0]!=0) { GLES30.glGetProgramInfoLog(result) }
        GLES30.glDeleteShader(vertex); GLES30.glDeleteShader(fragment)
        return result
    }

    companion object {
        private const val VERTEX_SHADER = """
            #version 300 es
            uniform mat4 uMvp;
            uniform mat4 uModel;
            in vec3 aPosition;
            in vec3 aNormal;
            in vec2 aUv;
            out vec3 vNormal;
            out vec2 vUv;
            void main(){
                gl_Position=uMvp*vec4(aPosition,1.0);
                vNormal=normalize(mat3(uModel)*aNormal);
                vUv=aUv;
            }
        """
        private const val FRAGMENT_SHADER = """
            #version 300 es
            precision mediump float;
            uniform sampler2D uTexture;
            in vec3 vNormal;
            in vec2 vUv;
            out vec4 outColor;
            void main(){
                vec3 lightDir=normalize(vec3(-0.42,0.82,0.38));
                float diffuse=max(dot(normalize(vNormal),lightDir),0.0);
                float illumination=0.34+0.66*diffuse;
                vec4 base=texture(uTexture,vUv);
                outColor=vec4(base.rgb*illumination,base.a);
            }
        """
    }
}
