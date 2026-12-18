#pragma once
#include <cstdint>

static const char* FFB_SHM_PATH = "/data/local/tmp/ffb_shm";
static const char* FFB_OFF_DIR  = "/data/local/tmp/ffb_offsets";

struct FfbSnap {
    float shx, shy, scx, scy, sfx, sfy;
    float hp, maxhp, dist;
    char  name[24];
};

struct FfbConfig {
    int32_t esp_on, aim_on, aim_key, aim_bone;
    int32_t screen_w, screen_h;
    int32_t esp_box, esp_hp, esp_name, esp_dist, esp_line;
    float   aim_fov, aim_smooth, aim_pred;
};

struct FfbBlock {
    volatile uint32_t seq;
    int32_t count;
    FfbSnap snaps[64];
};

struct FfbMapping {
    FfbConfig cfg;
    FfbBlock  blk;
};

static const size_t FFB_SHM_SIZE = sizeof(FfbMapping);
