package com.example.fps3d

import android.opengl.GLES20
import android.opengl.Matrix
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

data class Vec3(var x: Float = 0f, var y: Float = 0f, var z: Float = 0f) {
    fun copyFrom(o: Vec3) {
        x = o.x; y = o.y; z = o.z
    }
    fun set(nx: Float, ny: Float, nz: Float) {
        x = nx; y = ny; z = nz
    }
    fun length(): Float = hypot(hypot(x, y), z)
    fun normalize(): Vec3 {
        val l = length().coerceAtLeast(1e-6f)
        x /= l; y /= l; z /= l
        return this
    }
    operator fun minus(o: Vec3) = Vec3(x - o.x, y - o.y, z - o.z)
    operator fun plus(o: Vec3) = Vec3(x + o.x, y + o.y, z + o.z)
    operator fun times(s: Float) = Vec3(x * s, y * s, z * s)
}

/**
 * Simple vertex-interleaved GL mesh:
 * pos (3) + normal (3) + uv (2) + color (4) = 12 floats (48 bytes) per vertex.
 */
class GlMesh(data: FloatArray, val drawMode: Int = GLES20.GL_TRIANGLES) {
    val vertexCount: Int = data.size / FLOATS_PER_VERTEX
    val buffer: FloatBuffer = ByteBuffer.allocateDirect(data.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            put(data)
            position(0)
        }

    fun bindAndDraw(
        posLoc: Int,
        normalLoc: Int,
        uvLoc: Int,
        colorLoc: Int,
    ) {
        if (posLoc < 0 || vertexCount <= 0) return
        val stride = FLOATS_PER_VERTEX * 4
        buffer.position(0)
        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glVertexAttribPointer(posLoc, 3, GLES20.GL_FLOAT, false, stride, buffer)

        if (normalLoc >= 0) {
            buffer.position(3)
            GLES20.glEnableVertexAttribArray(normalLoc)
            GLES20.glVertexAttribPointer(normalLoc, 3, GLES20.GL_FLOAT, false, stride, buffer)
        }
        if (uvLoc >= 0) {
            buffer.position(6)
            GLES20.glEnableVertexAttribArray(uvLoc)
            GLES20.glVertexAttribPointer(uvLoc, 2, GLES20.GL_FLOAT, false, stride, buffer)
        }
        if (colorLoc >= 0) {
            buffer.position(8)
            GLES20.glEnableVertexAttribArray(colorLoc)
            GLES20.glVertexAttribPointer(colorLoc, 4, GLES20.GL_FLOAT, false, stride, buffer)
        }

        GLES20.glDrawArrays(drawMode, 0, vertexCount)

        GLES20.glDisableVertexAttribArray(posLoc)
        if (normalLoc >= 0) GLES20.glDisableVertexAttribArray(normalLoc)
        if (uvLoc >= 0) GLES20.glDisableVertexAttribArray(uvLoc)
        if (colorLoc >= 0) GLES20.glDisableVertexAttribArray(colorLoc)
    }

    companion object {
        const val FLOATS_PER_VERTEX = 12
    }
}

/**
 * Fluent procedural 3D geometry builder for guns, hands, ice crystals, ruins, and characters.
 */
class MeshBuilder {
    private var floats = FloatArray(1024)
    private var count = 0

    private fun ensure(extra: Int) {
        if (count + extra > floats.size) {
            floats = floats.copyOf(maxOf(floats.size * 2, count + extra + 256))
        }
    }

    fun vertex(
        x: Float, y: Float, z: Float,
        nx: Float, ny: Float, nz: Float,
        u: Float, v: Float,
        r: Float, g: Float, b: Float, a: Float = 1f,
    ) {
        ensure(12)
        val i = count
        floats[i] = x; floats[i + 1] = y; floats[i + 2] = z
        floats[i + 3] = nx; floats[i + 4] = ny; floats[i + 5] = nz
        floats[i + 6] = u; floats[i + 7] = v
        floats[i + 8] = r; floats[i + 9] = g; floats[i + 10] = b; floats[i + 11] = a
        count += 12
    }

