package com.example.engine

import java.util.UUID

enum class MaterialCategory(val label: String) {
    ALL("All"),
    METALS("Metals"),
    GLASS("Glass & Gems"),
    STONE("Stone & Brick"),
    NATURE("Nature"),
    WATER("Water"),
    FX("Sci-Fi & FX")
}

data class CategorizedMaterial(
    val category: MaterialCategory,
    val spec: MaterialSpec
)

object ScenePresets {

    // Preserve indices 0..7 for built-in scene templates, followed by 28 additional preloaded Bryce textures!
    val categorizedMaterials: List<CategorizedMaterial> = listOf(
        // --- Core 8 Classic Bryce Presets (indices 0..7 preserved!) ---
        CategorizedMaterial(
            MaterialCategory.METALS,
            MaterialSpec(
                name = "Liquid Chrome",
                diffuseColor = 0xFFD9E4F0,
                secondaryColor = 0xFF475569,
                ambient = 0.08f,
                specular = 1.0f,
                shininess = 140f,
                reflectivity = 0.88f,
                transparency = 0f,
                textureType = TextureType.SOLID
            )
        ),
        CategorizedMaterial(
            MaterialCategory.GLASS,
            MaterialSpec(
                name = "Crystal Glass",
                diffuseColor = 0xFFA5F3FC,
                secondaryColor = 0xFF0E7490,
                ambient = 0.06f,
                specular = 1.0f,
                shininess = 180f,
                reflectivity = 0.18f,
                transparency = 0.84f,
                ior = 1.52f,
                textureType = TextureType.SOLID
            )
        ),
        CategorizedMaterial(
            MaterialCategory.FX,
            MaterialSpec(
                name = "Classic Checker",
                diffuseColor = 0xFFF1F5F9,
                secondaryColor = 0xFF151C28,
                ambient = 0.18f,
                specular = 0.55f,
                shininess = 64f,
                reflectivity = 0.34f,
                textureType = TextureType.CHECKER,
                textureScale = 0.85f
            )
        ),
        CategorizedMaterial(
            MaterialCategory.NATURE,
            MaterialSpec(
                name = "Alpine Rock & Snow",
                diffuseColor = 0xFF4A5D4E,
                secondaryColor = 0xFFF4F8FC,
                ambient = 0.22f,
                specular = 0.18f,
                shininess = 16f,
                reflectivity = 0.02f,
                textureType = TextureType.ALPINE,
                textureScale = 1.6f,
                bumpStrength = 0.35f
            )
        ),
        CategorizedMaterial(
            MaterialCategory.WATER,
            MaterialSpec(
                name = "Ocean Water",
                diffuseColor = 0xFF0A4D68,
                secondaryColor = 0xFF05BFDB,
                ambient = 0.10f,
                specular = 0.95f,
                shininess = 128f,
                reflectivity = 0.68f,
                transparency = 0.28f,
                ior = 1.33f,
                textureType = TextureType.WATER,
                textureScale = 1.8f,
                bumpStrength = 0.14f
            )
        ),
        CategorizedMaterial(
            MaterialCategory.STONE,
            MaterialSpec(
                name = "Carrara Marble",
                diffuseColor = 0xFFF3EFE6,
                secondaryColor = 0xFF5D6B7A,
                ambient = 0.18f,
                specular = 0.72f,
                shininess = 72f,
                reflectivity = 0.26f,
                textureType = TextureType.MARBLE,
                textureScale = 2.0f
            )
        ),
        CategorizedMaterial(
            MaterialCategory.METALS,
            MaterialSpec(
                name = "Golden Brass",
                diffuseColor = 0xFFE5B349,
                secondaryColor = 0xFF6B470B,
                ambient = 0.12f,
                specular = 0.95f,
                shininess = 96f,
                reflectivity = 0.66f,
                textureType = TextureType.BRUSHED_METAL,
                textureScale = 3.0f,
                bumpStrength = 0.08f
            )
        ),
        CategorizedMaterial(
            MaterialCategory.STONE,
            MaterialSpec(
                name = "Martian Redstone",
                diffuseColor = 0xFFB85232,
                secondaryColor = 0xFF5A2516,
                ambient = 0.24f,
                specular = 0.15f,
                shininess = 12f,
                reflectivity = 0.02f,
                textureType = TextureType.GRANITE,
                textureScale = 2.2f,
                bumpStrength = 0.42f
            )
        ),

        // --- Additional Metals ---
        CategorizedMaterial(
            MaterialCategory.METALS,
            MaterialSpec(
                name = "Polished Copper",
                diffuseColor = 0xFFD97B48,
                secondaryColor = 0xFF6E3318,
                ambient = 0.11f,
                specular = 0.96f,
                shininess = 110f,
                reflectivity = 0.74f,
                textureType = TextureType.BRUSHED_METAL,
                textureScale = 2.6f,
                bumpStrength = 0.05f
            )
        ),
        CategorizedMaterial(
            MaterialCategory.METALS,
            MaterialSpec(
                name = "Brushed Titanium",
                diffuseColor = 0xFF9AA7B6,
                secondaryColor = 0xFF3E4A58,
                ambient = 0.14f,
                specular = 0.88f,
                shininess = 85f,
                reflectivity = 0.56f,
                textureType = TextureType.BRUSHED_METAL,
                textureScale = 3.6f,
                bumpStrength = 0.12f
            )
        ),
        CategorizedMaterial(
            MaterialCategory.METALS,
            MaterialSpec(
                name = "Weathered Rust",
                diffuseColor = 0xFF5B646E,
                secondaryColor = 0xFFA4431D,
                ambient = 0.20f,
                specular = 0.28f,
                shininess = 20f,
                reflectivity = 0.12f,
                textureType = TextureType.RUST_PATINA,
                textureScale = 2.2f,
                bumpStrength = 0.36f
            )
        ),
        CategorizedMaterial(
            MaterialCategory.METALS,
            MaterialSpec(
                name = "Oxidized Patina",
                diffuseColor = 0xFFB86B3D,
                secondaryColor = 0xFF3E9E8C,
                ambient = 0.18f,
                specular = 0.48f,
                shininess = 38f,
                reflectivity = 0.28f,
                textureType = TextureType.RUST_PATINA,
                textureScale = 1.9f,
                bumpStrength = 0.24f
            )
        ),

        // --- Additional Glass & Gems ---
        CategorizedMaterial(
            MaterialCategory.GLASS,
            MaterialSpec(
                name = "Emerald Crystal",
                diffuseColor = 0xFF28D67F,
                secondaryColor = 0xFF0A4D2F,
                ambient = 0.08f,
                specular = 1.0f,
                shininess = 185f,
                reflectivity = 0.22f,
                transparency = 0.80f,
                ior = 1.58f,
                textureType = TextureType.SOLID
            )
        ),
        CategorizedMaterial(
            MaterialCategory.GLASS,
            MaterialSpec(
                name = "Ruby Gem",
                diffuseColor = 0xFFFF3860,
                secondaryColor = 0xFF660820,
                ambient = 0.07f,
                specular = 1.0f,
                shininess = 190f,
                reflectivity = 0.24f,
                transparency = 0.78f,
                ior = 1.76f,
                textureType = TextureType.SOLID
            )
        ),
        CategorizedMaterial(
            MaterialCategory.GLASS,
            MaterialSpec(
                name = "Amber Glass",
                diffuseColor = 0xFFFFB74D,
                secondaryColor = 0xFF7A3804,
                ambient = 0.08f,
                specular = 0.96f,
                shininess = 150f,
                reflectivity = 0.20f,
                transparency = 0.82f,
                ior = 1.54f,
                textureType = TextureType.SOLID
            )
        ),
        CategorizedMaterial(
            MaterialCategory.GLASS,
            MaterialSpec(
                name = "Frosted Ice",
                diffuseColor = 0xFFD8F3FF,
                secondaryColor = 0xFF70A8C8,
                ambient = 0.18f,
                specular = 0.82f,
                shininess = 78f,
                reflectivity = 0.28f,
                transparency = 0.62f,
                ior = 1.31f,
                textureType = TextureType.VORONOI_CELLS,
                textureScale = 2.4f,
                bumpStrength = 0.26f
            )
        ),
        CategorizedMaterial(
            MaterialCategory.GLASS,
            MaterialSpec(
                name = "Obsidian Mirror",
                diffuseColor = 0xFF151924,
                secondaryColor = 0xFF06080D,
                ambient = 0.05f,
                specular = 1.0f,
                shininess = 195f,
                reflectivity = 0.84f,
                textureType = TextureType.MARBLE,
                textureScale = 1.8f
            )
        ),

        // --- Additional Stone & Brick ---
        CategorizedMaterial(
            MaterialCategory.STONE,
            MaterialSpec(
                name = "Red Brick Wall",
                diffuseColor = 0xFFA84232,
                secondaryColor = 0xFFC8C2B8,
                ambient = 0.22f,
                specular = 0.18f,
                shininess = 16f,
                reflectivity = 0.02f,
                textureType = TextureType.BRICK,
                textureScale = 1.8f,
                bumpStrength = 0.34f
            )
        ),
        CategorizedMaterial(
            MaterialCategory.STONE,
            MaterialSpec(
                name = "Green Malachite",
                diffuseColor = 0xFF1F9A67,
                secondaryColor = 0xFF0A3A28,
                ambient = 0.15f,
                specular = 0.82f,
                shininess = 90f,
                reflectivity = 0.30f,
                textureType = TextureType.MARBLE,
                textureScale = 2.8f
            )
        ),
        CategorizedMaterial(
            MaterialCategory.STONE,
            MaterialSpec(
                name = "Cracked Basalt",
                diffuseColor = 0xFF3E444E,
                secondaryColor = 0xFF15181E,
                ambient = 0.18f,
                specular = 0.25f,
                shininess = 22f,
                reflectivity = 0.05f,
                textureType = TextureType.VORONOI_CELLS,
                textureScale = 2.6f,
                bumpStrength = 0.44f
            )
        ),
        CategorizedMaterial(
            MaterialCategory.STONE,
            MaterialSpec(
                name = "Ancient Sandstone",
                diffuseColor = 0xFFD9B27C,
                secondaryColor = 0xFF8C6239,
                ambient = 0.24f,
                specular = 0.16f,
                shininess = 14f,
                reflectivity = 0.02f,
                textureType = TextureType.SAND_DUNES,
                textureScale = 2.1f,
                bumpStrength = 0.30f
            )
        ),
        CategorizedMaterial(
            MaterialCategory.STONE,
            MaterialSpec(
                name = "Slate Cobble",
                diffuseColor = 0xFF5D6A78,
                secondaryColor = 0xFF232A33,
                ambient = 0.20f,
                specular = 0.34f,
                shininess = 32f,
                reflectivity = 0.09f,
                textureType = TextureType.BRICK,
                textureScale = 2.2f,
                bumpStrength = 0.38f
            )
        ),

        // --- Additional Nature & Organics ---
        CategorizedMaterial(
            MaterialCategory.NATURE,
            MaterialSpec(
                name = "Desert Dunes",
                diffuseColor = 0xFFE6BE7A,
                secondaryColor = 0xFFC28E4E,
                ambient = 0.24f,
                specular = 0.16f,
                shininess = 12f,
                reflectivity = 0.02f,
                textureType = TextureType.SAND_DUNES,
                textureScale = 1.6f,
                bumpStrength = 0.28f
            )
        ),
        CategorizedMaterial(
            MaterialCategory.NATURE,
            MaterialSpec(
                name = "Forest Moss",
                diffuseColor = 0xFF3D7A3F,
                secondaryColor = 0xFF283E24,
                ambient = 0.22f,
                specular = 0.15f,
                shininess = 14f,
                reflectivity = 0.02f,
                textureType = TextureType.CAMO_MOSS,
                textureScale = 2.0f,
                bumpStrength = 0.32f
            )
        ),
        CategorizedMaterial(
            MaterialCategory.NATURE,
            MaterialSpec(
                name = "Volcanic Lava",
                diffuseColor = 0xFFFF521B,
                secondaryColor = 0xFF1F1A1B,
                ambient = 0.42f,
                specular = 0.35f,
                shininess = 28f,
                reflectivity = 0.05f,
                textureType = TextureType.LAVA_CRUST,
                textureScale = 1.8f,
                bumpStrength = 0.40f
            )
        ),
        CategorizedMaterial(
            MaterialCategory.NATURE,
            MaterialSpec(
                name = "Dark Walnut Wood",
                diffuseColor = 0xFF7A4B2A,
                secondaryColor = 0xFF3A1E0E,
                ambient = 0.18f,
                specular = 0.48f,
                shininess = 44f,
                reflectivity = 0.14f,
                textureType = TextureType.WOOD,
                textureScale = 2.2f,
                bumpStrength = 0.16f
            )
        ),
        CategorizedMaterial(
            MaterialCategory.NATURE,
            MaterialSpec(
                name = "Honey Oak",
                diffuseColor = 0xFFC88D52,
                secondaryColor = 0xFF7B4920,
                ambient = 0.20f,
                specular = 0.42f,
                shininess = 36f,
                reflectivity = 0.10f,
                textureType = TextureType.WOOD,
                textureScale = 2.6f,
                bumpStrength = 0.14f
            )
        ),

        // --- Additional Water & Liquids ---
        CategorizedMaterial(
            MaterialCategory.WATER,
            MaterialSpec(
                name = "Tropical Lagoon",
                diffuseColor = 0xFF00A8B5,
                secondaryColor = 0xFF7CF7E8,
                ambient = 0.14f,
                specular = 0.92f,
                shininess = 135f,
                reflectivity = 0.56f,
                transparency = 0.44f,
                ior = 1.33f,
                textureType = TextureType.WATER,
                textureScale = 2.0f,
                bumpStrength = 0.11f
            )
        ),
        CategorizedMaterial(
            MaterialCategory.WATER,
            MaterialSpec(
                name = "Deep Abyss",
                diffuseColor = 0xFF061B36,
                secondaryColor = 0xFF124E78,
                ambient = 0.08f,
                specular = 0.96f,
                shininess = 150f,
                reflectivity = 0.76f,
                transparency = 0.18f,
                ior = 1.34f,
                textureType = TextureType.WATER,
                textureScale = 1.5f,
                bumpStrength = 0.18f
            )
        ),
        CategorizedMaterial(
            MaterialCategory.WATER,
            MaterialSpec(
                name = "Liquid Mercury",
                diffuseColor = 0xFFE6EEF6,
                secondaryColor = 0xFF8A9BAE,
                ambient = 0.08f,
                specular = 1.0f,
                shininess = 190f,
                reflectivity = 0.92f,
                textureType = TextureType.WATER,
                textureScale = 2.4f,
                bumpStrength = 0.09f
            )
        ),
        CategorizedMaterial(
            MaterialCategory.WATER,
            MaterialSpec(
                name = "Neon Acid Pool",
                diffuseColor = 0xFF76FF03,
                secondaryColor = 0xFF1B5E20,
                ambient = 0.36f,
                specular = 0.85f,
                shininess = 95f,
                reflectivity = 0.42f,
                transparency = 0.32f,
                ior = 1.36f,
                textureType = TextureType.WATER,
                textureScale = 2.2f,
                bumpStrength = 0.15f
            )
        ),

        // --- Additional Sci-Fi & Special FX ---
        CategorizedMaterial(
            MaterialCategory.FX,
            MaterialSpec(
                name = "Cyber Neon Grid",
                diffuseColor = 0xFF28E7FF,
                secondaryColor = 0xFF0E1626,
                ambient = 0.34f,
                specular = 0.85f,
                shininess = 90f,
                reflectivity = 0.48f,
                textureType = TextureType.CIRCUIT_GRID,
                textureScale = 1.4f
            )
        ),
        CategorizedMaterial(
            MaterialCategory.FX,
            MaterialSpec(
                name = "Hex Sci-Fi Hull",
                diffuseColor = 0xFF8EA4BE,
                secondaryColor = 0xFF1D2836,
                ambient = 0.15f,
                specular = 0.84f,
                shininess = 80f,
                reflectivity = 0.44f,
                textureType = TextureType.HEX_TILES,
                textureScale = 2.0f,
                bumpStrength = 0.22f
            )
        ),
        CategorizedMaterial(
            MaterialCategory.FX,
            MaterialSpec(
                name = "Stained Voronoi",
                diffuseColor = 0xFF38BDF8,
                secondaryColor = 0xFF1E1B4B,
                ambient = 0.16f,
                specular = 0.94f,
                shininess = 140f,
                reflectivity = 0.24f,
                transparency = 0.64f,
                ior = 1.52f,
                textureType = TextureType.VORONOI_CELLS,
                textureScale = 2.0f,
                bumpStrength = 0.14f
            )
        ),
        CategorizedMaterial(
            MaterialCategory.FX,
            MaterialSpec(
                name = "Cosmic Plasma",
                diffuseColor = 0xFF4F46E5,
                secondaryColor = 0xFF0F172A,
                ambient = 0.36f,
                specular = 0.78f,
                shininess = 70f,
                reflectivity = 0.36f,
                textureType = TextureType.PLASMA_NEBULA,
                textureScale = 1.6f
            )
        ),
        CategorizedMaterial(
            MaterialCategory.FX,
            MaterialSpec(
                name = "Retro Candy Stripe",
                diffuseColor = 0xFFFF4D6D,
                secondaryColor = 0xFFF8FAFC,
                ambient = 0.20f,
                specular = 0.82f,
                shininess = 95f,
                reflectivity = 0.26f,
                textureType = TextureType.STRIPES,
                textureScale = 1.6f
            )
        )
    )

