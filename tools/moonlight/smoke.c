#define _POSIX_C_SOURCE 200809L
#include <stdio.h>
#include <string.h>
#include <time.h>
#include "Limelight.h"

#define CHECK(condition) do { if (!(condition)) { fputs("FAIL: " #condition "\n", stderr); return 1; } } while (0)

int main(void) {
    STREAM_CONFIGURATION stream;
    SERVER_INFORMATION server;
    DECODER_RENDERER_CALLBACKS video;
    CONNECTION_LISTENER_CALLBACKS connection;
    memset(&stream, 0xa5, sizeof(stream));
    memset(&server, 0xa5, sizeof(server));
    memset(&video, 0xa5, sizeof(video));
    memset(&connection, 0xa5, sizeof(connection));
    LiInitializeStreamConfiguration(&stream);
    LiInitializeServerInformation(&server);
    LiInitializeVideoCallbacks(&video);
    LiInitializeConnectionCallbacks(&connection);
    CHECK(stream.width == 0 && stream.height == 0 && stream.fps == 0);
    CHECK(server.address == NULL && video.submitDecodeUnit == NULL && connection.stageStarting == NULL);
    CHECK(strstr(LiGetStageName(STAGE_RTSP_HANDSHAKE), "RTSP") != NULL);
    uint64_t start = LiGetMillis();
    struct timespec delay = {0, 20000000};
    CHECK(nanosleep(&delay, NULL) == 0);
    CHECK(LiGetMillis() > start);
    CHECK(LiSendMouseMoveEvent(1, -1) == -2);
    puts("PASS: public API initialization, RTSP stage name, clock progress, and disconnected input guard (no network)");
    return 0;
}
