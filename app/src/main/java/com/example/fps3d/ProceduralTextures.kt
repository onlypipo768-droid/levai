package com.example.fps3d

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.opengl.GLES20
import android.opengl.GLUtils

/**
 * Lightweight 128x128 procedural textures for the clean flat gray square arena (zero heavy memory
 * or slow mipmap startup overhead — tuned for instant loading & locked 60 FPS on Realme C55).
 */
class ProceduralTextures {
    val grayFloorTex: Int
    val grayWallTex: Int

    init {
        grayFloorTex = uploadTexture(makeGrayGrid(base = 128, line = 104, border = 148))
        grayWallTex = uploadTexture(makeGrayGrid(base = 142, line = 122, border = 112))
    }

    private fun uploadTexture(bitmap: Bitmap): Int {
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        val id = ids[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, id)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_REPEAT)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_REPEAT)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bitmap, 0)
        bitmap.recycle()
        return id
    }

    private fun makeGrayGrid(base: Int, line: Int, border: Int): Bitmap {
        val size = 128
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(base, base + 2, base + 6))
        val p = Paint()
        p.color = Color.rgb(line, line + 2, line + 6)
        p.strokeWidth = 2f
        c.drawLine(0f, 64f, size.toFloat(), 64f, p)
        c.drawLine(64f, 0f, 64f, size.toFloat(), p)
        p.color = Color.rgb(border, border + 2, border + 5)
        p.strokeWidth = 4f
        c.drawLine(0f, 0f, size.toFloat(), 0f, p)
        c.drawLine(0f, 0f, 0f, size.toFloat(), p)
        return bmp
    }
}