    val materialPresets: List<MaterialSpec> = categorizedMaterials.map { it.spec }

    val skyPresets: List<SkySettings> = listOf(
        SkySettings(
            name = "Golden Sunset",
            sunAzimuthDeg = -32f,
            sunElevationDeg = 16f,
            zenithColor = 0xFF0D2847,
            horizonColor = 0xFFF2994A,
            hazeDensity = 0.36f,
            fogDensity = 0.016f,
            fogColor = 0xFFD8885C,
            cloudCover = 0.48f,
            cloudAltitude = 1.0f,
            sunGlow = 1.25f,
            starsEnabled = false
        ),
        SkySettings(
            name = "Alpine Noon",
            sunAzimuthDeg = 42f,
            sunElevationDeg = 56f,
            zenithColor = 0xFF1557B0,
            horizonColor = 0xFF9ED8FF,
            hazeDensity = 0.22f,
            fogDensity = 0.010f,
            fogColor = 0xFFAAD4F0,
            cloudCover = 0.38f,
            cloudAltitude = 1.25f,
            sunGlow = 0.85f,
            starsEnabled = false
        ),
        SkySettings(
            name = "Midnight Moon",
            sunAzimuthDeg = 22f,
            sunElevationDeg = 28f,
            zenithColor = 0xFF040814,
            horizonColor = 0xFF152A4A,
            hazeDensity = 0.25f,
            fogDensity = 0.022f,
            fogColor = 0xFF10223D,
            cloudCover = 0.28f,
            cloudAltitude = 1.15f,
            sunGlow = 0.95f,
            starsEnabled = true
        ),
        SkySettings(
            name = "Martian Haze",
            sunAzimuthDeg = -48f,
            sunElevationDeg = 22f,
            zenithColor = 0xFF3E1813,
            horizonColor = 0xFFD97242,
            hazeDensity = 0.56f,
            fogDensity = 0.026f,
            fogColor = 0xFFC2633A,
            cloudCover = 0.22f,
            cloudAltitude = 0.85f,
            sunGlow = 1.1f,
            starsEnabled = false
        ),
        SkySettings(
            name = "Cyber Twilight",
            sunAzimuthDeg = 12f,
            sunElevationDeg = 12f,
            zenithColor = 0xFF1A0B3B,
            horizonColor = 0xFF28C7E5,
            hazeDensity = 0.42f,
            fogDensity = 0.018f,
            fogColor = 0xFF32548A,
            cloudCover = 0.52f,
            cloudAltitude = 1.0f,
            sunGlow = 1.3f,
            starsEnabled = true
        ),
        SkySettings(
            name = "Misty Dawn",
            sunAzimuthDeg = 64f,
            sunElevationDeg = 10f,
            zenithColor = 0xFF2A3D66,
            horizonColor = 0xFFF4C0A5,
            hazeDensity = 0.52f,
            fogDensity = 0.028f,
            fogColor = 0xFFD3B4B8,
            cloudCover = 0.58f,
            cloudAltitude = 0.95f,
            sunGlow = 1.0f,
            starsEnabled = false
        )
    )

