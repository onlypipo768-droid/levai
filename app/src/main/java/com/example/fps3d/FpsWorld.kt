package com.example.fps3d

data class BoxCollider(
    val minX: Float,
    val maxX: Float,
    val minZ: Float,
    val maxZ: Float,
    val height: Float,
    val isSandbag: Boolean = false,
)

/**
 * Pure minimal matte gray square arena (36m x 36m) with ZERO clutter, ZERO snow, ZERO sandbags,
 * and ZERO distant skyline — built specifically for maximum visibility & locked 60 FPS on Realme C55!
 */
class FpsWorld {
    val arenaHalfSize = 18f
    val colliders = mutableListOf<BoxCollider>()

    val grayFloorMesh: GlMesh
    val grayWallsMesh: GlMesh
    val trimMesh: GlMesh

    init {
        val h = arenaHalfSize
        val wallH = 6.0f
        val wallThick = 1.0f

        val floor = MeshBuilder()
        floor.quad(
            -h, 0f, h,
            h, 0f, h,
            h, 0f, -h,
            -h, 0f, -h,
            0.96f, 0.96f, 0.98f, 1f,
            uScale = 12f, vScale = 12f,
        )
        grayFloorMesh = floor.build()

        val walls = MeshBuilder()
        val trim = MeshBuilder()

        fun addPerimeterWall(cx: Float, cz: Float, sx: Float, sz: Float) {
            walls.box(cx, wallH * 0.5f, cz, sx, wallH, sz, 0.92f, 0.93f, 0.95f, 1f, 0.32f, tilePerMeter = true)
            // Subtle crisp baseboard stripe so depth reads effortlessly
            trim.box(cx, 0.14f, cz, sx + 0.04f, 0.28f, sz + 0.04f, 0.34f, 0.36f, 0.40f, 1f)
            colliders.add(
                BoxCollider(
                    minX = cx - sx * 0.5f,
                    maxX = cx + sx * 0.5f,
                    minZ = cz - sz * 0.5f,
                    maxZ = cz + sz * 0.5f,
                    height = wallH,
                )
            )
        }

        addPerimeterWall(0f, -h - wallThick * 0.5f, h * 2f + wallThick * 2f, wallThick)
        addPerimeterWall(0f, h + wallThick * 0.5f, h * 2f + wallThick * 2f, wallThick)
        addPerimeterWall(-h - wallThick * 0.5f, 0f, wallThick, h * 2f)
        addPerimeterWall(h + wallThick * 0.5f, 0f, wallThick, h * 2f)

        grayWallsMesh = walls.build()
        trimMesh = trim.build()
    }

    fun resolvePlayerXZ(x: Float, z: Float, radius: Float): Pair<Float, Float> {
        val lim = arenaHalfSize - radius - 0.1f
        return x.coerceIn(-lim, lim) to z.coerceIn(-lim, lim)
    }

    fun raycastWalls(ox: Float, oy: Float, oz: Float, dx: Float, dy: Float, dz: Float, maxDist: Float): Float {
        var best = maxDist
        val h = arenaHalfSize
        if (dx > 1e-5f) {
            val t = (h - ox) / dx
            if (t in 0.05f..best) best = t
        } else if (dx < -1e-5f) {
            val t = (-h - ox) / dx
            if (t in 0.05f..best) best = t
        }
        if (dz > 1e-5f) {
            val t = (h - oz) / dz
            if (t in 0.05f..best) best = t
        } else if (dz < -1e-5f) {
            val t = (-h - oz) / dz
            if (t in 0.05f..best) best = t
        }
        if (dy < -1e-4f) {
            val tg = -oy / dy
            if (tg in 0.05f..best) best = tg
        }
        return best
    }

    fun intersectRayBox(
        ox: Float, oy: Float, oz: Float,
        dx: Float, dy: Float, dz: Float,
        minX: Float, minY: Float, minZ: Float,
        maxX: Float, maxY: Float, maxZ: Float,
    ): Float? {
        var tMin = -1e9f
        var tMax = 1e9f

        fun slab(o: Float, d: Float, lo: Float, hi: Float): Boolean {
            if (kotlin.math.abs(d) < 1e-6f) return o in lo..hi
            var t1 = (lo - o) / d
            var t2 = (hi - o) / d
            if (t1 > t2) { val tmp = t1; t1 = t2; t2 = tmp }
            if (t1 > tMin) tMin = t1
            if (t2 < tMax) tMax = t2
            return tMin <= tMax
        }

        if (!slab(ox, dx, minX, maxX)) return null
        if (!slab(oy, dy, minY, maxY)) return null
        if (!slab(oz, dz, minZ, maxZ)) return null
        return if (tMax >= 0f && tMin <= tMax) (if (tMin >= 0f) tMin else tMax) else null
    }
}
