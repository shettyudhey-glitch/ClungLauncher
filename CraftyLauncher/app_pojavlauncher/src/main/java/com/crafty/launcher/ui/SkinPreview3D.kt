package com.crafty.launcher.ui

import android.content.Context
import android.graphics.BitmapFactory
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.GLUtils
import android.opengl.Matrix
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.crafty.backend.ScopedStorageManager
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

/**
 * OpenGL ES 3D skin preview — renders a rotating Steve/Alex cuboid with the active skin.
 * Wraps GLSurfaceView for use in Jetpack Compose via AndroidView.
 */
class SkinPreviewRenderer(private val context: Context) : GLSurfaceView.Renderer {

    private var program = 0
    private var vbo = 0
    private var textureId = 0
    private var vertexCount = 0

    private val modelMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val projectionMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val tempMatrix = FloatArray(16)
    private var angle = 0f

    // Drag-controlled rotation: set externally via setRotation()
    @Volatile var dragAngleX = 0f
    @Volatile var dragAngleY = 0f
    private var useDragRotation = false

    // Steve model dimensions (in world units, 1 unit = 1 pixel at 1/16 scale)
    // Body: 8x12x4, Head: 8x8x8, Arms: 4x12x4, Legs: 4x12x4
    private val cubeMeshData = buildSteveMesh()

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0f, 0f, 0f, 0f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)

        val vertexShader = compileShader(GLES20.GL_VERTEX_SHADER, VERTEX_SHADER)
        val fragmentShader = compileShader(GLES20.GL_FRAGMENT_SHADER, FRAGMENT_SHADER)

        program = GLES20.glCreateProgram()
        GLES20.glAttachShader(program, vertexShader)
        GLES20.glAttachShader(program, fragmentShader)
        GLES20.glLinkProgram(program)

        // VBO
        val bb = ByteBuffer.allocateDirect(cubeMeshData.size * 4)
        bb.order(ByteOrder.nativeOrder())
        val vertexBuffer: FloatBuffer = bb.asFloatBuffer()
        vertexBuffer.put(cubeMeshData)
        vertexBuffer.position(0)
        vertexCount = cubeMeshData.size / 5 // x,y,z,u,v

        val buffers = IntArray(1)
        GLES20.glGenBuffers(1, buffers, 0)
        vbo = buffers[0]
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vbo)
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, cubeMeshData.size * 4, vertexBuffer, GLES20.GL_STATIC_DRAW)

        // Load skin texture
        textureId = loadSkinTexture()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        val ratio = width.toFloat() / height.toFloat()
        Matrix.perspectiveM(projectionMatrix, 0, 45f, ratio, 0.1f, 100f)
    }

    /** Set external drag rotation angles (degrees). Called from GLSurfaceView touch handler. */
    fun setRotation(x: Float, y: Float) {
        dragAngleX = x
        dragAngleY = y
        useDragRotation = true
    }

    override fun onDrawFrame(gl: GL10?) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        // Camera — closer Z so model fills the 260dp container
        Matrix.setLookAtM(viewMatrix, 0,
            0f, 2.5f, 5.5f,  // eye — closer
            0f, 2f, 0f,      // center
            0f, 1f, 0f       // up
        )

        // Rotate model — use drag rotation if available, else auto-rotate
        if (useDragRotation) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.rotateM(modelMatrix, 0, dragAngleX, 0f, 1f, 0f)
            Matrix.rotateM(modelMatrix, 0, dragAngleY, 1f, 0f, 0f)
        } else {
            angle += 1f
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.rotateM(modelMatrix, 0, angle, 0f, 1f, 0f)
        }

        // MVP
        Matrix.multiplyMM(tempMatrix, 0, viewMatrix, 0, modelMatrix, 0)
        Matrix.multiplyMM(mvpMatrix, 0, projectionMatrix, 0, tempMatrix, 0)

        GLES20.glUseProgram(program)

        val mvpHandle = GLES20.glGetUniformLocation(program, "uMVPMatrix")
        GLES20.glUniformMatrix4fv(mvpHandle, 1, false, mvpMatrix, 0)

        val texHandle = GLES20.glGetUniformLocation(program, "uTexture")
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textureId)
        GLES20.glUniform1i(texHandle, 0)

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vbo)
        val posHandle = GLES20.glGetAttribLocation(program, "aPosition")
        GLES20.glEnableVertexAttribArray(posHandle)
        GLES20.glVertexAttribPointer(posHandle, 3, GLES20.GL_FLOAT, false, 20, 0)

        val uvHandle = GLES20.glGetAttribLocation(program, "aTexCoord")
        GLES20.glEnableVertexAttribArray(uvHandle)
        GLES20.glVertexAttribPointer(uvHandle, 2, GLES20.GL_FLOAT, false, 20, 12)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)

        GLES20.glDisableVertexAttribArray(posHandle)
        GLES20.glDisableVertexAttribArray(uvHandle)
    }

    private fun loadSkinTexture(): Int {
        val skinsDir = File(ScopedStorageManager.cacheDir, "skins")
        val skinFile = skinsDir.listFiles()?.firstOrNull { it.name.endsWith(".png") }
        val bitmap = if (skinFile != null) {
            BitmapFactory.decodeFile(skinFile.absolutePath)
        } else {
            // Generate a default Steve skin (solid gray)
            val bmp = android.graphics.Bitmap.createBitmap(64, 64, android.graphics.Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(bmp)
            canvas.drawColor(android.graphics.Color.GRAY)
            bmp
        }

        val textures = IntArray(1)
        GLES20.glGenTextures(1, textures, 0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textures[0])
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_NEAREST)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_NEAREST)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bitmap, 0)
        bitmap.recycle()
        return textures[0]
    }

    private fun compileShader(type: Int, source: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, source)
        GLES20.glCompileShader(shader)
        return shader
    }

    /**
     * Build a Steve model mesh with UV mapping.
     * Returns float array: [x, y, z, u, v] per vertex.
     */
    private fun buildSteveMesh(): FloatArray {
        val verts = mutableListOf<Float>()

        // Helper: add a box face with UVs
        fun addFace(
            x0: Float, y0: Float, z0: Float,
            x1: Float, y1: Float, z1: Float,
            x2: Float, y2: Float, z2: Float,
            x3: Float, y3: Float, z3: Float,
            u0: Float, v0: Float, u1: Float, v1: Float
        ) {
            // Two triangles: 0-1-2, 0-2-3
            verts.addAll(listOf(x0,y0,z0, u0,v0))
            verts.addAll(listOf(x1,y1,z1, u1,v0))
            verts.addAll(listOf(x2,y2,z2, u1,v1))
            verts.addAll(listOf(x0,y0,z0, u0,v0))
            verts.addAll(listOf(x2,y2,z2, u1,v1))
            verts.addAll(listOf(x3,y3,z3, u0,v1))
        }

        val s = 0.0625f // 1/16 scale

        // Head (8x8x8) at y=20..28, centered on x
        // UV: head front is at (8,8) in 64x64 skin = u 0.125..0.25, v 0.125..0.25
        fun headFace(uOff: Float, vOff: Float) {
            val u0 = uOff; val v0 = vOff; val u1 = uOff + 0.125f; val v1 = vOff + 0.125f
            addFace(-4*s,20*s,-4*s, 4*s,20*s,-4*s, 4*s,28*s,-4*s, -4*s,28*s,-4*s, u0,v0,u1,v1) // front
            addFace(4*s,20*s,4*s, -4*s,20*s,4*s, -4*s,28*s,4*s, 4*s,28*s,4*s, u0,v0,u1,v1) // back
            addFace(-4*s,20*s,4*s, -4*s,20*s,-4*s, -4*s,28*s,-4*s, -4*s,28*s,4*s, u0,v0,u1,v1) // left
            addFace(4*s,20*s,-4*s, 4*s,20*s,4*s, 4*s,28*s,4*s, 4*s,28*s,-4*s, u0,v0,u1,v1) // right
            addFace(-4*s,28*s,-4*s, 4*s,28*s,-4*s, 4*s,28*s,4*s, -4*s,28*s,4*s, u0,v0,u1,v1) // top
            addFace(-4*s,20*s,4*s, 4*s,20*s,4*s, 4*s,20*s,-4*s, -4*s,20*s,-4*s, u0,v0,u1,v1) // bottom
        }

        // Body (8x12x4) at y=8..20
        fun bodyFace(uOff: Float, vOff: Float) {
            val u0 = uOff; val v0 = vOff; val u1 = uOff + 0.125f; val v1 = vOff + 0.1875f
            addFace(-4*s,8*s,-2*s, 4*s,8*s,-2*s, 4*s,20*s,-2*s, -4*s,20*s,-2*s, u0,v0,u1,v1)
            addFace(4*s,8*s,2*s, -4*s,8*s,2*s, -4*s,20*s,2*s, 4*s,20*s,2*s, u0,v0,u1,v1)
            addFace(-4*s,8*s,2*s, -4*s,8*s,-2*s, -4*s,20*s,-2*s, -4*s,20*s,2*s, u0,v0,u1,v1)
            addFace(4*s,8*s,-2*s, 4*s,8*s,2*s, 4*s,20*s,2*s, 4*s,20*s,-2*s, u0,v0,u1,v1)
            addFace(-4*s,20*s,-2*s, 4*s,20*s,-2*s, 4*s,20*s,2*s, -4*s,20*s,2*s, u0,v0,u1,v1)
            addFace(-4*s,8*s,2*s, 4*s,8*s,2*s, 4*s,8*s,-2*s, -4*s,8*s,-2*s, u0,v0,u1,v1)
        }

        // Left arm (4x12x4) at x=-6..-2, y=8..20
        fun leftArm(uOff: Float, vOff: Float) {
            val u0 = uOff; val v0 = vOff; val u1 = uOff + 0.0625f; val v1 = vOff + 0.1875f
            addFace(-6*s,8*s,-2*s, -2*s,8*s,-2*s, -2*s,20*s,-2*s, -6*s,20*s,-2*s, u0,v0,u1,v1)
            addFace(-2*s,8*s,2*s, -6*s,8*s,2*s, -6*s,20*s,2*s, -2*s,20*s,2*s, u0,v0,u1,v1)
            addFace(-6*s,8*s,2*s, -6*s,8*s,-2*s, -6*s,20*s,-2*s, -6*s,20*s,2*s, u0,v0,u1,v1)
            addFace(-2*s,8*s,-2*s, -2*s,8*s,2*s, -2*s,20*s,2*s, -2*s,20*s,-2*s, u0,v0,u1,v1)
            addFace(-6*s,20*s,-2*s, -2*s,20*s,-2*s, -2*s,20*s,2*s, -6*s,20*s,2*s, u0,v0,u1,v1)
            addFace(-6*s,8*s,2*s, -2*s,8*s,2*s, -2*s,8*s,-2*s, -6*s,8*s,-2*s, u0,v0,u1,v1)
        }

        // Right arm (4x12x4) at x=2..6, y=8..20
        fun rightArm(uOff: Float, vOff: Float) {
            val u0 = uOff; val v0 = vOff; val u1 = uOff + 0.0625f; val v1 = vOff + 0.1875f
            addFace(2*s,8*s,-2*s, 6*s,8*s,-2*s, 6*s,20*s,-2*s, 2*s,20*s,-2*s, u0,v0,u1,v1)
            addFace(6*s,8*s,2*s, 2*s,8*s,2*s, 2*s,20*s,2*s, 6*s,20*s,2*s, u0,v0,u1,v1)
            addFace(2*s,8*s,2*s, 2*s,8*s,-2*s, 2*s,20*s,-2*s, 2*s,20*s,2*s, u0,v0,u1,v1)
            addFace(6*s,8*s,-2*s, 6*s,8*s,2*s, 6*s,20*s,2*s, 6*s,20*s,-2*s, u0,v0,u1,v1)
            addFace(2*s,20*s,-2*s, 6*s,20*s,-2*s, 6*s,20*s,2*s, 2*s,20*s,2*s, u0,v0,u1,v1)
            addFace(2*s,8*s,2*s, 6*s,8*s,2*s, 6*s,8*s,-2*s, 2*s,8*s,-2*s, u0,v0,u1,v1)
        }

        // Left leg (4x12x4) at x=-4..0, y=-4..8
        fun leftLeg(uOff: Float, vOff: Float) {
            val u0 = uOff; val v0 = vOff; val u1 = uOff + 0.0625f; val v1 = vOff + 0.1875f
            addFace(-4*s,-4*s,-2*s, 0*s,-4*s,-2*s, 0*s,8*s,-2*s, -4*s,8*s,-2*s, u0,v0,u1,v1)
            addFace(0*s,-4*s,2*s, -4*s,-4*s,2*s, -4*s,8*s,2*s, 0*s,8*s,2*s, u0,v0,u1,v1)
            addFace(-4*s,-4*s,2*s, -4*s,-4*s,-2*s, -4*s,8*s,-2*s, -4*s,8*s,2*s, u0,v0,u1,v1)
            addFace(0*s,-4*s,-2*s, 0*s,-4*s,2*s, 0*s,8*s,2*s, 0*s,8*s,-2*s, u0,v0,u1,v1)
            addFace(-4*s,8*s,-2*s, 0*s,8*s,-2*s, 0*s,8*s,2*s, -4*s,8*s,2*s, u0,v0,u1,v1)
            addFace(-4*s,-4*s,2*s, 0*s,-4*s,2*s, 0*s,-4*s,-2*s, -4*s,-4*s,-2*s, u0,v0,u1,v1)
        }

        // Right leg (4x12x4) at x=0..4, y=-4..8
        fun rightLeg(uOff: Float, vOff: Float) {
            val u0 = uOff; val v0 = vOff; val u1 = uOff + 0.0625f; val v1 = vOff + 0.1875f
            addFace(0*s,-4*s,-2*s, 4*s,-4*s,-2*s, 4*s,8*s,-2*s, 0*s,8*s,-2*s, u0,v0,u1,v1)
            addFace(4*s,-4*s,2*s, 0*s,-4*s,2*s, 0*s,8*s,2*s, 4*s,8*s,2*s, u0,v0,u1,v1)
            addFace(0*s,-4*s,2*s, 0*s,-4*s,-2*s, 0*s,8*s,-2*s, 0*s,8*s,2*s, u0,v0,u1,v1)
            addFace(4*s,-4*s,-2*s, 4*s,-4*s,2*s, 4*s,8*s,2*s, 4*s,8*s,-2*s, u0,v0,u1,v1)
            addFace(0*s,8*s,-2*s, 4*s,8*s,-2*s, 4*s,8*s,2*s, 0*s,8*s,2*s, u0,v0,u1,v1)
            addFace(0*s,-4*s,2*s, 4*s,-4*s,2*s, 4*s,-4*s,-2*s, 0*s,-4*s,-2*s, u0,v0,u1,v1)
        }

        // Skin UV regions (64x64 layout):
        // Head front: (8,8) -> UV (0.125, 0.875)
        // Body front: (20,20) -> UV (0.3125, 0.6875)
        // Right arm front: (44,20) -> UV (0.6875, 0.6875)
        // Left arm front: (36,52) -> UV (0.5625, 0.1875)
        // Right leg front: (4,20) -> UV (0.0625, 0.6875)
        // Left leg front: (20,52) -> UV (0.3125, 0.1875)
        headFace(0.125f, 0.875f - 0.125f)
        bodyFace(0.3125f, 0.6875f - 0.1875f)
        rightArm(0.6875f, 0.6875f - 0.1875f)
        leftArm(0.5625f, 0.1875f - 0.1875f)
        rightLeg(0.0625f, 0.6875f - 0.1875f)
        leftLeg(0.3125f, 0.1875f - 0.1875f)

        return verts.toFloatArray()
    }

    companion object {
        private const val VERTEX_SHADER = """
            uniform mat4 uMVPMatrix;
            attribute vec4 aPosition;
            attribute vec2 aTexCoord;
            varying vec2 vTexCoord;
            void main() {
                gl_Position = uMVPMatrix * aPosition;
                vTexCoord = aTexCoord;
            }
        """
        private const val FRAGMENT_SHADER = """
            precision mediump float;
            uniform sampler2D uTexture;
            varying vec2 vTexCoord;
            void main() {
                gl_FragColor = texture2D(uTexture, vTexCoord);
            }
        """
    }
}