    fun createBlankGroundScene(): BryceScene = BryceScene(
        name = "Untitled Scene",
        camera = CameraState(
            target = Vec3(0f, 1.1f, 0f),
            yawDeg = -24f,
            pitchDeg = 16f,
            distance = 10.0f,
            fovDeg = 46f
        ),
        sky = skyPresets[1], // Alpine Noon
        objects = listOf(
            SceneObject(
                id = "ground_plane_default",
                name = "Infinite Ground",
                type = ObjectType.GROUND_PLANE,
                position = Vec3(0f, 0f, 0f),
                material = materialPresets[2]
            )
        )
    )

    fun createBlankWaterScene(): BryceScene = BryceScene(
        name = "Untitled Ocean",
        camera = CameraState(
            target = Vec3(0f, 1.1f, 0f),
            yawDeg = -20f,
            pitchDeg = 14f,
            distance = 10.0f,
            fovDeg = 46f
        ),
        sky = skyPresets[0], // Golden Sunset
        objects = listOf(
            SceneObject(
                id = "water_plane_default",
                name = "Infinite Ocean",
                type = ObjectType.WATER_PLANE,
                position = Vec3(0f, 0f, 0f),
                material = materialPresets[4]
            )
        )
    )

    fun createEmptySpaceScene(): BryceScene = BryceScene(
        name = "Untitled Space",
        camera = CameraState(
            target = Vec3(0f, 1.0f, 0f),
            yawDeg = -24f,
            pitchDeg = 16f,
            distance = 9.5f,
            fovDeg = 46f
        ),
        sky = skyPresets[2], // Midnight Moon + Stars
        objects = listOf(
            SceneObject(
                id = "space_key_light",
                name = "Starlight Key",
                type = ObjectType.LIGHT,
                position = Vec3(3.5f, 4.2f, 3.5f),
                scale = Vec3(0.45f, 0.45f, 0.45f),
                material = MaterialSpec(name = "Light", diffuseColor = 0xFFD8F0FF),
                lightIntensity = 1.8f
            )
        )
    )

