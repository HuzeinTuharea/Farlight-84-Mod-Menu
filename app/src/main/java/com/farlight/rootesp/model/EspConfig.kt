package com.farlight.rootesp.model

import android.graphics.Color
import org.json.JSONObject

enum class LineMode(val label: String) {
    OFF("Off"),
    TOP("Top"),
    CENTER("Center"),
    BOTTOM("Bottom")
}

enum class BoxMode(val label: String) {
    OFF("Deactivate"),
    BOX_2D("2D Box"),
    CORNER("Corner Box")
}

data class EspSettings(
    var espDistance: Boolean = true,
    var espName: Boolean = true,
    var espTeam: Boolean = true,
    var esp360Alert: Boolean = true,
    var espSkeleton: Boolean = false,
    var espHealth: Boolean = true,
    var espCount: Boolean = true,
    var lineMode: LineMode = LineMode.TOP,
    var boxMode: BoxMode = BoxMode.CORNER,

    var vehicleDistance: Boolean = true,
    var vehicleName: Boolean = true,

    var playerColor: Int = Color.parseColor("#FF2D2D"),
    var botColor: Int = Color.parseColor("#D4FF00"),
    var vehicleColor: Int = Color.parseColor("#2979FF"),
    var knockedColor: Int = Color.parseColor("#FF9100"),
    var lineThickness: Float = 2.4f,

    var demoMode: Boolean = false
)

data class UE4OffsetsConfig(
    var packageName: String = "com.miraclegames.farlight84",
    var targetLib: String = "libUE4.so",
    var gWorld: String = "0x0",
    var gNames: String = "0x0",
    var persistentLevel: String = "0x30",
    var actorArray: String = "0x98",
    var actorCount: String = "0xA0",
    var owningGameInstance: String = "0x180",
    var localPlayers: String = "0x38",
    var playerController: String = "0x30",
    var acknowledgedPawn: String = "0x2A0",
    var playerCameraManager: String = "0x2B8",
    var cameraCachePrivate: String = "0x1AF0",
    var povOffsetInCache: String = "0x10",
    var rootComponent: String = "0x130",
    var relativeLocation: String = "0x11C",
    var mesh: String = "0x280",
    var componentToWorld: String = "0x1C0",
    var boneArray: String = "0x4A8",
    var playerState: String = "0x240",
    var health: String = "0x620",
    var maxHealth: String = "0x624",
    var teamId: String = "0x3A8",
    var bIsBot: String = "0x222",
    var playerNamePrivate: String = "0x300",
    var enableSkeleton: Boolean = false,
    var enableVehicles: Boolean = true,
    var demoMode: Boolean = false,
    var screenWidth: Int = 2400,
    var screenHeight: Int = 1080,
    var targetFps: Int = 60
) {
    fun toJson(): String {
        val obj = JSONObject()
        obj.put("packageName", packageName)
        obj.put("targetLib", targetLib)
        obj.put("gWorld", gWorld)
        obj.put("gNames", gNames)
        obj.put("persistentLevel", persistentLevel)
        obj.put("actorArray", actorArray)
        obj.put("actorCount", actorCount)
        obj.put("owningGameInstance", owningGameInstance)
        obj.put("localPlayers", localPlayers)
        obj.put("playerController", playerController)
        obj.put("acknowledgedPawn", acknowledgedPawn)
        obj.put("playerCameraManager", playerCameraManager)
        obj.put("cameraCachePrivate", cameraCachePrivate)
        obj.put("povOffsetInCache", povOffsetInCache)
        obj.put("rootComponent", rootComponent)
        obj.put("relativeLocation", relativeLocation)
        obj.put("mesh", mesh)
        obj.put("componentToWorld", componentToWorld)
        obj.put("boneArray", boneArray)
        obj.put("playerState", playerState)
        obj.put("health", health)
        obj.put("maxHealth", maxHealth)
        obj.put("teamId", teamId)
        obj.put("bIsBot", bIsBot)
        obj.put("playerNamePrivate", playerNamePrivate)
        obj.put("enableSkeleton", enableSkeleton)
        obj.put("enableVehicles", enableVehicles)
        obj.put("demoMode", demoMode)
        obj.put("screenWidth", screenWidth)
        obj.put("screenHeight", screenHeight)
        obj.put("targetFps", targetFps)
        return obj.toString(2)
    }

    companion object {
        fun fromJson(raw: String): UE4OffsetsConfig {
            val cfg = UE4OffsetsConfig()
            val obj = JSONObject(raw)
            cfg.packageName = obj.optString("packageName", cfg.packageName)
            cfg.targetLib = obj.optString("targetLib", cfg.targetLib)
            cfg.gWorld = obj.optString("gWorld", cfg.gWorld)
            cfg.gNames = obj.optString("gNames", cfg.gNames)
            cfg.persistentLevel = obj.optString("persistentLevel", cfg.persistentLevel)
            cfg.actorArray = obj.optString("actorArray", cfg.actorArray)
            cfg.actorCount = obj.optString("actorCount", cfg.actorCount)
            cfg.owningGameInstance = obj.optString("owningGameInstance", cfg.owningGameInstance)
            cfg.localPlayers = obj.optString("localPlayers", cfg.localPlayers)
            cfg.playerController = obj.optString("playerController", cfg.playerController)
            cfg.acknowledgedPawn = obj.optString("acknowledgedPawn", cfg.acknowledgedPawn)
            cfg.playerCameraManager = obj.optString("playerCameraManager", cfg.playerCameraManager)
            cfg.cameraCachePrivate = obj.optString("cameraCachePrivate", cfg.cameraCachePrivate)
            cfg.povOffsetInCache = obj.optString("povOffsetInCache", cfg.povOffsetInCache)
            cfg.rootComponent = obj.optString("rootComponent", cfg.rootComponent)
            cfg.relativeLocation = obj.optString("relativeLocation", cfg.relativeLocation)
            cfg.mesh = obj.optString("mesh", cfg.mesh)
            cfg.componentToWorld = obj.optString("componentToWorld", cfg.componentToWorld)
            cfg.boneArray = obj.optString("boneArray", cfg.boneArray)
            cfg.playerState = obj.optString("playerState", cfg.playerState)
            cfg.health = obj.optString("health", cfg.health)
            cfg.maxHealth = obj.optString("maxHealth", cfg.maxHealth)
            cfg.teamId = obj.optString("teamId", cfg.teamId)
            cfg.bIsBot = obj.optString("bIsBot", cfg.bIsBot)
            cfg.playerNamePrivate = obj.optString("playerNamePrivate", cfg.playerNamePrivate)
            cfg.enableSkeleton = obj.optBoolean("enableSkeleton", cfg.enableSkeleton)
            cfg.enableVehicles = obj.optBoolean("enableVehicles", cfg.enableVehicles)
            cfg.demoMode = obj.optBoolean("demoMode", cfg.demoMode)
            cfg.targetFps = obj.optInt("targetFps", cfg.targetFps)
            return cfg
        }
    }
}
