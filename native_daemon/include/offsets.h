#pragma once
#include <cstdint>
#include <string>

namespace esp {

struct UE4Offsets {
    std::string packageName = "com.miraclegames.farlight84";
    std::string targetLib = "libUE4.so";

    // Core UE4 Global Pointers (relative to libUE4.so base)
    // NOTE: Must be updated per Farlight 84 game patch via app Offsets UI or offsets.json
    uint64_t gWorld = 0x0;
    uint64_t gNames = 0x0;

    // UWorld -> ULevel -> Actors
    uint64_t persistentLevel = 0x30;
    uint64_t actorArray = 0x98;
    uint64_t actorCount = 0xA0;

    // UWorld -> GameInstance -> LocalPlayer -> PlayerController -> CameraManager
    uint64_t owningGameInstance = 0x180;
    uint64_t localPlayers = 0x38;
    uint64_t playerController = 0x30;
    uint64_t acknowledgedPawn = 0x2A0;
    uint64_t playerCameraManager = 0x2B8;
    uint64_t cameraCachePrivate = 0x1AF0;
    uint64_t povOffsetInCache = 0x10;

    // AActor / APawn / ACharacter
    uint64_t rootComponent = 0x130;
    uint64_t relativeLocation = 0x11C;
    uint64_t mesh = 0x280;
    uint64_t componentToWorld = 0x1C0;
    uint64_t boneArray = 0x4A8;
    uint64_t playerState = 0x240;

    // Farlight 84 Character / SolarCharacter specific offsets
    uint64_t health = 0x620;
    uint64_t maxHealth = 0x624;
    uint64_t teamId = 0x3A8;
    uint64_t bIsBot = 0x222;
    uint64_t playerNamePrivate = 0x300;

    // Bone indices for UE4 skeleton
    int boneIndices[14] = {
        6,  // 0: Head
        5,  // 1: Neck
        4,  // 2: Chest/Spine2
        1,  // 3: Pelvis
        11, // 4: L_Shoulder
        12, // 5: L_Elbow
        13, // 6: L_Hand
        32, // 7: R_Shoulder
        33, // 8: R_Elbow
        34, // 9: R_Hand
        52, // 10: L_Knee
        53, // 11: L_Foot
        56, // 12: R_Knee
        57  // 13: R_Foot
    };

    bool enableSkeleton = false;
    bool enableVehicles = true;
    bool demoMode = false;
    int screenWidth = 2400;
    int screenHeight = 1080;
    int targetFps = 60;

    bool loadFromJsonFile(const std::string& path);
};

} // namespace esp