    fun createSunsetAlpineLake(): BryceScene = BryceScene(
        name = "Sunset Chrome Lake",
        camera = CameraState(
            target = Vec3(0f, 1.3f, -1.0f),
            yawDeg = -18f,
            pitchDeg = 12f,
            distance = 10.2f,
            fovDeg = 46f
        ),
        sky = skyPresets[0],
        objects = listOf(
            SceneObject(
                id = "water_plane",
                name = "Alpine Lake",
                type = ObjectType.WATER_PLANE,
                position = Vec3(0f, 0f, 0f),
                scale = Vec3(1f, 1f, 1f),
                material = materialPresets[4]
            ),
            SceneObject(
                id = "mountain_peak",
                name = "Alpine Peak",
                type = ObjectType.TERRAIN,
                position = Vec3(-1.6f, -0.25f, -7.8f),
                scale = Vec3(11.5f, 5.2f, 10.5f),
                rotation = Vec3(0f, 18f, 0f),
                material = materialPresets[3],
                terrainData = TerrainData(
                    heights = TerrainGenerator.generate(TerrainPresetType.RIDGED_ALPINE, 73),
                    presetType = TerrainPresetType.RIDGED_ALPINE,
                    seed = 73
                )
            ),
            SceneObject(
                id = "chrome_orb",
                name = "Chrome Sphere",
                type = ObjectType.SPHERE,
                position = Vec3(-1.35f, 1.55f, 0.4f),
                scale = Vec3(1.25f, 1.25f, 1.25f),
                material = materialPresets[0]
            ),
            SceneObject(
                id = "glass_torus",
                name = "Crystal Torus",
                type = ObjectType.TORUS,
                position = Vec3(1.55f, 1.65f, -0.2f),
                scale = Vec3(1.1f, 1.1f, 1.1f),
                rotation = Vec3(68f, -25f, 0f),
                material = materialPresets[1]
            ),
            SceneObject(
                id = "fill_light",
                name = "Cyan Rim Light",
                type = ObjectType.LIGHT,
                position = Vec3(4.5f, 4.2f, 3.8f),
                scale = Vec3(0.45f, 0.45f, 0.45f),
                material = MaterialSpec(name = "Light", diffuseColor = 0xFF9EEBFF),
                lightIntensity = 1.2f
            )
        )
    )

