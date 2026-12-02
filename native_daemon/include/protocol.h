#pragma once
#include <cstdint>

namespace esp {

constexpr uint32_t PACKET_MAGIC = 0x464C3834; // "FL84"
constexpr uint16_t PACKET_VERSION = 1;
constexpr int MAX_ENTITIES = 128;
constexpr int BONE_COUNT = 14;
constexpr const char* SOCKET_NAME = "farlight84_esp_ipc";

// Entity type flags
constexpr uint8_t TYPE_PLAYER = 1;
constexpr uint8_t TYPE_BOT = 2;
constexpr uint8_t TYPE_VEHICLE = 3;

#pragma pack(push, 1)
struct BonePoint {
    float x;
    float y;
    uint8_t valid;
};

struct EntityPacket {
    uint8_t type;          // TYPE_PLAYER, TYPE_BOT, TYPE_VEHICLE
    uint8_t visible;       // 1 if in front of camera
    uint8_t isKnocked;     // 1 if health <= 0 or downed
    uint8_t hasSkeleton;   // 1 if bone points populated
    int32_t teamId;
    float distance;        // meters
    float health;
    float maxHealth;
    float headX;           // screen X of top/head
    float headY;           // screen Y of top/head
    float footX;           // screen X of bottom/feet
    float footY;           // screen Y of bottom/feet
    float angleRad;        // bearing relative to screen center for 360 alert
    char name[32];         // UTF-8 null-terminated
    BonePoint bones[BONE_COUNT];
};

struct FrameHeader {
    uint32_t magic;
    uint16_t version;
    uint16_t entityCount;
    uint32_t gamePid;
    uint64_t libBase;
    uint16_t playerCount;
    uint16_t botCount;
    uint16_t vehicleCount;
    uint8_t statusCode;    // 0=waiting_game, 1=waiting_offsets, 2=reading_ok, 3=demo_mode
    uint8_t reserved;
};

struct FramePacket {
    FrameHeader header;
    EntityPacket entities[MAX_ENTITIES];
};
#pragma pack(pop)

static_assert(sizeof(FrameHeader) == 28, "FrameHeader must be 28 bytes");
static_assert(sizeof(EntityPacket) == 198, "EntityPacket must be 198 bytes");

} // namespace esp
