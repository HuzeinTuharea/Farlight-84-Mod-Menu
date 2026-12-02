#include "ue4.h"
#include <algorithm>
#include <cctype>
#include <cmath>
#include <cstdlib>
#include <cstring>
#include <fstream>
#include <sstream>

namespace esp {

namespace {
constexpr float PI = 3.14159265358979323846f;
constexpr float DEG2RAD = PI / 180.0f;

std::string trim(const std::string& s) {
    size_t b = 0;
    while (b < s.size() && std::isspace(static_cast<unsigned char>(s[b]))) ++b;
    size_t e = s.size();
    while (e > b && std::isspace(static_cast<unsigned char>(s[e - 1]))) --e;
    return s.substr(b, e - b);
}

bool extractJsonString(const std::string& json, const std::string& key, std::string& out) {
    std::string needle = "\"" + key + "\"";
    size_t pos = json.find(needle);
    if (pos == std::string::npos) return false;
    pos = json.find(':', pos + needle.size());
    if (pos == std::string::npos) return false;
    size_t q1 = json.find('"', pos + 1);
    if (q1 == std::string::npos) return false;
    size_t q2 = json.find('"', q1 + 1);
    if (q2 == std::string::npos) return false;
    out = json.substr(q1 + 1, q2 - q1 - 1);
    return true;
}

bool extractJsonUInt64(const std::string& json, const std::string& key, uint64_t& out) {
    std::string strVal;
    if (extractJsonString(json, key, strVal)) {
        strVal = trim(strVal);
        if (strVal.empty()) return false;
        out = std::strtoull(strVal.c_str(), nullptr, 0);
        return true;
    }
    std::string needle = "\"" + key + "\"";
    size_t pos = json.find(needle);
    if (pos == std::string::npos) return false;
    pos = json.find(':', pos + needle.size());
    if (pos == std::string::npos) return false;
    size_t start = pos + 1;
    while (start < json.size() && std::isspace(static_cast<unsigned char>(json[start]))) ++start;
    if (start >= json.size()) return false;
    char* endPtr = nullptr;
    unsigned long long val = std::strtoull(json.c_str() + start, &endPtr, 0);
    if (endPtr == json.c_str() + start) return false;
    out = static_cast<uint64_t>(val);
    return true;
}

bool extractJsonBool(const std::string& json, const std::string& key, bool& out) {
    std::string needle = "\"" + key + "\"";
    size_t pos = json.find(needle);
    if (pos == std::string::npos) return false;
    pos = json.find(':', pos + needle.size());
    if (pos == std::string::npos) return false;
    size_t start = pos + 1;
    while (start < json.size() && std::isspace(static_cast<unsigned char>(json[start]))) ++start;
    if (json.compare(start, 4, "true") == 0) {
        out = true;
        return true;
    }
    if (json.compare(start, 5, "false") == 0) {
        out = false;
        return true;
    }
    return false;
}

bool containsCaseInsensitive(const std::string& haystack, const char* needle) {
    std::string h = haystack;
    std::string n = needle;
    std::transform(h.begin(), h.end(), h.begin(), [](unsigned char c) { return static_cast<char>(std::tolower(c)); });
    std::transform(n.begin(), n.end(), n.begin(), [](unsigned char c) { return static_cast<char>(std::tolower(c)); });
    return h.find(n) != std::string::npos;
}

} // namespace

bool UE4Offsets::loadFromJsonFile(const std::string& path) {
    std::ifstream ifs(path);
    if (!ifs.is_open()) return false;
    std::stringstream ss;
    ss << ifs.rdbuf();
    std::string content = ss.str();

    extractJsonString(content, "packageName", packageName);
    extractJsonString(content, "targetLib", targetLib);
    extractJsonUInt64(content, "gWorld", gWorld);
    extractJsonUInt64(content, "gNames", gNames);
    extractJsonUInt64(content, "persistentLevel", persistentLevel);
    extractJsonUInt64(content, "actorArray", actorArray);
    extractJsonUInt64(content, "actorCount", actorCount);
    extractJsonUInt64(content, "owningGameInstance", owningGameInstance);
    extractJsonUInt64(content, "localPlayers", localPlayers);
    extractJsonUInt64(content, "playerController", playerController);
    extractJsonUInt64(content, "acknowledgedPawn", acknowledgedPawn);
    extractJsonUInt64(content, "playerCameraManager", playerCameraManager);
    extractJsonUInt64(content, "cameraCachePrivate", cameraCachePrivate);
    extractJsonUInt64(content, "povOffsetInCache", povOffsetInCache);
    extractJsonUInt64(content, "rootComponent", rootComponent);
    extractJsonUInt64(content, "relativeLocation", relativeLocation);
    extractJsonUInt64(content, "mesh", mesh);
    extractJsonUInt64(content, "componentToWorld", componentToWorld);
    extractJsonUInt64(content, "boneArray", boneArray);
    extractJsonUInt64(content, "playerState", playerState);
    extractJsonUInt64(content, "health", health);
    extractJsonUInt64(content, "maxHealth", maxHealth);
    extractJsonUInt64(content, "teamId", teamId);
    extractJsonUInt64(content, "bIsBot", bIsBot);
    extractJsonUInt64(content, "playerNamePrivate", playerNamePrivate);

    extractJsonBool(content, "enableSkeleton", enableSkeleton);
    extractJsonBool(content, "enableVehicles", enableVehicles);
    extractJsonBool(content, "demoMode", demoMode);

    uint64_t tmp = 0;
    if (extractJsonUInt64(content, "screenWidth", tmp) && tmp >= 320 && tmp <= 8192) {
        screenWidth = static_cast<int>(tmp);
    }
    if (extractJsonUInt64(content, "screenHeight", tmp) && tmp >= 320 && tmp <= 8192) {
        screenHeight = static_cast<int>(tmp);
    }
    if (extractJsonUInt64(content, "targetFps", tmp) && tmp >= 15 && tmp <= 120) {
        targetFps = static_cast<int>(tmp);
    }
    return true;
}

Matrix4x4 UE4Reader::transformToMatrix(const FTransform& t) {
    Matrix4x4 m{};
    m.m[3][0] = t.translation.x;
    m.m[3][1] = t.translation.y;
    m.m[3][2] = t.translation.z;

    float x2 = t.rotation.x + t.rotation.x;
    float y2 = t.rotation.y + t.rotation.y;
    float z2 = t.rotation.z + t.rotation.z;

    float xx2 = t.rotation.x * x2;
    float yy2 = t.rotation.y * y2;
    float zz2 = t.rotation.z * z2;

    m.m[0][0] = (1.0f - (yy2 + zz2)) * t.scale3D.x;
    m.m[1][1] = (1.0f - (xx2 + zz2)) * t.scale3D.y;
    m.m[2][2] = (1.0f - (xx2 + yy2)) * t.scale3D.z;

    float yz2 = t.rotation.y * z2;
    float wx2 = t.rotation.w * x2;
    m.m[2][1] = (yz2 - wx2) * t.scale3D.z;
    m.m[1][2] = (yz2 + wx2) * t.scale3D.y;

    float xy2 = t.rotation.x * y2;
    float wz2 = t.rotation.w * z2;
    m.m[1][0] = (xy2 - wz2) * t.scale3D.y;
    m.m[0][1] = (xy2 + wz2) * t.scale3D.x;

    float xz2 = t.rotation.x * z2;
    float wy2 = t.rotation.w * y2;
    m.m[2][0] = (xz2 + wy2) * t.scale3D.z;
    m.m[0][2] = (xz2 - wy2) * t.scale3D.x;

    m.m[0][3] = 0.0f;
    m.m[1][3] = 0.0f;
    m.m[2][3] = 0.0f;
    m.m[3][3] = 1.0f;
    return m;
}

Matrix4x4 UE4Reader::multiplyMatrix(const Matrix4x4& a, const Matrix4x4& b) {
    Matrix4x4 out{};
    for (int r = 0; r < 4; ++r) {
        for (int c = 0; c < 4; ++c) {
            out.m[r][c] = a.m[r][0] * b.m[0][c] +
                          a.m[r][1] * b.m[1][c] +
                          a.m[r][2] * b.m[2][c] +
                          a.m[r][3] * b.m[3][c];
        }
    }
    return out;
}

bool UE4Reader::readBoneWorldPos(const ProcessMemory& mem, uint64_t boneArrayPtr, int boneIdx,
                                 const Matrix4x4& compToWorldMat, Vec3& outWorld) const {
    if (!ProcessMemory::isValidPointer(boneArrayPtr) || boneIdx < 0 || boneIdx > 256) return false;
    FTransform boneTrans{};
    if (!mem.read(boneArrayPtr + static_cast<uint64_t>(boneIdx) * sizeof(FTransform), boneTrans)) {
        return false;
    }
    Matrix4x4 boneMat = transformToMatrix(boneTrans);
    Matrix4x4 worldMat = multiplyMatrix(boneMat, compToWorldMat);
    outWorld.x = worldMat.m[3][0];
    outWorld.y = worldMat.m[3][1];
    outWorld.z = worldMat.m[3][2];
    return std::isfinite(outWorld.x) && std::isfinite(outWorld.y) && std::isfinite(outWorld.z);
}

bool UE4Reader::worldToScreen(const Vec3& worldPos, const MinimalViewInfo& pov,
                              int screenW, int screenH,
                              float& outX, float& outY, float& outAngleRad) const {
    float radPitch = pov.rotation.pitch * DEG2RAD;
    float radYaw = pov.rotation.yaw * DEG2RAD;
    float radRoll = pov.rotation.roll * DEG2RAD;

    float sp = std::sin(radPitch), cp = std::cos(radPitch);
    float sy = std::sin(radYaw), cy = std::cos(radYaw);
    float sr = std::sin(radRoll), cr = std::cos(radRoll);

    Vec3 vAxisX { cp * cy, cp * sy, sp };
    Vec3 vAxisY { sr * sp * cy - cr * sy, sr * sp * sy + cr * cy, -sr * cp };
    Vec3 vAxisZ { -(cr * sp * cy + sr * sy), cy * sr - cr * sp * sy, cr * cp };

    Vec3 delta {
        worldPos.x - pov.location.x,
        worldPos.y - pov.location.y,
        worldPos.z - pov.location.z
    };

    float transX = delta.x * vAxisY.x + delta.y * vAxisY.y + delta.z * vAxisY.z;
    float transY = delta.x * vAxisZ.x + delta.y * vAxisZ.y + delta.z * vAxisZ.z;
    float transZ = delta.x * vAxisX.x + delta.y * vAxisX.y + delta.z * vAxisX.z;

    outAngleRad = std::atan2(transX, transZ);

    if (transZ < 1.0f) {
        return false;
    }

    float fov = (pov.fov > 10.0f && pov.fov < 160.0f) ? pov.fov : 90.0f;
    float screenCenterX = screenW * 0.5f;
    float screenCenterY = screenH * 0.5f;
    float fovFactor = screenCenterX / std::tan(fov * 0.5f * DEG2RAD);

    outX = screenCenterX + transX * (fovFactor / transZ);
    outY = screenCenterY - transY * (fovFactor / transZ);

    return std::isfinite(outX) && std::isfinite(outY);
}

std::string UE4Reader::readFString(const ProcessMemory& mem, uint64_t fstringAddr) const {
    uint64_t dataPtr = mem.readValue<uint64_t>(fstringAddr);
    int32_t count = mem.readValue<int32_t>(fstringAddr + 8);
    if (!ProcessMemory::isValidPointer(dataPtr) || count <= 0 || count > 64) {
        return "";
    }
    uint16_t utf16[64]{};
    int toRead = std::min(count, 31);
    if (!mem.readRaw(dataPtr, utf16, static_cast<size_t>(toRead) * sizeof(uint16_t))) {
        return "";
    }
    std::string out;
    out.reserve(static_cast<size_t>(toRead));
    for (int i = 0; i < toRead; ++i) {
        if (utf16[i] == 0) break;
        if (utf16[i] >= 32 && utf16[i] < 127) {
            out.push_back(static_cast<char>(utf16[i]));
        } else {
            out.push_back('?');
        }
    }
    return out;
}

std::string UE4Reader::readFName(const ProcessMemory& mem, uint64_t gNamesAddr, int32_t nameIndex) const {
    if (!ProcessMemory::isValidPointer(gNamesAddr) || nameIndex <= 0 || nameIndex > 0x400000) {
        return "";
    }
    uint32_t chunkOffset = static_cast<uint32_t>(nameIndex) >> 16;
    uint16_t nameOffset = static_cast<uint16_t>(nameIndex & 0xFFFF);

    uint64_t namePoolChunk = mem.readValue<uint64_t>(gNamesAddr + 0x10 + static_cast<uint64_t>(chunkOffset) * 8);
    if (!ProcessMemory::isValidPointer(namePoolChunk)) {
        return "";
    }
    uint64_t entryOffset = namePoolChunk + static_cast<uint64_t>(nameOffset) * 2;
    uint16_t header = mem.readValue<uint16_t>(entryOffset);
    int len = header >> 6;
    if (len <= 0 || len > 63) return "";

    char buf[64]{};
    if (!mem.readRaw(entryOffset + 2, buf, static_cast<size_t>(len))) {
        return "";
    }
    buf[len] = '\0';
    return std::string(buf);
}

void UE4Reader::collectFrame(const ProcessMemory& mem, uint64_t libBase,
                             const UE4Offsets& cfg, FramePacket& outPacket) {
    std::memset(&outPacket, 0, sizeof(outPacket));
    outPacket.header.magic = PACKET_MAGIC;
    outPacket.header.version = PACKET_VERSION;
    outPacket.header.gamePid = static_cast<uint32_t>(mem.pid());
    outPacket.header.libBase = libBase;

    if (cfg.gWorld == 0 || libBase == 0) {
        outPacket.header.statusCode = 1;
        return;
    }

    uint64_t uWorld = mem.readValue<uint64_t>(libBase + cfg.gWorld);
    if (!ProcessMemory::isValidPointer(uWorld)) {
        outPacket.header.statusCode = 1;
        return;
    }

    uint64_t persistentLevel = mem.readValue<uint64_t>(uWorld + cfg.persistentLevel);
    if (!ProcessMemory::isValidPointer(persistentLevel)) {
        outPacket.header.statusCode = 1;
        return;
    }

    uint64_t gameInstance = mem.readValue<uint64_t>(uWorld + cfg.owningGameInstance);
    uint64_t localPlayersArr = mem.readValue<uint64_t>(gameInstance + cfg.localPlayers);
    uint64_t localPlayer = mem.readValue<uint64_t>(localPlayersArr);
    uint64_t playerController = mem.readValue<uint64_t>(localPlayer + cfg.playerController);
    uint64_t localPawn = mem.readValue<uint64_t>(playerController + cfg.acknowledgedPawn);
    uint64_t cameraManager = mem.readValue<uint64_t>(playerController + cfg.playerCameraManager);

    if (!ProcessMemory::isValidPointer(cameraManager)) {
        outPacket.header.statusCode = 1;
        return;
    }

    MinimalViewInfo pov{};
    if (!mem.read(cameraManager + cfg.cameraCachePrivate + cfg.povOffsetInCache, pov)) {
        outPacket.header.statusCode = 1;
        return;
    }

    int32_t localTeamId = -1;
    if (ProcessMemory::isValidPointer(localPawn)) {
        localTeamId = mem.readValue<int32_t>(localPawn + cfg.teamId, -1);
    }

    uint64_t actorArrayPtr = mem.readValue<uint64_t>(persistentLevel + cfg.actorArray);
    int32_t actorCount = mem.readValue<int32_t>(persistentLevel + cfg.actorCount);
    if (!ProcessMemory::isValidPointer(actorArrayPtr) || actorCount <= 0) {
        outPacket.header.statusCode = 2;
        return;
    }

    int32_t safeCount = std::min(actorCount, 2048);
    uint64_t gNamesAddr = (cfg.gNames != 0) ? (libBase + cfg.gNames) : 0;

    uint16_t outIdx = 0;
    uint16_t players = 0;
    uint16_t bots = 0;
    uint16_t vehicles = 0;

    for (int32_t i = 0; i < safeCount && outIdx < MAX_ENTITIES; ++i) {
        uint64_t actor = mem.readValue<uint64_t>(actorArrayPtr + static_cast<uint64_t>(i) * 8);
        if (!ProcessMemory::isValidPointer(actor) || actor == localPawn) continue;

        uint64_t rootComp = mem.readValue<uint64_t>(actor + cfg.rootComponent);
        if (!ProcessMemory::isValidPointer(rootComp)) continue;

        Vec3 pos{};
        if (!mem.read(rootComp + cfg.relativeLocation, pos)) continue;
        if (!std::isfinite(pos.x) || !std::isfinite(pos.y) || !std::isfinite(pos.z)) continue;
        if (pos.x == 0.0f && pos.y == 0.0f && pos.z == 0.0f) continue;

        float dx = pos.x - pov.location.x;
        float dy = pos.y - pov.location.y;
        float dz = pos.z - pov.location.z;
        float distMeters = std::sqrt(dx * dx + dy * dy + dz * dz) * 0.01f;
        if (distMeters < 1.0f || distMeters > 600.0f) continue;

        float maxHp = mem.readValue<float>(actor + cfg.maxHealth, 0.0f);
        float hp = mem.readValue<float>(actor + cfg.health, 0.0f);

        bool looksLikeCharacter = (maxHp >= 50.0f && maxHp <= 500.0f && hp >= 0.0f && hp <= maxHp + 1.0f);
        std::string className;
        if (gNamesAddr != 0) {
            int32_t fnameIdx = mem.readValue<int32_t>(actor + 0x18, 0);
            className = readFName(mem, gNamesAddr, fnameIdx);
        }

        bool isVehicle = false;
        if (!looksLikeCharacter && cfg.enableVehicles && !className.empty()) {
            if (containsCaseInsensitive(className, "vehicle") ||
                containsCaseInsensitive(className, "rover") ||
                containsCaseInsensitive(className, "warspider") ||
                containsCaseInsensitive(className, "hover") ||
                containsCaseInsensitive(className, "car") ||
                containsCaseInsensitive(className, "buggy")) {
                isVehicle = true;
            }
        }

        if (!looksLikeCharacter && !isVehicle) continue;

        EntityPacket& ent = outPacket.entities[outIdx];
        std::memset(&ent, 0, sizeof(ent));
        ent.distance = distMeters;

        if (isVehicle) {
            ent.type = TYPE_VEHICLE;
            float sx = 0, sy = 0, angle = 0;
            ent.visible = worldToScreen(pos, pov, cfg.screenWidth, cfg.screenHeight, sx, sy, angle) ? 1 : 0;
            ent.headX = sx;
            ent.headY = sy;
            ent.footX = sx;
            ent.footY = sy;
            ent.angleRad = angle;
            std::string label = className.empty() ? "Vehicle" : className;
            std::strncpy(ent.name, label.c_str(), sizeof(ent.name) - 1);
            vehicles++;
            outIdx++;
            continue;
        }

        int32_t teamId = mem.readValue<int32_t>(actor + cfg.teamId, -1);
        if (localTeamId >= 0 && teamId == localTeamId) continue;

        uint8_t botFlag = mem.readValue<uint8_t>(actor + cfg.bIsBot, 0);
        bool isBot = (botFlag != 0) || containsCaseInsensitive(className, "bot") || containsCaseInsensitive(className, "ai");

        ent.type = isBot ? TYPE_BOT : TYPE_PLAYER;
        ent.teamId = teamId;
        ent.health = hp;
        ent.maxHealth = maxHp;
        ent.isKnocked = (hp <= 0.1f) ? 1 : 0;

        Vec3 headPos { pos.x, pos.y, pos.z + 85.0f };
        Vec3 footPos { pos.x, pos.y, pos.z - 88.0f };

        float hx = 0, hy = 0, fx = 0, fy = 0, angle = 0;
        bool headOk = worldToScreen(headPos, pov, cfg.screenWidth, cfg.screenHeight, hx, hy, angle);
        bool footOk = worldToScreen(footPos, pov, cfg.screenWidth, cfg.screenHeight, fx, fy, angle);

        ent.visible = (headOk || footOk) ? 1 : 0;
        ent.headX = hx;
        ent.headY = hy;
        ent.footX = footOk ? fx : hx;
        ent.footY = footOk ? fy : (hy + 60.0f);
        ent.angleRad = angle;

        std::string pName;
        uint64_t pState = mem.readValue<uint64_t>(actor + cfg.playerState);
        if (ProcessMemory::isValidPointer(pState)) {
            pName = readFString(mem, pState + cfg.playerNamePrivate);
        }
        if (pName.empty()) {
            pName = isBot ? "AI Bot" : "Player";
        }
        std::strncpy(ent.name, pName.c_str(), sizeof(ent.name) - 1);

        if (cfg.enableSkeleton && ent.visible) {
            uint64_t meshPtr = mem.readValue<uint64_t>(actor + cfg.mesh);
            if (ProcessMemory::isValidPointer(meshPtr)) {
                FTransform c2w{};
                uint64_t boneArr = mem.readValue<uint64_t>(meshPtr + cfg.boneArray);
                if (ProcessMemory::isValidPointer(boneArr) && mem.read(meshPtr + cfg.componentToWorld, c2w)) {
                    Matrix4x4 c2wMat = transformToMatrix(c2w);
                    int validBones = 0;
                    for (int b = 0; b < BONE_COUNT; ++b) {
                        Vec3 bWorld{};
                        float bx = 0, by = 0, bAng = 0;
                        if (readBoneWorldPos(mem, boneArr, cfg.boneIndices[b], c2wMat, bWorld) &&
                            worldToScreen(bWorld, pov, cfg.screenWidth, cfg.screenHeight, bx, by, bAng)) {
                            ent.bones[b] = { bx, by, 1 };
                            validBones++;
                        }
                    }
                    if (validBones >= 6) {
                        ent.hasSkeleton = 1;
                    }
                }
            }
        }

        if (isBot) bots++;
        else players++;
        outIdx++;
    }

    outPacket.header.entityCount = outIdx;
    outPacket.header.playerCount = players;
    outPacket.header.botCount = bots;
    outPacket.header.vehicleCount = vehicles;
    outPacket.header.statusCode = 2;
}

void UE4Reader::generateDemoFrame(const UE4Offsets& cfg, FramePacket& outPacket, float elapsedSec) {
    std::memset(&outPacket, 0, sizeof(outPacket));
    outPacket.header.magic = PACKET_MAGIC;
    outPacket.header.version = PACKET_VERSION;
    outPacket.header.gamePid = 9999;
    outPacket.header.libBase = 0x7100000000ULL;
    outPacket.header.statusCode = 3;

    float w = static_cast<float>(cfg.screenWidth);
    float h = static_cast<float>(cfg.screenHeight);

    struct DemoActor {
        uint8_t type;
        const char* name;
        int teamId;
        float baseX;
        float baseY;
        float dist;
        float hp;
        float phase;
    };

    DemoActor actors[] = {
        { TYPE_PLAYER, "SeasonedSpectre", 12, 0.35f, 0.48f, 27.0f, 88.0f, 0.0f },
        { TYPE_BOT,    "RIFT_BOT_01",     4,  0.58f, 0.45f, 17.0f, 62.0f, 1.4f },
        { TYPE_BOT,    "LightCatcherAI",  4,  0.66f, 0.52f, 12.0f, 100.0f, 2.7f },
        { TYPE_PLAYER, "ApexHunter",      9,  0.22f, 0.55f, 41.0f, 34.0f, 4.1f },
        { TYPE_VEHICLE,"WarSpider",       0,  0.79f, 0.58f, 55.0f, 100.0f, 0.8f },
    };

    uint16_t idx = 0;
    uint16_t players = 0, bots = 0, vehicles = 0;

    for (const auto& a : actors) {
        EntityPacket& ent = outPacket.entities[idx++];
        std::memset(&ent, 0, sizeof(ent));
        ent.type = a.type;
        ent.teamId = a.teamId;
        ent.distance = a.dist + std::sin(elapsedSec + a.phase) * 1.5f;
        ent.health = a.hp;
        ent.maxHealth = 100.0f;
        ent.visible = 1;
        std::strncpy(ent.name, a.name, sizeof(ent.name) - 1);

        float cx = w * a.baseX + std::sin(elapsedSec * 0.9f + a.phase) * (w * 0.04f);
        float cy = h * a.baseY + std::cos(elapsedSec * 0.6f + a.phase) * (h * 0.015f);
        float boxH = std::clamp(2200.0f / std::max(ent.distance, 6.0f), 48.0f, 240.0f);

        ent.headX = cx;
        ent.headY = cy - boxH * 0.5f;
        ent.footX = cx;
        ent.footY = cy + boxH * 0.5f;
        ent.angleRad = std::atan2(cx - w * 0.5f, h * 0.5f - cy);

        if (a.type != TYPE_VEHICLE) {
            ent.hasSkeleton = 1;
            float bw = boxH * 0.28f;
            float top = ent.headY;
            ent.bones[0]  = { cx, top + boxH * 0.08f, 1 };
            ent.bones[1]  = { cx, top + boxH * 0.18f, 1 };
            ent.bones[2]  = { cx, top + boxH * 0.34f, 1 };
            ent.bones[3]  = { cx, top + boxH * 0.54f, 1 };
            ent.bones[4]  = { cx - bw * 0.65f, top + boxH * 0.22f, 1 };
            ent.bones[5]  = { cx - bw * 0.90f, top + boxH * 0.38f, 1 };
            ent.bones[6]  = { cx - bw * 0.70f, top + boxH * 0.50f, 1 };
            ent.bones[7]  = { cx + bw * 0.65f, top + boxH * 0.22f, 1 };
            ent.bones[8]  = { cx + bw * 0.90f, top + boxH * 0.38f, 1 };
            ent.bones[9]  = { cx + bw * 0.70f, top + boxH * 0.50f, 1 };
            ent.bones[10] = { cx - bw * 0.42f, top + boxH * 0.76f, 1 };
            ent.bones[11] = { cx - bw * 0.48f, top + boxH * 0.98f, 1 };
            ent.bones[12] = { cx + bw * 0.42f, top + boxH * 0.76f, 1 };
            ent.bones[13] = { cx + bw * 0.48f, top + boxH * 0.98f, 1 };
        }

        if (a.type == TYPE_PLAYER) players++;
        else if (a.type == TYPE_BOT) bots++;
        else vehicles++;
    }

    EntityPacket& off = outPacket.entities[idx++];
    std::memset(&off, 0, sizeof(off));
    off.type = TYPE_PLAYER;
    off.visible = 0;
    off.distance = 38.0f;
    off.health = 100.0f;
    off.maxHealth = 100.0f;
    off.angleRad = 2.4f + std::sin(elapsedSec * 0.5f) * 0.4f;
    std::strncpy(off.name, "Flanker360", sizeof(off.name) - 1);
    players++;

    outPacket.header.entityCount = idx;
    outPacket.header.playerCount = players;
    outPacket.header.botCount = bots;
    outPacket.header.vehicleCount = vehicles;
}

} // namespace esp