    fun createClassicCheckerChrome(): BryceScene = BryceScene(
        name = "Classic Checker Chrome",
        camera = CameraState(
            target = Vec3(0f, 1.2f, 0f),
            yawDeg = -28f,
            pitchDeg = 18f,
            distance = 9.0f,
            fovDeg = 46f
        ),
        sky = skyPresets[1],
        objects = listOf(
            SceneObject(
                id = "checker_floor",
                name = "Infinite Checker",
                type = ObjectType.GROUND_PLANE,
                position = Vec3(0f, 0f, 0f),
                material = materialPresets[2]
            ),
            SceneObject(
                id = "mirror_sphere_1",
                name = "Mirror Sphere",
                type = ObjectType.SPHERE,
                position = Vec3(0f, 1.45f, 0f),
                scale = Vec3(1.45f, 1.45f, 1.45f),
                material = materialPresets[0]
            ),
            SceneObject(
                id = "brass_pyramid",
                name = "Brass Pyramid",
                type = ObjectType.PYRAMID,
                position = Vec3(-2.4f, 1.1f, -1.2f),
                scale = Vec3(1.25f, 2.2f, 1.25f),
                rotation = Vec3(0f, 22f, 0f),
                material = materialPresets[6]
            ),
            SceneObject(
                id = "glass_sphere",
                name = "Glass Orb",
                type = ObjectType.SPHERE,
                position = Vec3(2.2f, 1.0f, 0.9f),
                scale = Vec3(1.0f, 1.0f, 1.0f),
                material = materialPresets[1]
            )
        )
    )