    fun tri(
        ax: Float, ay: Float, az: Float,
        bx: Float, by: Float, bz: Float,
        cx: Float, cy: Float, cz: Float,
        r: Float, g: Float, b: Float, a: Float = 1f,
        au: Float = 0f, av: Float = 0f,
        bu: Float = 1f, bv: Float = 0f,
        cu: Float = 0.5f, cv: Float = 1f,
    ) {
        val ux = bx - ax; val uy = by - ay; val uz = bz - az
        val vx = cx - ax; val vy = cy - ay; val vz = cz - az
        var nx = uy * vz - uz * vy
        var ny = uz * vx - ux * vz
        var nz = ux * vy - uy * vx
        val len = hypot(hypot(nx, ny), nz).coerceAtLeast(1e-6f)
        nx /= len; ny /= len; nz /= len
        vertex(ax, ay, az, nx, ny, nz, au, av, r, g, b, a)
        vertex(bx, by, bz, nx, ny, nz, bu, bv, r, g, b, a)
        vertex(cx, cy, cz, nx, ny, nz, cu, cv, r, g, b, a)
    }

    fun quad(
        ax: Float, ay: Float, az: Float,
        bx: Float, by: Float, bz: Float,
        cx: Float, cy: Float, cz: Float,
        dx: Float, dy: Float, dz: Float,
        r: Float, g: Float, b: Float, a: Float = 1f,
        uScale: Float = 1f, vScale: Float = 1f,
    ) {
        tri(ax, ay, az, bx, by, bz, cx, cy, cz, r, g, b, a, 0f, 0f, uScale, 0f, uScale, vScale)
        tri(ax, ay, az, cx, cy, cz, dx, dy, dz, r, g, b, a, 0f, 0f, uScale, vScale, 0f, vScale)
    }

    fun box(
        cx: Float, cy: Float, cz: Float,
        sx: Float, sy: Float, sz: Float,
        r: Float, g: Float, b: Float, a: Float = 1f,
        uvScale: Float = 1f,
        tilePerMeter: Boolean = false,
    ) {
        val hx = sx * 0.5f; val hy = sy * 0.5f; val hz = sz * 0.5f
        val x0 = cx - hx; val x1 = cx + hx
        val y0 = cy - hy; val y1 = cy + hy
        val z0 = cz - hz; val z1 = cz + hz
        val ux = if (tilePerMeter) sx * uvScale else uvScale
        val uy = if (tilePerMeter) sy * uvScale else uvScale
        val uz = if (tilePerMeter) sz * uvScale else uvScale
        // +Z front
        quad(x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, r, g, b, a, ux, uy)
        // -Z back
        quad(x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, r, g, b, a, ux, uy)
        // +X right
        quad(x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, r, g, b, a, uz, uy)
        // -X left
        quad(x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, r, g, b, a, uz, uy)
        // +Y top
        quad(x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, r, g, b, a, ux, uz)
        // -Y bottom
        quad(x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, r, g, b, a, ux, uz)
    }