/**
 * Composable wrapper for the 3D skin preview.
 * Shows a rotating Steve/Alex model with the active skin texture.
 */
@Composable
fun SkinPreview3D(modifier: Modifier = Modifier) {
    val rotXState = remember { mutableFloatStateOf(0f) }
    val rotYState = remember { mutableFloatStateOf(0f) }
    val rendererState = remember { mutableStateOf<SkinPreviewRenderer?>(null) }

    // When drag rotation changes, push to renderer
    LaunchedEffect(rotXState.floatValue, rotYState.floatValue) {
        rendererState.value?.setRotation(rotXState.floatValue, rotYState.floatValue)
    }

    AndroidView(
        factory = { ctx ->
            GLSurfaceView(ctx).apply {
                setEGLContextClientVersion(2)
                val r = SkinPreviewRenderer(ctx)
                rendererState.value = r
                setRenderer(r)
                renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                setOnTouchListener { _, event ->
                    when (event.action) {
                        android.view.MotionEvent.ACTION_DOWN -> true
                        android.view.MotionEvent.ACTION_MOVE -> {
                            rotXState.floatValue += event.x * 0.5f
                            rotYState.floatValue += event.y * 0.5f
                            true
                        }
                        else -> false
                    }
                }
            }
        },
        modifier = modifier
    )
}