    fun createBooleanTempleMonolith(): BryceScene = BryceScene(
        name = "Boolean CSG Monolith",
        camera = CameraState(
            target = Vec3(0f, 1.4f, 0f),
            yawDeg = -34f,
            pitchDeg = 20f,
            distance = 8.4f,
            fovDeg = 46f
        ),
        sky = skyPresets[4],
        objects = listOf(
            SceneObject(
                id = "csg_floor",
                name = "Reflective Slate",
                type = ObjectType.GROUND_PLANE,
                position = Vec3(0f, 0f, 0f),
                material = materialPresets[2].copy(
                    name = "Dark Grid",
                    diffuseColor = 0xFF314056,
                    secondaryColor = 0xFF101722,
                    reflectivity = 0.45f
                )
            ),
            SceneObject(
                id = "csg_block_pos",
                name = "Marble Cube (+)",
                type = ObjectType.CUBE,
                position = Vec3(0f, 1.55f, 0f),
                scale = Vec3(1.55f, 1.55f, 1.55f),
                rotation = Vec3(0f, 16f, 0f),
                booleanRole = BooleanRole.POSITIVE,
                booleanGroupId = 1,
                material = materialPresets[5]
            ),
            SceneObject(
                id = "csg_carve_neg",
                name = "Carve Sphere (-)",
                type = ObjectType.SPHERE,
                position = Vec3(0.45f, 1.85f, 0.75f),
                scale = Vec3(1.38f, 1.38f, 1.38f),
                booleanRole = BooleanRole.NEGATIVE,
                booleanGroupId = 1,
                material = materialPresets[6]
            ),
            SceneObject(
                id = "csg_cyl_neg",
                name = "Arch Tunnel (-)",
                type = ObjectType.CYLINDER,
                position = Vec3(0f, 1.0f, 0f),
                scale = Vec3(0.75f, 2.5f, 0.75f),
                rotation = Vec3(90f, 16f, 0f),
                booleanRole = BooleanRole.NEGATIVE,
                booleanGroupId = 1,
                material = materialPresets[0]
            ),
            SceneObject(
                id = "inner_chrome",
                name = "Floating Core",
                type = ObjectType.SPHERE,
                position = Vec3(0.35f, 1.8f, 0.55f),
                scale = Vec3(0.55f, 0.55f, 0.55f),
                material = materialPresets[0]
            ),
            SceneObject(
                id = "csg_light",
                name = "Amber Key Light",
                type = ObjectType.LIGHT,
                position = Vec3(-3.5f, 4.5f, 3.2f),
                scale = Vec3(0.4f, 0.4f, 0.4f),
                material = MaterialSpec(name = "Amber", diffuseColor = 0xFFFFCA7A),
                lightIntensity = 1.8f
            )
        )
    )

    fun createMartianCraterVista(): BryceScene = BryceScene(
        name = "Martian Crater Vista",
        camera = CameraState(
            target = Vec3(0f, 1.3f, -1.5f),
            yawDeg = 18f,
            pitchDeg = 16f,
            distance = 11.0f,
            fovDeg = 48f
        ),
        sky = skyPresets[3],
        objects = listOf(
            SceneObject(
                id = "martian_ground",
                name = "Red Dust Plain",
                type = ObjectType.GROUND_PLANE,
                position = Vec3(0f, 0f, 0f),
                material = materialPresets[7]
            ),
            SceneObject(
                id = "crater_terrain",
                name = "Volcanic Crater",
                type = ObjectType.TERRAIN,
                position = Vec3(0.4f, -0.15f, -5.2f),
                scale = Vec3(10.5f, 3.8f, 10.5f),
                material = materialPresets[7].copy(name = "Crater Rock", secondaryColor = 0xFF3E190F),
                terrainData = TerrainData(
                    heights = TerrainGenerator.generate(TerrainPresetType.VOLCANIC_CRATER, 108),
                    presetType = TerrainPresetType.VOLCANIC_CRATER,
                    seed = 108
                )
            ),
            SceneObject(
                id = "obelisk_cone",
                name = "Chrome Spire",
                type = ObjectType.CONE,
                position = Vec3(-1.8f, 1.4f, 0.4f),
                scale = Vec3(0.75f, 2.8f, 0.75f),
                material = materialPresets[0]
            ),
            SceneObject(
                id = "hover_orb",
                name = "Amber Glass Orb",
                type = ObjectType.SPHERE,
                position = Vec3(1.5f, 2.1f, -0.6f),
                scale = Vec3(0.95f, 0.95f, 0.95f),
                material = materialPresets[1].copy(name = "Amber Glass", diffuseColor = 0xFFFFB76B)
            )
        )
    )

