package com.example.engine

/**
 * Classic Bryce Keyframe Timeline Evaluator.
 * Performs smooth Hermite (cubic ease-in/out) interpolation across keyframes for
 * all scene objects (position, scale, rotation), camera orbit/target/distance, and sun trajectory.
 */
object AnimationEvaluator {

    fun captureKeyframe(scene: BryceScene, timeSec: Float): SceneKeyframe {
        val snappedTime = ((timeSec * 20f).toInt() / 20f).coerceIn(0f, scene.animation.durationSec)
        val transforms = scene.objects.associate { obj ->
            obj.id to TransformSnapshot(
                position = obj.position,
                scale = obj.scale,
                rotation = obj.rotation
            )
        }
        return SceneKeyframe(
            timeSec = snappedTime,
            camera = scene.camera,
            sunAzimuthDeg = scene.sky.sunAzimuthDeg,
            sunElevationDeg = scene.sky.sunElevationDeg,
            objectTransforms = transforms
        )
    }

    fun evaluateSceneAtTime(scene: BryceScene, timeSec: Float): BryceScene {
        val kfs = scene.animation.keyframes
        if (kfs.isEmpty()) return scene
        val sorted = kfs.sortedBy { it.timeSec }
        if (sorted.size == 1 || timeSec <= sorted.first().timeSec) {
            return applyKeyframe(scene, sorted.first())
        }
        if (timeSec >= sorted.last().timeSec) {
            return applyKeyframe(scene, sorted.last())
        }

        var k0 = sorted.first()
        var k1 = sorted.last()
        for (i in 0 until sorted.size - 1) {
            if (timeSec >= sorted[i].timeSec && timeSec <= sorted[i + 1].timeSec) {
                k0 = sorted[i]
                k1 = sorted[i + 1]
                break
            }
        }

        val span = (k1.timeSec - k0.timeSec).coerceAtLeast(1e-4f)
        val linearT = ((timeSec - k0.timeSec) / span).coerceIn(0f, 1f)
        // Smooth cubic Hermite ease-in/out (classic Bryce smooth spline)
        val t = linearT * linearT * (3f - 2f * linearT)

        val interpCam = k0.camera.copy(
            target = k0.camera.target.lerp(k1.camera.target, t),
            yawDeg = lerpAngle(k0.camera.yawDeg, k1.camera.yawDeg, t),
            pitchDeg = lerpFloat(k0.camera.pitchDeg, k1.camera.pitchDeg, t),
            distance = lerpFloat(k0.camera.distance, k1.camera.distance, t),
            fovDeg = lerpFloat(k0.camera.fovDeg, k1.camera.fovDeg, t)
        )

        val interpSky = scene.sky.copy(
            sunAzimuthDeg = lerpAngle(k0.sunAzimuthDeg, k1.sunAzimuthDeg, t),
            sunElevationDeg = lerpFloat(k0.sunElevationDeg, k1.sunElevationDeg, t)
        )

        val interpObjs = scene.objects.map { obj ->
            val t0 = k0.objectTransforms[obj.id]
            val t1 = k1.objectTransforms[obj.id]
            if (t0 != null && t1 != null) {
                obj.copy(
                    position = t0.position.lerp(t1.position, t),
                    scale = t0.scale.lerp(t1.scale, t),
                    rotation = Vec3(
                        lerpAngle(t0.rotation.x, t1.rotation.x, t),
                        lerpAngle(t0.rotation.y, t1.rotation.y, t),
                        lerpAngle(t0.rotation.z, t1.rotation.z, t)
                    )
                )
            } else if (t0 != null) {
                obj.copy(position = t0.position, scale = t0.scale, rotation = t0.rotation)
            } else {
                obj
            }
        }

        return scene.copy(
            camera = interpCam,
            sky = interpSky,
            objects = interpObjs
        )
    }

    /**
     * One-tap Bryce Turntable + Sunset Timelapse keyframe demo generator.
     */
    fun createTurntableDemoTrack(scene: BryceScene, selectedId: String?): AnimationTrack {
        val dur = 4.0f
        val k0 = captureKeyframe(scene, 0f)
        val midCam = scene.camera.copy(
            yawDeg = (scene.camera.yawDeg + 45f) % 360f,
            pitchDeg = (scene.camera.pitchDeg + 6f).coerceIn(-70f, 75f)
        )
        val endCam = scene.camera.copy(
            yawDeg = (scene.camera.yawDeg + 90f) % 360f,
            pitchDeg = scene.camera.pitchDeg
        )

        fun liftedMap(dy: Float, rotY: Float): Map<String, TransformSnapshot> =
            scene.objects.associate { o ->
                if (o.id == selectedId && !o.type.isInfinitePlane()) {
                    o.id to TransformSnapshot(
                        position = o.position + Vec3(0f, dy, 0f),
                        scale = o.scale,
                        rotation = o.rotation + Vec3(0f, rotY, 0f)
                    )
                } else {
                    o.id to TransformSnapshot(o.position, o.scale, o.rotation)
                }
            }

        val kMid = SceneKeyframe(
            timeSec = 2.0f,
            camera = midCam,
            sunAzimuthDeg = (scene.sky.sunAzimuthDeg + 28f) % 360f,
            sunElevationDeg = (scene.sky.sunElevationDeg + 14f).coerceIn(4f, 78f),
            objectTransforms = liftedMap(0.65f, 120f)
        )
        val kEnd = SceneKeyframe(
            timeSec = dur,
            camera = endCam,
            sunAzimuthDeg = (scene.sky.sunAzimuthDeg + 56f) % 360f,
            sunElevationDeg = (scene.sky.sunElevationDeg - 6f).coerceIn(2f, 78f),
            objectTransforms = liftedMap(0f, 240f)
        )
        return AnimationTrack(durationSec = dur, keyframes = listOf(k0, kMid, kEnd))
    }

    private fun applyKeyframe(scene: BryceScene, kf: SceneKeyframe): BryceScene {
        return scene.copy(
            camera = kf.camera,
            sky = scene.sky.copy(
                sunAzimuthDeg = kf.sunAzimuthDeg,
                sunElevationDeg = kf.sunElevationDeg
            ),
            objects = scene.objects.map { obj ->
                val tr = kf.objectTransforms[obj.id]
                if (tr != null) obj.copy(position = tr.position, scale = tr.scale, rotation = tr.rotation) else obj
            }
        )
    }

    private fun lerpFloat(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    private fun lerpAngle(a: Float, b: Float, t: Float): Float {
        var delta = ((b - a) % 360f + 540f) % 360f - 180f
        if (delta < -180f) delta += 360f
        return a + delta * t
    }
}
