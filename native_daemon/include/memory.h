#pragma once
#include <cstdint>
#include <string>
#include <sys/types.h>

namespace esp {

class ProcessMemory {
public:
    ProcessMemory() = default;
    ~ProcessMemory();

    bool attach(pid_t pid);
    void detach();
    pid_t pid() const { return pid_; }
    bool isValid() const { return pid_ > 0; }

    bool readRaw(uint64_t address, void* buffer, size_t size) const;

    template <typename T>
    bool read(uint64_t address, T& out) const {
        return readRaw(address, &out, sizeof(T));
    }

    template <typename T>
    T readValue(uint64_t address, T fallback = T{}) const {
        T val{};
        if (readRaw(address, &val, sizeof(T))) {
            return val;
        }
        return fallback;
    }

    static pid_t findProcessByPackage(const std::string& packageName);
    static uint64_t findModuleBase(pid_t pid, const std::string& moduleName);
    static bool isValidPointer(uint64_t ptr) {
        return ptr > 0x10000000ULL && ptr < 0x00007FFFFFFFFFFFULL;
    }

private:
    pid_t pid_ = -1;
    int memFd_ = -1;
};

} // namespace esp