    fun createMetaballTreeOasis(): BryceScene {
        val baseScene = BryceScene(
            name = "Metaball & Tree Oasis",
            camera = CameraState(
                target = Vec3(0f, 1.35f, -0.4f),
                yawDeg = -26f,
                pitchDeg = 16f,
                distance = 10.6f,
                fovDeg = 46f
            ),
            sky = skyPresets[0],
            objects = listOf(
                SceneObject(
                    id = "oasis_water",
                    name = "Mirror Lagoon",
                    type = ObjectType.WATER_PLANE,
                    position = Vec3(0f, 0f, 0f),
                    material = materialPresets[4]
                ),
                SceneObject(
                    id = "floating_lattice",
                    name = "Floating Lattice Island",
                    type = ObjectType.LATTICE,
                    position = Vec3(0f, 0.25f, -3.4f),
                    scale = Vec3(4.8f, 1.45f, 4.8f),
                    material = materialPresets[3],
                    terrainData = TerrainData(
                        heights = TerrainGenerator.roundEdges(
                            TerrainGenerator.generate(TerrainPresetType.ARCHIPELAGO_ISLAND, 91),
                            TerrainGenerator.RESOLUTION
                        ),
                        presetType = TerrainPresetType.ARCHIPELAGO_ISLAND,
                        seed = 91
                    )
                ),
                SceneObject(
                    id = "alpine_tree",
                    name = "Alpine Pine Tree",
                    type = ObjectType.TREE,
                    position = Vec3(-2.15f, 0.12f, -1.6f),
                    scale = Vec3(1.15f, 1.35f, 1.15f),
                    material = MaterialSpec(name = "Pine Foliage", diffuseColor = 0xFF2E6F40, specular = 0.2f),
                    treeSpec = TreeSpec(
                        species = TreeSpecies.ALPINE_PINE,
                        seed = 107,
                        trunkThickness = 0.22f,
                        branchiness = 0.72f,
                        foliageDensity = 0.78f,
                        foliageScale = 0.56f,
                        trunkColor = 0xFF5C4033,
                        foliageColor = 0xFF2B6E44
                    )
                ),
                SceneObject(
                    id = "meta_core_1",
                    name = "Chrome Metaball A",
                    type = ObjectType.METABALL,
                    position = Vec3(-0.35f, 1.65f, 0.5f),
                    scale = Vec3(0.95f, 0.95f, 0.95f),
                    booleanRole = BooleanRole.POSITIVE,
                    metaballGroupId = 1,
                    metaballInfluence = 1.25f,
                    material = materialPresets[0]
                ),
                SceneObject(
                    id = "meta_core_2",
                    name = "Chrome Metaball B",
                    type = ObjectType.METABALL,
                    position = Vec3(0.75f, 2.05f, 0.25f),
                    scale = Vec3(0.82f, 0.82f, 0.82f),
                    booleanRole = BooleanRole.POSITIVE,
                    metaballGroupId = 1,
                    metaballInfluence = 1.25f,
                    material = materialPresets[6]
                ),
                SceneObject(
                    id = "meta_core_3",
                    name = "Chrome Metaball C",
                    type = ObjectType.METABALL,
                    position = Vec3(0.22f, 2.68f, 0.45f),
                    scale = Vec3(0.68f, 0.68f, 0.68f),
                    booleanRole = BooleanRole.POSITIVE,
                    metaballGroupId = 1,
                    metaballInfluence = 1.25f,
                    material = materialPresets[1]
                ),
                SceneObject(
                    id = "obj_diamond",
                    name = "Diamond Gem (.OBJ)",
                    type = ObjectType.MESH,
                    position = Vec3(2.35f, 1.55f, -0.35f),
                    scale = Vec3(0.92f, 1.05f, 0.92f),
                    rotation = Vec3(12f, 25f, -8f),
                    material = materialPresets[1],
                    meshData = ObjMeshParser.createDiamondGemMesh()
                ),
                SceneObject(
                    id = "oasis_light",
                    name = "Sunset Rim Light",
                    type = ObjectType.LIGHT,
                    position = Vec3(4.2f, 4.4f, 3.6f),
                    scale = Vec3(0.42f, 0.42f, 0.42f),
                    material = MaterialSpec(name = "Light", diffuseColor = 0xFFFFD8A8),
                    lightIntensity = 1.4f
                )
            )
        )
        return baseScene.copy(
            animation = AnimationEvaluator.createTurntableDemoTrack(baseScene, "obj_diamond")
        )
    }

