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
import org.json.JSONArray
import org.json.JSONObject

/**
 * GLB 2.0 static-scene renderer.
 *
 * Unlike the former first-mesh/first-primitive loader, this traverses the selected
 * glTF scene graph and renders every triangle primitive with its node transform,
 * material base colour and embedded base-colour texture.
 */
class GlbModel(context: Context, assetPath: String) {
    private data class Part(
        val positions: FloatBuffer,
        val normals: FloatBuffer,
        val uvs: FloatBuffer,
        val indices: IntBuffer,
        val indexCount: Int,
        val texture: Int,
        val colour: FloatArray,
        val nodeMatrix: FloatArray
    )

    private val parts: List<Part>
    private val program: Int
    private val positionLocation: Int
    private val normalLocation: Int
    private val uvLocation: Int
    private val mvpLocation: Int
    private val modelLocation: Int
    private val samplerLocation: Int
    private val colourLocation: Int
    private val hasTextureLocation: Int
    private val modelMatrix = FloatArray(16)
    private val viewModel = FloatArray(16)
    private val mvp = FloatArray(16)

    init {
        val bytes = context.assets.open(assetPath).use { it.readBytes() }
        require(bytes.size >= 20) { "GLB is truncated: $assetPath" }
        val glb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        require(glb.int == 0x46546C67) { "Invalid GLB magic: $assetPath" }
        require(glb.int == 2) { "Only glTF 2.0 is supported: $assetPath" }
        val totalLength = glb.int
        require(totalLength <= bytes.size && totalLength >= 20) { "Invalid GLB declared length: $assetPath" }

        var jsonText = ""
        var binary: ByteBuffer? = null
        while (glb.position() + 8 <= totalLength) {
            val length = glb.int
            val type = glb.int
            require(length >= 0 && glb.position().toLong() + length <= totalLength.toLong()) {
                "Invalid GLB chunk length: $assetPath"
            }
            val chunk = ByteArray(length)
            glb.get(chunk)
            when (type) {
                0x4E4F534A -> jsonText = String(chunk, Charsets.UTF_8).trimEnd(' ', '\u0000')
                0x004E4942 -> binary = ByteBuffer.wrap(chunk).order(ByteOrder.LITTLE_ENDIAN)
            }
        }
        require(jsonText.isNotBlank()) { "GLB JSON chunk is missing: $assetPath" }
        val json = JSONObject(jsonText)
        val bin = binary ?: error("GLB binary chunk is missing: $assetPath")
        val views = json.optJSONArray("bufferViews") ?: JSONArray()
        val accessors = json.optJSONArray("accessors") ?: JSONArray()
        val meshes = json.optJSONArray("meshes") ?: JSONArray()
        require(meshes.length() > 0) { "GLB contains no meshes: $assetPath" }

        fun accessorFloats(index: Int, expectedComponents: Int): FloatArray {
            val accessor = accessors.getJSONObject(index)
            val count = accessor.getInt("count")
            val type = accessor.getString("type")
            val components = when (type) {
                "SCALAR" -> 1; "VEC2" -> 2; "VEC3" -> 3; "VEC4" -> 4
                else -> error("Unsupported accessor type $type in $assetPath")
            }
            require(components == expectedComponents) { "Unexpected accessor component count in $assetPath" }
            val out = FloatArray(count * components)
            val viewIndex = accessor.optInt("bufferView", -1)
            if (viewIndex < 0) return out
            val view = views.getJSONObject(viewIndex)
            val componentType = accessor.getInt("componentType")
            val bytesPerComponent = when (componentType) {
                5120, 5121 -> 1; 5122, 5123 -> 2; 5125, 5126 -> 4
                else -> error("Unsupported accessor component type $componentType in $assetPath")
            }
            val stride = view.optInt("byteStride", components * bytesPerComponent)
            val base = view.optInt("byteOffset", 0) + accessor.optInt("byteOffset", 0)
            val normalized = accessor.optBoolean("normalized", false)
            val data = bin.duplicate().order(ByteOrder.LITTLE_ENDIAN)
            for (i in 0 until count) for (j in 0 until components) {
                val offset = base + i * stride + j * bytesPerComponent
                val raw = when (componentType) {
                    5120 -> data.get(offset).toInt().toByte().toFloat().let { if (normalized) (it / 127f).coerceAtLeast(-1f) else it }
                    5121 -> (data.get(offset).toInt() and 255).toFloat().let { if (normalized) it / 255f else it }
                    5122 -> data.getShort(offset).toFloat().let { if (normalized) (it / 32767f).coerceAtLeast(-1f) else it }
                    5123 -> (data.getShort(offset).toInt() and 65535).toFloat().let { if (normalized) it / 65535f else it }
                    5125 -> (data.getInt(offset).toLong() and 0xffffffffL).toFloat()
                    5126 -> data.getFloat(offset)
                    else -> 0f
                }
                out[i * components + j] = raw
            }
            return out
        }

        fun accessorIndices(index: Int, vertexCount: Int): IntArray {
            val accessor = accessors.getJSONObject(index)
            require(accessor.getString("type") == "SCALAR") { "Index accessor must be SCALAR" }
            val count = accessor.getInt("count")
            val view = views.getJSONObject(accessor.getInt("bufferView"))
            val componentType = accessor.getInt("componentType")
            val base = view.optInt("byteOffset", 0) + accessor.optInt("byteOffset", 0)
            val data = bin.duplicate().order(ByteOrder.LITTLE_ENDIAN)
            val out = IntArray(count)
            for (i in 0 until count) {
                out[i] = when (componentType) {
                    5121 -> data.get(base + i).toInt() and 255
                    5123 -> data.getShort(base + i * 2).toInt() and 65535
                    5125 -> data.getInt(base + i * 4)
                    else -> error("Unsupported index component type $componentType in $assetPath")
                }
                require(out[i] in 0 until vertexCount) { "Mesh index outside vertex range in $assetPath" }
            }
            return out
        }

        fun embeddedTexture(materialIndex: Int): Int {
            return try {
                val materials = json.optJSONArray("materials") ?: return 0
                val material = materials.getJSONObject(materialIndex)
                val pbr = material.optJSONObject("pbrMetallicRoughness") ?: return 0
                val textureIndex = pbr.optJSONObject("baseColorTexture")?.optInt("index", -1) ?: -1
                if (textureIndex < 0) return 0
                val texture = json.getJSONArray("textures").getJSONObject(textureIndex)
                val image = json.getJSONArray("images").getJSONObject(texture.getInt("source"))
                val imageBytes: ByteArray = if (image.has("bufferView")) {
                    val view = views.getJSONObject(image.getInt("bufferView"))
                    val start = view.optInt("byteOffset", 0)
                    ByteArray(view.getInt("byteLength")).also { out ->
                        val copy = bin.duplicate()
                        copy.position(start); copy.get(out)
                    }
                } else {
                    val uri = image.optString("uri", "")
                    if (!uri.startsWith("data:")) return 0
                    val encoded = uri.substringAfter("base64,", "")
                    android.util.Base64.decode(encoded, android.util.Base64.DEFAULT)
                }
                val bitmap = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size) ?: return 0
                val ids = IntArray(1)
                GLES30.glGenTextures(1, ids, 0)
                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, ids[0])
                GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR_MIPMAP_LINEAR)
                GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
                GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_REPEAT)
                GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_REPEAT)
                GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, bitmap, 0)
                GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_2D)
                bitmap.recycle()
                ids[0]
            } catch (_: Exception) { 0 }
        }

        fun materialColour(materialIndex: Int): FloatArray {
            val materials = json.optJSONArray("materials") ?: return floatArrayOf(1f, 1f, 1f, 1f)
            val pbr = materials.optJSONObject(materialIndex)?.optJSONObject("pbrMetallicRoughness")
            val factor = pbr?.optJSONArray("baseColorFactor") ?: return floatArrayOf(1f, 1f, 1f, 1f)
            return FloatArray(4) { i -> factor.optDouble(i, 1.0).toFloat() }
        }

        fun identity(): FloatArray = FloatArray(16).also { Matrix.setIdentityM(it, 0) }
        fun nodeTransform(node: JSONObject): FloatArray {
            val matrix = node.optJSONArray("matrix")
            if (matrix != null && matrix.length() == 16) return FloatArray(16) { matrix.getDouble(it).toFloat() }
            val translation = node.optJSONArray("translation")
            val rotation = node.optJSONArray("rotation")
            val scale = node.optJSONArray("scale")
            val t = FloatArray(3) { translation?.optDouble(it, 0.0)?.toFloat() ?: 0f }
            val q = FloatArray(4) { rotation?.optDouble(it, if (it == 3) 1.0 else 0.0)?.toFloat() ?: if (it == 3) 1f else 0f }
            val s = FloatArray(3) { scale?.optDouble(it, 1.0)?.toFloat() ?: 1f }
            val out = identity()
            Matrix.translateM(out, 0, t[0], t[1], t[2])
            val qx=q[0]; val qy=q[1]; val qz=q[2]; val qw=q[3]
            val rotationMatrix = identity()
            rotationMatrix[0]=1f-2f*(qy*qy+qz*qz); rotationMatrix[1]=2f*(qx*qy+qz*qw); rotationMatrix[2]=2f*(qx*qz-qy*qw)
            rotationMatrix[4]=2f*(qx*qy-qz*qw); rotationMatrix[5]=1f-2f*(qx*qx+qz*qz); rotationMatrix[6]=2f*(qy*qz+qx*qw)
            rotationMatrix[8]=2f*(qx*qz+qy*qw); rotationMatrix[9]=2f*(qy*qz-qx*qw); rotationMatrix[10]=1f-2f*(qx*qx+qy*qy)
            Matrix.multiplyMM(out, 0, out, 0, rotationMatrix, 0)
            Matrix.scaleM(out, 0, s[0], s[1], s[2])
            return out
        }

        val partList = ArrayList<Part>()
        fun addMesh(meshIndex: Int, world: FloatArray) {
            val mesh = meshes.getJSONObject(meshIndex)
            val primitives = mesh.getJSONArray("primitives")
            for (primitiveIndex in 0 until primitives.length()) {
                val primitive = primitives.getJSONObject(primitiveIndex)
                require(primitive.optInt("mode", 4) == 4) { "Only TRIANGLES primitives are supported in $assetPath" }
                val attributes = primitive.getJSONObject("attributes")
                val pos = accessorFloats(attributes.getInt("POSITION"), 3)
                val vertexCount = pos.size / 3
                val norm = if (attributes.has("NORMAL")) accessorFloats(attributes.getInt("NORMAL"), 3) else FloatArray(pos.size) { 0f }.also { a ->
                    for (i in 1 until a.size step 3) a[i] = 1f
                }
                val uv = if (attributes.has("TEXCOORD_0")) accessorFloats(attributes.getInt("TEXCOORD_0"), 2) else FloatArray(vertexCount * 2)
                val idx = if (primitive.has("indices")) accessorIndices(primitive.getInt("indices"), vertexCount) else IntArray(vertexCount) { it }
                require(idx.size % 3 == 0) { "Triangle index count is not divisible by 3 in $assetPath" }
                val materialIndex = primitive.optInt("material", -1)
                val texture = if (materialIndex >= 0) embeddedTexture(materialIndex) else 0
                val colour = if (materialIndex >= 0) materialColour(materialIndex) else floatArrayOf(1f, 1f, 1f, 1f)
                fun floatBuffer(values: FloatArray): FloatBuffer =
                    ByteBuffer.allocateDirect(values.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply { put(values); position(0) }
                val indexBuffer = ByteBuffer.allocateDirect(idx.size * 4).order(ByteOrder.nativeOrder()).asIntBuffer().apply { put(idx); position(0) }
                partList.add(Part(floatBuffer(pos), floatBuffer(norm), floatBuffer(uv), indexBuffer, idx.size, texture, colour, world.copyOf()))
            }
        }

        val nodes = json.optJSONArray("nodes") ?: JSONArray()
        val visited = HashSet<Int>()
        fun visitNode(nodeIndex: Int, parent: FloatArray) {
            require(nodeIndex in 0 until nodes.length()) { "Invalid glTF node index in $assetPath" }
            require(visited.add(nodeIndex)) { "Cycle or shared node in glTF scene graph: $assetPath" }
            val node = nodes.getJSONObject(nodeIndex)
            val local = nodeTransform(node)
            val world = FloatArray(16)
            Matrix.multiplyMM(world, 0, parent, 0, local, 0)
            if (node.has("mesh")) addMesh(node.getInt("mesh"), world)
            val children = node.optJSONArray("children") ?: JSONArray()
            for (i in 0 until children.length()) visitNode(children.getInt(i), world)
            visited.remove(nodeIndex)
        }
        val scenes = json.optJSONArray("scenes")
        if (nodes.length() > 0 && scenes != null && scenes.length() > 0) {
            val sceneIndex = json.optInt("scene", 0).coerceIn(0, scenes.length() - 1)
            val roots = scenes.getJSONObject(sceneIndex).optJSONArray("nodes") ?: JSONArray()
            for (i in 0 until roots.length()) visitNode(roots.getInt(i), identity())
        } else {
            for (i in 0 until meshes.length()) addMesh(i, identity())
        }
        require(partList.isNotEmpty()) { "No renderable triangle primitives found in $assetPath" }
        parts = partList

        program = linkProgram(VERTEX_SHADER, FRAGMENT_SHADER)
        positionLocation = GLES30.glGetAttribLocation(program, "aPosition")
        normalLocation = GLES30.glGetAttribLocation(program, "aNormal")
        uvLocation = GLES30.glGetAttribLocation(program, "aUv")
        mvpLocation = GLES30.glGetUniformLocation(program, "uMvp")
        modelLocation = GLES30.glGetUniformLocation(program, "uModel")
        samplerLocation = GLES30.glGetUniformLocation(program, "uTexture")
        colourLocation = GLES30.glGetUniformLocation(program, "uBaseColor")
        hasTextureLocation = GLES30.glGetUniformLocation(program, "uHasTexture")
    }

    private fun linkProgram(vertexSource: String, fragmentSource: String): Int {
        fun compile(type: Int, source: String): Int {
            val shader = GLES30.glCreateShader(type)
            GLES30.glShaderSource(shader, source)
            GLES30.glCompileShader(shader)
            val status = IntArray(1)
            GLES30.glGetShaderiv(shader, GLES30.GL_COMPILE_STATUS, status, 0)
            check(status[0] != 0) { "GLB shader compile failed: " + GLES30.glGetShaderInfoLog(shader) }
            return shader
        }
        val vertex = compile(GLES30.GL_VERTEX_SHADER, vertexSource)
        val fragment = compile(GLES30.GL_FRAGMENT_SHADER, fragmentSource)
        val result = GLES30.glCreateProgram()
        GLES30.glAttachShader(result, vertex); GLES30.glAttachShader(result, fragment)
        GLES30.glLinkProgram(result)
        val status = IntArray(1)
        GLES30.glGetProgramiv(result, GLES30.GL_LINK_STATUS, status, 0)
        check(status[0] != 0) { "GLB shader link failed: " + GLES30.glGetProgramInfoLog(result) }
        GLES30.glDeleteShader(vertex); GLES30.glDeleteShader(fragment)
        return result
    }

    fun release() {
        parts.map { it.texture }.filter { it != 0 }.distinct().forEach { GLES30.glDeleteTextures(1, intArrayOf(it), 0) }
        GLES30.glDeleteProgram(program)
    }

    fun draw(flight: FlightState, view: FloatArray, projection: FloatArray) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.rotateM(modelMatrix, 0, 180f, 0f, 1f, 0f)
        Matrix.rotateM(modelMatrix, 0, Math.toDegrees(flight.roll.toDouble()).toFloat(), 0f, 0f, 1f)
        Matrix.rotateM(modelMatrix, 0, Math.toDegrees(flight.pitch.toDouble()).toFloat(), 1f, 0f, 0f)
        Matrix.translateM(modelMatrix, 0, 0f, -0.10f, 0f)
        Matrix.scaleM(modelMatrix, 0, 3.5f, 3.5f, 3.5f)
        render(view, projection)
    }

    fun drawCockpit(view: FloatArray, projection: FloatArray) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.rotateM(modelMatrix, 0, 180f, 0f, 1f, 0f)
        Matrix.scaleM(modelMatrix, 0, 2.5f, 2.5f, 2.5f)
        render(view, projection)
    }

    fun drawStatic(flight: FlightState, view: FloatArray, projection: FloatArray, x: Float, y: Float, z: Float, scale: Float, yaw: Float = 0f) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.rotateM(modelMatrix, 0, 8f - flight.headingDegrees, 0f, 1f, 0f)
        Matrix.translateM(modelMatrix, 0, 0f, -flight.altitudeFeet / 1150f, (flight.distanceMeters * 0.075f) % 8f)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        Matrix.rotateM(modelMatrix, 0, yaw, 0f, 1f, 0f)
        Matrix.scaleM(modelMatrix, 0, scale, scale, scale)
        render(view, projection)
    }

    private fun render(view: FloatArray, projection: FloatArray) {
        GLES30.glUseProgram(program)
        GLES30.glEnableVertexAttribArray(positionLocation)
        GLES30.glEnableVertexAttribArray(normalLocation)
        GLES30.glEnableVertexAttribArray(uvLocation)
        for (part in parts) {
            val temp = FloatArray(16)
            Matrix.multiplyMM(temp, 0, modelMatrix, 0, part.nodeMatrix, 0)
            Matrix.multiplyMM(viewModel, 0, view, 0, temp, 0)
            Matrix.multiplyMM(mvp, 0, projection, 0, viewModel, 0)
            GLES30.glUniformMatrix4fv(mvpLocation, 1, false, mvp, 0)
            GLES30.glUniformMatrix4fv(modelLocation, 1, false, viewModel, 0)
            part.positions.position(0); part.normals.position(0); part.uvs.position(0); part.indices.position(0)
            GLES30.glVertexAttribPointer(positionLocation, 3, GLES30.GL_FLOAT, false, 12, part.positions)
            GLES30.glVertexAttribPointer(normalLocation, 3, GLES30.GL_FLOAT, false, 12, part.normals)
            GLES30.glVertexAttribPointer(uvLocation, 2, GLES30.GL_FLOAT, false, 8, part.uvs)
            GLES30.glUniform4fv(colourLocation, 1, part.colour, 0)
            GLES30.glUniform1i(hasTextureLocation, if (part.texture != 0) 1 else 0)
            GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, part.texture)
            GLES30.glUniform1i(samplerLocation, 0)
            GLES30.glDrawElements(GLES30.GL_TRIANGLES, part.indexCount, GLES30.GL_UNSIGNED_INT, part.indices)
        }
        GLES30.glDisableVertexAttribArray(uvLocation)
        GLES30.glDisableVertexAttribArray(normalLocation)
        GLES30.glDisableVertexAttribArray(positionLocation)
    }

    private companion object {
        const val VERTEX_SHADER = """
            #version 300 es
            uniform mat4 uMvp;
            uniform mat4 uModel;
            in vec3 aPosition;
            in vec3 aNormal;
            in vec2 aUv;
            out vec3 vNormal;
            out vec2 vUv;
            void main() {
                gl_Position = uMvp * vec4(aPosition, 1.0);
                vNormal = normalize(mat3(uModel) * aNormal);
                vUv = aUv;
            }
        """
        const val FRAGMENT_SHADER = """
            #version 300 es
            precision mediump float;
            uniform sampler2D uTexture;
            uniform vec4 uBaseColor;
            uniform int uHasTexture;
            in vec3 vNormal;
            in vec2 vUv;
            out vec4 outColor;
            void main() {
                vec3 lightDir = normalize(vec3(-0.42, 0.82, 0.38));
                float diffuse = max(dot(normalize(vNormal), lightDir), 0.0);
                float illumination = 0.34 + 0.66 * diffuse;
                vec4 texel = uHasTexture == 1 ? texture(uTexture, vUv) : vec4(1.0);
                outColor = vec4(texel.rgb * uBaseColor.rgb * illumination, texel.a * uBaseColor.a);
            }
        """
    }
}
