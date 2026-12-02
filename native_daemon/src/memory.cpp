#include "memory.h"
#include <cstdlib>
#include <cstring>
#include <dirent.h>
#include <fcntl.h>
#include <fstream>
#include <sstream>
#include <sys/syscall.h>
#include <sys/uio.h>
#include <unistd.h>

namespace esp {

ProcessMemory::~ProcessMemory() {
    detach();
}

bool ProcessMemory::attach(pid_t pid) {
    detach();
    if (pid <= 0) return false;
    pid_ = pid;
    std::string memPath = "/proc/" + std::to_string(pid) + "/mem";
    memFd_ = open(memPath.c_str(), O_RDONLY);
    return true;
}

void ProcessMemory::detach() {
    if (memFd_ >= 0) {
        close(memFd_);
        memFd_ = -1;
    }
    pid_ = -1;
}

bool ProcessMemory::readRaw(uint64_t address, void* buffer, size_t size) const {
    if (pid_ <= 0 || !isValidPointer(address) || buffer == nullptr || size == 0) {
        return false;
    }

    struct iovec localIov { buffer, size };
    struct iovec remoteIov { reinterpret_cast<void*>(address), size };

#if defined(__NR_process_vm_readv)
    ssize_t bytesRead = syscall(__NR_process_vm_readv, pid_, &localIov, 1, &remoteIov, 1, 0);
    if (bytesRead == static_cast<ssize_t>(size)) {
        return true;
    }
#endif

    if (memFd_ >= 0) {
        ssize_t n = pread64(memFd_, buffer, size, static_cast<off64_t>(address));
        if (n == static_cast<ssize_t>(size)) {
            return true;
        }
    }
    return false;
}

pid_t ProcessMemory::findProcessByPackage(const std::string& packageName) {
    DIR* dir = opendir("/proc");
    if (!dir) return -1;

    pid_t foundPid = -1;
    struct dirent* entry = nullptr;
    while ((entry = readdir(dir)) != nullptr) {
        if (entry->d_name[0] < '0' || entry->d_name[0] > '9') continue;
        pid_t pid = static_cast<pid_t>(std::atoi(entry->d_name));
        if (pid <= 0) continue;

        std::ifstream cmdFile("/proc/" + std::string(entry->d_name) + "/cmdline");
        if (!cmdFile.is_open()) continue;

        std::string cmdline;
        std::getline(cmdFile, cmdline, '\0');
        if (cmdline == packageName) {
            foundPid = pid;
            break;
        }
    }
    closedir(dir);
    return foundPid;
}

uint64_t ProcessMemory::findModuleBase(pid_t pid, const std::string& moduleName) {
    if (pid <= 0) return 0;
    std::ifstream mapsFile("/proc/" + std::to_string(pid) + "/maps");
    if (!mapsFile.is_open()) return 0;

    std::string line;
    uint64_t lowestBase = 0;
    while (std::getline(mapsFile, line)) {
        if (line.find(moduleName) == std::string::npos) continue;
        size_t dashPos = line.find('-');
        if (dashPos == std::string::npos) continue;

        uint64_t startAddr = std::strtoull(line.substr(0, dashPos).c_str(), nullptr, 16);
        if (startAddr == 0) continue;
        if (lowestBase == 0 || startAddr < lowestBase) {
            lowestBase = startAddr;
        }
    }
    return lowestBase;
}

} // namespace esp