    fun newObject(type: ObjectType, existingCount: Int): SceneObject {
        val id = "obj_${UUID.randomUUID().toString().take(8)}"
        val index = existingCount + 1
        val spreadX = ((existingCount % 5) - 2) * 0.9f
        val spreadZ = -((existingCount / 5) % 3) * 1.1f
        return when (type) {
            ObjectType.SPHERE -> SceneObject(
                id = id,
                name = "Sphere $index",
                type = type,
                position = Vec3(spreadX, 1.2f, spreadZ),
                scale = Vec3(1.0f, 1.0f, 1.0f),
                material = materialPresets[0]
            )
            ObjectType.CUBE -> SceneObject(
                id = id,
                name = "Cube $index",
                type = type,
                position = Vec3(spreadX, 1.0f, spreadZ),
                scale = Vec3(1.0f, 1.0f, 1.0f),
                material = materialPresets[5]
            )
            ObjectType.CYLINDER -> SceneObject(
                id = id,
                name = "Cylinder $index",
                type = type,
                position = Vec3(spreadX, 1.2f, spreadZ),
                scale = Vec3(0.8f, 1.4f, 0.8f),
                material = materialPresets[6]
            )
            ObjectType.CONE -> SceneObject(
                id = id,
                name = "Cone $index",
                type = type,
                position = Vec3(spreadX, 1.2f, spreadZ),
                scale = Vec3(0.95f, 1.8f, 0.95f),
                material = materialPresets[6]
            )
            ObjectType.TORUS -> SceneObject(
                id = id,
                name = "Torus $index",
                type = type,
                position = Vec3(spreadX, 1.5f, spreadZ),
                scale = Vec3(1.0f, 1.0f, 1.0f),
                rotation = Vec3(70f, 0f, 0f),
                material = materialPresets[1]
            )
            ObjectType.PYRAMID -> SceneObject(
                id = id,
                name = "Pyramid $index",
                type = type,
                position = Vec3(spreadX, 1.0f, spreadZ),
                scale = Vec3(1.1f, 1.8f, 1.1f),
                material = materialPresets[5]
            )
            ObjectType.TERRAIN -> SceneObject(
                id = id,
                name = "Terrain $index",
                type = type,
                position = Vec3(0f, -0.1f, -4.5f),
                scale = Vec3(8.5f, 3.6f, 8.5f),
                material = materialPresets[3],
                terrainData = TerrainData(
                    heights = TerrainGenerator.generate(TerrainPresetType.FRACTAL_MOUNTAIN, 30 + existingCount * 13),
                    presetType = TerrainPresetType.FRACTAL_MOUNTAIN,
                    seed = 30 + existingCount * 13
                )
            )
            ObjectType.LATTICE -> SceneObject(
                id = id,
                name = "Sym. Lattice $index",
                type = type,
                position = Vec3(spreadX, 1.45f, spreadZ - 1.2f),
                scale = Vec3(3.4f, 1.4f, 3.4f),
                material = materialPresets[5],
                terrainData = TerrainData(
                    heights = TerrainGenerator.roundEdges(
                        TerrainGenerator.generate(TerrainPresetType.RIDGED_ALPINE, 55 + existingCount * 17),
                        TerrainGenerator.RESOLUTION
                    ),
                    presetType = TerrainPresetType.RIDGED_ALPINE,
                    seed = 55 + existingCount * 17
                )
            )
            ObjectType.METABALL -> SceneObject(
                id = id,
                name = "Metaball $index",
                type = type,
                position = Vec3(spreadX * 0.65f, 1.55f + (existingCount % 3) * 0.35f, spreadZ * 0.5f),
                scale = Vec3(0.9f, 0.9f, 0.9f),
                booleanRole = BooleanRole.POSITIVE,
                metaballGroupId = 1,
                metaballInfluence = 1.25f,
                material = materialPresets[0]
            )
            ObjectType.TREE -> SceneObject(
                id = id,
                name = "Tree $index",
                type = type,
                position = Vec3(spreadX, 0.0f, spreadZ - 0.8f),
                scale = Vec3(1.1f, 1.3f, 1.1f),
                material = MaterialSpec(name = "Tree Foliage", diffuseColor = 0xFF2E6F40, specular = 0.2f),
                treeSpec = TreeSpec(
                    species = TreeSpecies.entries[existingCount % TreeSpecies.entries.size],
                    seed = 101 + existingCount * 19
                )
            )
            ObjectType.MESH -> SceneObject(
                id = id,
                name = "Icosa Crystal $index",
                type = type,
                position = Vec3(spreadX, 1.4f, spreadZ),
                scale = Vec3(1.05f, 1.05f, 1.05f),
                material = materialPresets[0],
                meshData = ObjMeshParser.createIcosahedronMesh()
            )
            ObjectType.GROUND_PLANE -> SceneObject(
                id = id,
                name = "Ground Plane",
                type = type,
                position = Vec3(0f, 0f, 0f),
                scale = Vec3(1f, 1f, 1f),
                material = materialPresets[2]
            )
            ObjectType.WATER_PLANE -> SceneObject(
                id = id,
                name = "Water Plane",
                type = type,
                position = Vec3(0f, 0.05f, 0f),
                scale = Vec3(1f, 1f, 1f),
                material = materialPresets[4]
            )
            ObjectType.LIGHT -> SceneObject(
                id = id,
                name = "Radial Light $index",
                type = type,
                position = Vec3(spreadX, 3.8f, spreadZ + 2.0f),
                scale = Vec3(0.4f, 0.4f, 0.4f),
                material = MaterialSpec(name = "Light", diffuseColor = 0xFFFFE5A0),
                lightIntensity = 1.6f
            )
        }
    }
}
