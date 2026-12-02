package com.farlight.rootesp.model

import java.nio.ByteBuffer
import java.nio.ByteOrder

data class BonePoint(
    val x: Float,
    val y: Float,
    val valid: Boolean
)

data class EspEntity(
    val type: Int,
    val visible: Boolean,
    val isKnocked: Boolean,
    val hasSkeleton: Boolean,
    val teamId: Int,
    val distance: Float,
    val health: Float,
    val maxHealth: Float,
    val headX: Float,
    val headY: Float,
    val footX: Float,
    val footY: Float,
    val angleRad: Float,
    val name: String,
    val bones: Array<BonePoint>
)

data class EspFrame(
    val gamePid: Int = 0,
    val libBase: Long = 0L,
    val playerCount: Int = 0,
    val botCount: Int = 0,
    val vehicleCount: Int = 0,
    val statusCode: Int = 0,
    val entities: List<EspEntity> = emptyList()
) {
    companion object {
        const val PACKET_MAGIC = 0x464C3834
        const val HEADER_SIZE = 28
        const val BONE_COUNT = 14
        const val ENTITY_SIZE = 198

        fun parseHeader(bytes: ByteArray): FrameHeaderMeta? {
            if (bytes.size < HEADER_SIZE) return null
            val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            val magic = bb.int
            if (magic != PACKET_MAGIC) return null
            val version = bb.short.toInt() and 0xFFFF
            val entityCount = (bb.short.toInt() and 0xFFFF).coerceAtMost(128)
            val gamePid = bb.int
            val libBase = bb.long
            val playerCount = bb.short.toInt() and 0xFFFF
            val botCount = bb.short.toInt() and 0xFFFF
            val vehicleCount = bb.short.toInt() and 0xFFFF
            val statusCode = bb.get().toInt() and 0xFF
            bb.get() // reserved
            return FrameHeaderMeta(version, entityCount, gamePid, libBase, playerCount, botCount, vehicleCount, statusCode)
        }

        fun parseEntities(meta: FrameHeaderMeta, payload: ByteArray): EspFrame {
            val bb = ByteBuffer.wrap(payload).order(ByteOrder.LITTLE_ENDIAN)
            val list = ArrayList<EspEntity>(meta.entityCount)
            val nameBuf = ByteArray(32)

            for (i in 0 until meta.entityCount) {
                val type = bb.get().toInt() and 0xFF
                val visible = bb.get().toInt() != 0
                val isKnocked = bb.get().toInt() != 0
                val hasSkeleton = bb.get().toInt() != 0
                val teamId = bb.int
                val distance = bb.float
                val health = bb.float
                val maxHealth = bb.float
                val headX = bb.float
                val headY = bb.float
                val footX = bb.float
                val footY = bb.float
                val angleRad = bb.float
                bb.get(nameBuf)
                val nullIdx = nameBuf.indexOf(0).let { if (it < 0) 32 else it }
                val name = String(nameBuf, 0, nullIdx, Charsets.UTF_8)

                val bones = Array(BONE_COUNT) {
                    val bx = bb.float
                    val by = bb.float
                    val bv = bb.get().toInt() != 0
                    BonePoint(bx, by, bv)
                }

                list.add(
                    EspEntity(
                        type = type,
                        visible = visible,
                        isKnocked = isKnocked,
                        hasSkeleton = hasSkeleton,
                        teamId = teamId,
                        distance = distance,
                        health = health,
                        maxHealth = maxHealth,
                        headX = headX,
                        headY = headY,
                        footX = footX,
                        footY = footY,
                        angleRad = angleRad,
                        name = name,
                        bones = bones
                    )
                )
            }

            return EspFrame(
                gamePid = meta.gamePid,
                libBase = meta.libBase,
                playerCount = meta.playerCount,
                botCount = meta.botCount,
                vehicleCount = meta.vehicleCount,
                statusCode = meta.statusCode,
                entities = list
            )
        }
    }
}

data class FrameHeaderMeta(
    val version: Int,
    val entityCount: Int,
    val gamePid: Int,
    val libBase: Long,
    val playerCount: Int,
    val botCount: Int,
    val vehicleCount: Int,
    val statusCode: Int
)
