#pragma once
#include "memory.h"
#include "offsets.h"
#include "protocol.h"
#include <string>

namespace esp {

struct Vec3 {
    float x = 0.0f;
    float y = 0.0f;
    float z = 0.0f;
};

struct Rotator {
    float pitch = 0.0f;
    float yaw = 0.0f;
    float roll = 0.0f;
};

struct MinimalViewInfo {
    Vec3 location;
    Rotator rotation;
    float fov = 90.0f;
};

struct Quat {
    float x, y, z, w;
};

struct FTransform {
    Quat rotation;
    Vec3 translation;
    float pad0;
    Vec3 scale3D;
    float pad1;
};

struct Matrix4x4 {
    float m[4][4];
};

class UE4Reader {
public:
    void collectFrame(const ProcessMemory& mem, uint64_t libBase, const UE4Offsets& cfg, FramePacket& outPacket);
    void generateDemoFrame(const UE4Offsets& cfg, FramePacket& outPacket, float elapsedSec);

private:
    bool worldToScreen(const Vec3& worldPos, const MinimalViewInfo& pov, int screenW, int screenH,
                       float& outX, float& outY, float& outAngleRad) const;
    std::string readFString(const ProcessMemory& mem, uint64_t fstringAddr) const;
    std::string readFName(const ProcessMemory& mem, uint64_t gNamesAddr, int32_t nameIndex) const;
    bool readBoneWorldPos(const ProcessMemory& mem, uint64_t boneArrayPtr, int boneIdx,
                          const Matrix4x4& compToWorldMat, Vec3& outWorld) const;
    static Matrix4x4 transformToMatrix(const FTransform& t);
    static Matrix4x4 multiplyMatrix(const Matrix4x4& a, const Matrix4x4& b);
};

} // namespace esp
