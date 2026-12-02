#include "memory.h"
#include "offsets.h"
#include "protocol.h"
#include "ue4.h"

#include <atomic>
#include <chrono>
#include <cstddef>
#include <csignal>
#include <cstring>
#include <iostream>
#include <sys/socket.h>
#include <sys/stat.h>
#include <sys/un.h>
#include <thread>
#include <unistd.h>

namespace {
std::atomic<bool> gRunning{true};

void handleSignal(int) {
    gRunning = false;
}

int createAbstractServerSocket(const char* name) {
    int fd = socket(AF_UNIX, SOCK_STREAM, 0);
    if (fd < 0) return -1;

    struct sockaddr_un addr{};
    addr.sun_family = AF_UNIX;
    addr.sun_path[0] = '\0';
    std::strncpy(addr.sun_path + 1, name, sizeof(addr.sun_path) - 2);
    socklen_t len = static_cast<socklen_t>(offsetof(struct sockaddr_un, sun_path) + 1 + std::strlen(name));

    if (bind(fd, reinterpret_cast<struct sockaddr*>(&addr), len) < 0) {
        close(fd);
        return -1;
    }
    if (listen(fd, 2) < 0) {
        close(fd);
        return -1;
    }
    return fd;
}

bool sendAll(int fd, const void* data, size_t len) {
    const uint8_t* ptr = static_cast<const uint8_t*>(data);
    size_t sent = 0;
    while (sent < len) {
        ssize_t n = send(fd, ptr + sent, len - sent, MSG_NOSIGNAL);
        if (n <= 0) return false;
        sent += static_cast<size_t>(n);
    }
    return true;
}

time_t getFileMtime(const std::string& path) {
    struct stat st{};
    if (stat(path.c_str(), &st) == 0) {
        return st.st_mtime;
    }
    return 0;
}

} // namespace

int main(int argc, char** argv) {
    std::signal(SIGINT, handleSignal);
    std::signal(SIGTERM, handleSignal);
    std::signal(SIGPIPE, SIG_IGN);

    std::string configPath = "/data/local/tmp/farlight_offsets.json";
    for (int i = 1; i + 1 < argc; ++i) {
        if (std::strcmp(argv[i], "--config") == 0) {
            configPath = argv[i + 1];
        }
    }

    int serverFd = createAbstractServerSocket(esp::SOCKET_NAME);
    if (serverFd < 0) {
        std::cerr << "[!] Failed to bind abstract socket @" << esp::SOCKET_NAME << std::endl;
        return 1;
    }

    esp::UE4Offsets cfg;
    cfg.loadFromJsonFile(configPath);
    time_t lastMtime = getFileMtime(configPath);

    esp::ProcessMemory mem;
    esp::UE4Reader reader;
    esp::FramePacket packet{};

    auto startTime = std::chrono::steady_clock::now();

    while (gRunning) {
        int clientFd = accept(serverFd, nullptr, nullptr);
        if (clientFd < 0) {
            if (!gRunning) break;
            std::this_thread::sleep_for(std::chrono::milliseconds(100));
            continue;
        }

        pid_t currentPid = -1;
        uint64_t libBase = 0;
        int tickCounter = 0;

        while (gRunning) {
            auto frameStart = std::chrono::steady_clock::now();

            if (tickCounter % 30 == 0) {
                time_t mtime = getFileMtime(configPath);
                if (mtime != 0 && mtime != lastMtime) {
                    cfg.loadFromJsonFile(configPath);
                    lastMtime = mtime;
                }
            }

            if (cfg.demoMode) {
                float elapsed = std::chrono::duration<float>(frameStart - startTime).count();
                reader.generateDemoFrame(cfg, packet, elapsed);
            } else {
                if (currentPid <= 0 || libBase == 0 || tickCounter % 90 == 0) {
                    pid_t found = esp::ProcessMemory::findProcessByPackage(cfg.packageName);
                    if (found != currentPid) {
                        currentPid = found;
                        if (currentPid > 0) {
                            mem.attach(currentPid);
                            libBase = esp::ProcessMemory::findModuleBase(currentPid, cfg.targetLib);
                        } else {
                            mem.detach();
                            libBase = 0;
                        }
                    } else if (currentPid > 0 && libBase == 0) {
                        libBase = esp::ProcessMemory::findModuleBase(currentPid, cfg.targetLib);
                    }
                }

                if (currentPid <= 0 || libBase == 0) {
                    std::memset(&packet, 0, sizeof(packet));
                    packet.header.magic = esp::PACKET_MAGIC;
                    packet.header.version = esp::PACKET_VERSION;
                    packet.header.gamePid = (currentPid > 0) ? static_cast<uint32_t>(currentPid) : 0;
                    packet.header.libBase = libBase;
                    packet.header.statusCode = 0;
                } else {
                    reader.collectFrame(mem, libBase, cfg, packet);
                }
            }

            size_t payloadSize = sizeof(esp::FrameHeader) +
                                 static_cast<size_t>(packet.header.entityCount) * sizeof(esp::EntityPacket);
            if (!sendAll(clientFd, &packet, payloadSize)) {
                break;
            }

            tickCounter++;
            int sleepMs = (packet.header.statusCode == 0 && !cfg.demoMode)
                              ? 400
                              : std::max(8, 1000 / std::max(cfg.targetFps, 15));

            auto elapsedMs = std::chrono::duration_cast<std::chrono::milliseconds>(
                                 std::chrono::steady_clock::now() - frameStart)
                                 .count();
            if (elapsedMs < sleepMs) {
                std::this_thread::sleep_for(std::chrono::milliseconds(sleepMs - elapsedMs));
            }
        }

        close(clientFd);
    }

    close(serverFd);
    return 0;
}
