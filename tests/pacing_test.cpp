// Standalone Windows software adapter test. No swapchain or game required.
#include <windows.h>
#include <d3d12.h>
#include <dxgi1_4.h>
#include <wrl/client.h>
#include <cstdio>
#include <chrono>
using Microsoft::WRL::ComPtr;
extern "C" int fsr_dxgi_pace(ID3D12CommandQueue*);
#define CHECK(x) if (!(x)) { std::printf("Failed line %d: %s\n", __LINE__, #x); return 1; }

int main() {
    ComPtr<IDXGIFactory4> factory;
    ComPtr<IDXGIAdapter> warp;
    ComPtr<ID3D12Device> device;
    ComPtr<ID3D12CommandQueue> queue;
    ComPtr<ID3D12Fence> done, block;
    CHECK(SUCCEEDED(CreateDXGIFactory1(IID_PPV_ARGS(&factory))))
    CHECK(SUCCEEDED(factory->EnumWarpAdapter(IID_PPV_ARGS(&warp))))
    CHECK(SUCCEEDED(D3D12CreateDevice(warp.Get(), D3D_FEATURE_LEVEL_11_0, IID_PPV_ARGS(&device))))
    D3D12_COMMAND_QUEUE_DESC desc{};
    CHECK(SUCCEEDED(device->CreateCommandQueue(&desc, IID_PPV_ARGS(&queue))))
    CHECK(SUCCEEDED(device->CreateFence(0, D3D12_FENCE_FLAG_NONE, IID_PPV_ARGS(&done))))
    CHECK(SUCCEEDED(device->CreateFence(0, D3D12_FENCE_FLAG_NONE, IID_PPV_ARGS(&block))))
    HANDLE event = CreateEventW(nullptr, FALSE, FALSE, nullptr);
    CHECK(event)
    for (int cycle = 0; cycle < 2; ++cycle) {
        int spaced = 0;
        CHECK(SUCCEEDED(queue->Wait(block.Get(), cycle + 1)))
        CHECK(fsr_dxgi_pace(queue.Get()) == 1)
        CHECK(fsr_dxgi_pace(queue.Get()) == 0)
        CHECK(SUCCEEDED(block->Signal(cycle + 1)))
        for (int i = 0; i < 12; ++i) {
            auto start = std::chrono::steady_clock::now();
            if (i) { CHECK(fsr_dxgi_pace(queue.Get()) == 1) }
            UINT64 id = 12 * cycle + i + 1;
            CHECK(SUCCEEDED(queue->Signal(done.Get(), id)))
            CHECK(SUCCEEDED(done->SetEventOnCompletion(id, event)))
            CHECK(WaitForSingleObject(event, 1000) == WAIT_OBJECT_0)
            double ms = std::chrono::duration<double, std::milli>(std::chrono::steady_clock::now() - start).count();
            if (ms >= 2 && ms < 20) ++spaced;
            std::printf("%.2f ", ms);
            Sleep(6);
        }
        CHECK(fsr_dxgi_pace(nullptr) == 0)
        CHECK(spaced >= 6)
        std::puts("WARP queue drained");
    }
    // A delayed GPU marker must not leave the real frame waiting indefinitely.
    CHECK(SUCCEEDED(queue->Wait(block.Get(), 3)))
    CHECK(fsr_dxgi_pace(queue.Get()) == 1)
    Sleep(200);
    CHECK(SUCCEEDED(block->Signal(3)))
    CHECK(SUCCEEDED(queue->Signal(done.Get(), 25)))
    CHECK(SUCCEEDED(done->SetEventOnCompletion(25, event)))
    CHECK(WaitForSingleObject(event, 1000) == WAIT_OBJECT_0)
    CHECK(fsr_dxgi_pace(queue.Get()) == -1)
    CHECK(fsr_dxgi_pace(nullptr) == 0)
    std::puts("Stalled marker released safely");
    CloseHandle(event);
}
