#include <windows.h>
#include <d3d12.h>
#include <atomic>
#include <wrl/client.h>

using Microsoft::WRL::ComPtr;

namespace {
// One outstanding gap at most. Only the DXGI queue waits, never the Vulkan
// rendering queue. Keep both fences independent of Minecraft's imported fence.
struct Pacing {
    ComPtr<ID3D12Fence> marker, release;
    HANDLE work = nullptr, ready = nullptr, timer = nullptr, thread = nullptr;
    std::atomic<bool> stopping{false}, failed{false};
    std::atomic<UINT64> requested{0};
    UINT64 submitted = 0;
    double frequency = 0;

    bool start(ID3D12CommandQueue* queue) {
        ComPtr<ID3D12Device> device;
        if (FAILED(queue->GetDevice(IID_PPV_ARGS(&device))) ||
            FAILED(device->CreateFence(0, D3D12_FENCE_FLAG_NONE, IID_PPV_ARGS(&marker))) ||
            FAILED(device->CreateFence(0, D3D12_FENCE_FLAG_NONE, IID_PPV_ARGS(&release)))) return false;
        LARGE_INTEGER hz;
        QueryPerformanceFrequency(&hz);
        frequency = double(hz.QuadPart);
        work = CreateEventW(nullptr, FALSE, FALSE, nullptr);
        ready = CreateEventW(nullptr, FALSE, FALSE, nullptr);
        timer = CreateWaitableTimerExW(nullptr, nullptr, CREATE_WAITABLE_TIMER_HIGH_RESOLUTION, TIMER_ALL_ACCESS);
        if (!work || !ready || !timer) return false;
        thread = CreateThread(nullptr, 0, run, this, 0, nullptr);
        return thread != nullptr;
    }

    static DWORD WINAPI run(void* context) {
        auto& p = *static_cast<Pacing*>(context);
        double previous = 0, period = 0;
        while (WaitForSingleObject(p.work, INFINITE) == WAIT_OBJECT_0) {
            UINT64 id = p.requested.load();
            if (p.stopping.load()) break;
            // The marker follows the generated Present, including its GPU wait.
            if (FAILED(p.marker->SetEventOnCompletion(id, p.ready)) ||
                WaitForSingleObject(p.ready, 100) != WAIT_OBJECT_0) {
                p.failed = true;
            } else {
                LARGE_INTEGER ticks;
                QueryPerformanceCounter(&ticks);
                double now = ticks.QuadPart / p.frequency;
                double dt = now - previous;
                previous = now;
                if (dt < 0.002 || dt > 0.050) {
                    period = 0; // warm-up, pause or hitch
                } else {
                    period = period == 0 ? dt : period + 0.15 * (dt - period);
                    double gap = (period < dt ? period : dt) * 0.5;
                    LARGE_INTEGER due;
                    due.QuadPart = -LONGLONG((gap < 0.008 ? gap : 0.008) * 1e7);
                    if (SetWaitableTimer(p.timer, &due, 0, nullptr, nullptr, FALSE))
                        WaitForSingleObject(p.timer, 12);
                }
            }
            if (FAILED(p.release->Signal(id))) p.failed = true;
        }
        return 0;
    }

    int enqueue(ID3D12CommandQueue* queue) {
        if (failed.load()) return -1;
        if (release->GetCompletedValue() < submitted) return 0;
        UINT64 id = ++submitted;
        if (FAILED(queue->Signal(marker.Get(), id))) return -1;
        requested.store(id);
        if (!SetEvent(work)) return -1;
        return FAILED(queue->Wait(release.Get(), id)) ? -1 : 1;
    }

    void stop() {
        if (thread) {
            stopping = true;
            SetEvent(work);
            WaitForSingleObject(thread, INFINITE);
            release->Signal(submitted);
            CloseHandle(thread);
        }
        if (timer) CloseHandle(timer);
        if (ready) CloseHandle(ready);
        if (work) CloseHandle(work);
        thread = work = ready = timer = nullptr;
        marker.Reset();
        release.Reset();
        stopping = failed = false;
        requested = submitted = 0;
    }
};
Pacing pacing;
}

// Called serially by the surface owner. A null queue drains on teardown.
extern "C" __declspec(dllexport) int fsr_dxgi_pace(ID3D12CommandQueue* queue) {
    if (!queue) {
        pacing.stop();
        return 0;
    }
    if (!pacing.thread && !pacing.start(queue)) {
        pacing.stop();
        return -1;
    }
    return pacing.enqueue(queue);
}