    /**
     * Adds a cylinder along the Z axis (ideal for gun barrels, buffer tubes, suppressor, scope rings).
     */
    fun cylinderZ(
        cx: Float, cy: Float, z0: Float, z1: Float,
        radius0: Float, radius1: Float,
        segments: Int,
        r: Float, g: Float, b: Float, a: Float = 1f,
    ) {
        val step = (Math.PI * 2.0 / segments).toFloat()
        for (i in 0 until segments) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val u0 = i.toFloat() / segments
            val u1 = (i + 1).toFloat() / segments
            quad(
                cx + c0 * radius0, cy + s0 * radius0, z0,
                cx + c1 * radius0, cy + s1 * radius0, z0,
                cx + c1 * radius1, cy + s1 * radius1, z1,
                cx + c0 * radius1, cy + s0 * radius1, z1,
                r, g, b, a,
                uScale = u1 - u0, vScale = 1f,
            )
            // Caps
            if (radius0 > 0.001f) {
                tri(cx, cy, z0, cx + c1 * radius0, cy + s1 * radius0, z0, cx + c0 * radius0, cy + s0 * radius0, z0, r, g, b, a)
            }
            if (radius1 > 0.001f) {
                tri(cx, cy, z1, cx + c0 * radius1, cy + s0 * radius1, z1, cx + c1 * radius1, cy + s1 * radius1, z1, r, g, b, a)
            }
        }
    }

    /**
     * Adds a sharp faceted ice crystal spike erupting from base toward tip!
     */
    fun crystalSpike(
        base: Vec3,
        dir: Vec3,
        length: Float,
        radius: Float,
        r: Float, g: Float, b: Float, a: Float = 0.92f,
        sides: Int = 5,
    ) {
        val d = Vec3(dir.x, dir.y, dir.z).normalize()
        val upRef = if (kotlin.math.abs(d.y) < 0.85f) Vec3(0f, 1f, 0f) else Vec3(1f, 0f, 0f)
        // tangent = normalize(d x upRef)
        val tx = d.y * upRef.z - d.z * upRef.y
        val ty = d.z * upRef.x - d.x * upRef.z
        val tz = d.x * upRef.y - d.y * upRef.x
        val t = Vec3(tx, ty, tz).normalize()
        // bitangent = d x t
        val bx = d.y * t.z - d.z * t.y
        val by = d.z * t.x - d.x * t.z
        val bz = d.x * t.y - d.y * t.x

        val tip = base + d * length
        val step = (Math.PI * 2.0 / sides).toFloat()
        for (i in 0 until sides) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val p0x = base.x + (t.x * cos(a0) + bx * sin(a0)) * radius
            val p0y = base.y + (t.y * cos(a0) + by * sin(a0)) * radius
            val p0z = base.z + (t.z * cos(a0) + bz * sin(a0)) * radius

            val p1x = base.x + (t.x * cos(a1) + bx * sin(a1)) * radius
            val p1y = base.y + (t.y * cos(a1) + by * sin(a1)) * radius
            val p1z = base.z + (t.z * cos(a1) + bz * sin(a1)) * radius

            // Slightly brighter facet toward crystal tip for faceted shimmer
            val shade = 0.88f + 0.12f * (i % 2)
            tri(p0x, p0y, p0z, p1x, p1y, p1z, tip.x, tip.y, tip.z, r * shade, g * shade, b, a)
        }
    }

    /**
     * Adds an oriented cylinder/limb between any two 3D points (perfect for hands/arms/legs).
     */
    fun limb(
        start: Vec3, end: Vec3,
        radius0: Float, radius1: Float,
        sides: Int,
        r: Float, g: Float, b: Float, a: Float = 1f,
    ) {
        val axis = end - start
        val len = axis.length()
        if (len < 1e-5f) return
        val d = Vec3(axis.x / len, axis.y / len, axis.z / len)
        val upRef = if (kotlin.math.abs(d.y) < 0.85f) Vec3(0f, 1f, 0f) else Vec3(1f, 0f, 0f)
        val t = Vec3(
            d.y * upRef.z - d.z * upRef.y,
            d.z * upRef.x - d.x * upRef.z,
            d.x * upRef.y - d.y * upRef.x,
        ).normalize()
        val bv = Vec3(
            d.y * t.z - d.z * t.y,
            d.z * t.x - d.x * t.z,
            d.x * t.y - d.y * t.x,
        )
        val step = (Math.PI * 2.0 / sides).toFloat()
        for (i in 0 until sides) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val ca0 = cos(a0); val sa0 = sin(a0)
            val ca1 = cos(a1); val sa1 = sin(a1)
            val p0x = start.x + (t.x * ca0 + bv.x * sa0) * radius0
            val p0y = start.y + (t.y * ca0 + bv.y * sa0) * radius0
            val p0z = start.z + (t.z * ca0 + bv.z * sa0) * radius0

            val p1x = start.x + (t.x * ca1 + bv.x * sa1) * radius0
            val p1y = start.y + (t.y * ca1 + bv.y * sa1) * radius0
            val p1z = start.z + (t.z * ca1 + bv.z * sa1) * radius0

            val q1x = end.x + (t.x * ca1 + bv.x * sa1) * radius1
            val q1y = end.y + (t.y * ca1 + bv.y * sa1) * radius1
            val q1z = end.z + (t.z * ca1 + bv.z * sa1) * radius1

            val q0x = end.x + (t.x * ca0 + bv.x * sa0) * radius1
            val q0y = end.y + (t.y * ca0 + bv.y * sa0) * radius1
            val q0z = end.z + (t.z * ca0 + bv.z * sa0) * radius1

            quad(p0x, p0y, p0z, p1x, p1y, p1z, q1x, q1y, q1z, q0x, q0y, q0z, r, g, b, a)
        }
    }

    /**
     * Adds a smooth UV-mapped ellipsoid (ideal for organic human heads, shoulders, chest, knuckles, boots).
     */
    fun ellipsoid(
        cx: Float, cy: Float, cz: Float,
        rx: Float, ry: Float, rz: Float,
        stacks: Int = 8,
        slices: Int = 10,
        r: Float, g: Float, b: Float, a: Float = 1f,
    ) {
        for (i in 0 until stacks) {
            val v0 = i.toFloat() / stacks
            val v1 = (i + 1).toFloat() / stacks
            val phi0 = (v0 - 0.5f) * Math.PI.toFloat()
            val phi1 = (v1 - 0.5f) * Math.PI.toFloat()
            val cP0 = cos(phi0); val sP0 = sin(phi0)
            val cP1 = cos(phi1); val sP1 = sin(phi1)
            for (j in 0 until slices) {
                val u0 = j.toFloat() / slices
                val u1 = (j + 1).toFloat() / slices
                val th0 = u0 * (Math.PI * 2.0).toFloat()
                val th1 = u1 * (Math.PI * 2.0).toFloat()
                val cT0 = cos(th0); val sT0 = sin(th0)
                val cT1 = cos(th1); val sT1 = sin(th1)

                val x00 = cx + cP0 * cT0 * rx; val y00 = cy + sP0 * ry; val z00 = cz + cP0 * sT0 * rz
                val x10 = cx + cP0 * cT1 * rx; val y10 = cy + sP0 * ry; val z10 = cz + cP0 * sT1 * rz
                val x11 = cx + cP1 * cT1 * rx; val y11 = cy + sP1 * ry; val z11 = cz + cP1 * sT1 * rz
                val x01 = cx + cP1 * cT0 * rx; val y01 = cy + sP1 * ry; val z01 = cz + cP1 * sT0 * rz

                quad(x00, y00, z00, x10, y10, z10, x11, y11, z11, x01, y01, z01, r, g, b, a)
            }
        }
    }

    /**
     * Adds an angled multi-segmented tube/finger/arm following a smooth list of points and radii.
     */
    fun polyTube(
        points: List<Vec3>,
        radii: List<Float>,
        sides: Int = 8,
        r: Float, g: Float, b: Float, a: Float = 1f,
    ) {
        if (points.size < 2 || points.size != radii.size) return
        for (i in 0 until points.size - 1) {
            limb(points[i], points[i + 1], radii[i], radii[i + 1], sides, r, g, b, a)
            if (i > 0) {
                // Smooth rounded joint cap between segments
                ellipsoid(points[i].x, points[i].y, points[i].z, radii[i] * 1.02f, radii[i] * 1.02f, radii[i] * 1.02f, 4, 6, r, g, b, a)
            }
        }
    }

    /**
     * Adds a slightly beveled/layered firearm receiver block for crisp realistic highlights.
     */
    fun beveledBox(
        cx: Float, cy: Float, cz: Float,
        sx: Float, sy: Float, sz: Float,
        bevel: Float,
        r: Float, g: Float, b: Float, a: Float = 1f,
    ) {
        box(cx, cy, cz, sx, (sy - bevel * 2f).coerceAtLeast(0.002f), (sz - bevel * 2f).coerceAtLeast(0.002f), r, g, b, a)
        box(cx, cy, cz, (sx - bevel * 2f).coerceAtLeast(0.002f), sy, (sz - bevel * 2f).coerceAtLeast(0.002f), r * 1.05f, g * 1.05f, b * 1.05f, a)
        box(cx, cy, cz, (sx - bevel * 2f).coerceAtLeast(0.002f), (sy - bevel * 2f).coerceAtLeast(0.002f), sz, r * 0.96f, g * 0.96f, b * 0.96f, a)
    }

    fun build(drawMode: Int = GLES20.GL_TRIANGLES): GlMesh = GlMesh(floats.copyOf(count), drawMode)
}

object Mat4 {
    fun identity(m: FloatArray) = Matrix.setIdentityM(m, 0)
    fun multiply(out: FloatArray, a: FloatArray, b: FloatArray) = Matrix.multiplyMM(out, 0, a, 0, b, 0)
    fun perspective(out: FloatArray, fovDeg: Float, aspect: Float, near: Float, far: Float) =
        Matrix.perspectiveM(out, 0, fovDeg, aspect, near, far)
    fun translate(m: FloatArray, x: Float, y: Float, z: Float) = Matrix.translateM(m, 0, x, y, z)
    fun rotate(m: FloatArray, deg: Float, x: Float, y: Float, z: Float) = Matrix.rotateM(m, 0, deg, x, y, z)
    fun scale(m: FloatArray, x: Float, y: Float, z: Float) = Matrix.scaleM(m, 0, x, y, z)
}
