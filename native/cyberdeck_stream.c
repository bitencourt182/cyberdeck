/* Cyberdeck JNI bridge for moonlight-common-c (GPL-3.0). Audio is decoded here with the Opus build pinned by Moonlight Android. */
#include <jni.h>
#include <pthread.h>
#include <stdarg.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include "Limelight.h"
#include "opus_multistream.h"
#ifdef __ANDROID__
#include <android/log.h>
#endif

static JavaVM *vm;
static pthread_key_t attached;
static pthread_mutex_t lock = PTHREAD_MUTEX_INITIALIZER;
static jobject sink;      /* guarded by lock: the termination callback runs on a detached thread */
static jbyteArray buffer; /* decoder thread only, between start and stop */
static jshortArray pcm;   /* audio thread only, between start and stop */
static OpusMSDecoder *opus;
static int opus_channels, opus_frames;
static jmethodID m_video, m_frame, m_started, m_stage, m_terminated, m_audio, m_samples;

static void detach(void *unused) { (void)unused; (*vm)->DetachCurrentThread(vm); }

JNIEXPORT jint JNICALL JNI_OnLoad(JavaVM *v, void *reserved) {
    JNIEnv *env; (void)reserved; vm = v;
    if ((*v)->GetEnv(v, (void **)&env, JNI_VERSION_1_6) != JNI_OK || pthread_key_create(&attached, detach)) return JNI_ERR;
    jclass c = (*env)->FindClass(env, "app/cyberdeck/StreamNative$Listener");
    if (!c) return JNI_ERR;
    m_video = (*env)->GetMethodID(env, c, "video", "(IIII)I");
    m_frame = m_video ? (*env)->GetMethodID(env, c, "frame", "([BIIIZJ)I") : NULL;
    m_started = m_frame ? (*env)->GetMethodID(env, c, "started", "()V") : NULL;
    m_stage = m_started ? (*env)->GetMethodID(env, c, "stageFailed", "(II)V") : NULL;
    m_terminated = m_stage ? (*env)->GetMethodID(env, c, "terminated", "(I)V") : NULL;
    m_audio = m_terminated ? (*env)->GetMethodID(env, c, "audio", "(II)V") : NULL;
    m_samples = m_audio ? (*env)->GetMethodID(env, c, "samples", "([SI)V") : NULL;
    return m_samples ? JNI_VERSION_1_6 : JNI_ERR;
}

static JNIEnv *environment(void) {
    JNIEnv *env = NULL;
    if ((*vm)->GetEnv(vm, (void **)&env, JNI_VERSION_1_6) == JNI_OK) return env;
#ifdef __ANDROID__
    if ((*vm)->AttachCurrentThreadAsDaemon(vm, &env, NULL) != JNI_OK) return NULL;
#else
    if ((*vm)->AttachCurrentThreadAsDaemon(vm, (void **)&env, NULL) != JNI_OK) return NULL;
#endif
    pthread_setspecific(attached, env); /* native threads detach on exit */
    return env;
}
static jobject listener(JNIEnv *env) {
    pthread_mutex_lock(&lock);
    jobject s = sink ? (*env)->NewLocalRef(env, sink) : NULL;
    pthread_mutex_unlock(&lock);
    return s;
}
static int thrown(JNIEnv *env) {
    if (!(*env)->ExceptionCheck(env)) return 0;
    (*env)->ExceptionDescribe(env); (*env)->ExceptionClear(env); return 1;
}
static void release(JNIEnv *env) {
    pthread_mutex_lock(&lock);
    jobject s = sink; sink = NULL;
    pthread_mutex_unlock(&lock);
    if (s) (*env)->DeleteGlobalRef(env, s);
    if (buffer) { (*env)->DeleteGlobalRef(env, buffer); buffer = NULL; }
}

static int video_setup(int format, int w, int h, int fps, void *context, int flags) {
    (void)context; (void)flags;
    JNIEnv *env = environment(); jobject s = env ? listener(env) : NULL; int r = -1;
    if (s) { r = (*env)->CallIntMethod(env, s, m_video, format, w, h, fps); if (thrown(env)) r = -1; (*env)->DeleteLocalRef(env, s); }
    return r;
}
static int video_frame(PDECODE_UNIT unit) {
    JNIEnv *env = environment(); int sps = 0, pps = 0, at = 0, r = DR_NEED_IDR;
    if (!env) return r;
    if (!buffer || (*env)->GetArrayLength(env, buffer) < unit->fullLength) {
        jbyteArray fresh = (*env)->NewByteArray(env, unit->fullLength > 131072 ? unit->fullLength * 2 : 262144);
        if (!fresh) { thrown(env); return r; }
        if (buffer) (*env)->DeleteGlobalRef(env, buffer);
        buffer = (*env)->NewGlobalRef(env, fresh); (*env)->DeleteLocalRef(env, fresh);
        if (!buffer) return r;
    }
    for (PLENTRY e = unit->bufferList; e; e = e->next) {
        (*env)->SetByteArrayRegion(env, buffer, at, e->length, (const jbyte *)e->data);
        if (e->bufferType == BUFFER_TYPE_SPS) sps += e->length;
        else if (e->bufferType == BUFFER_TYPE_PPS) pps += e->length;
        at += e->length;
    }
    jobject s = thrown(env) ? NULL : listener(env);
    if (s) {
        r = (*env)->CallIntMethod(env, s, m_frame, buffer, at, sps, pps,
                                  (jboolean)(unit->frameType == FRAME_TYPE_IDR), (jlong)unit->presentationTimeUs);
        if (thrown(env)) r = DR_NEED_IDR;
        (*env)->DeleteLocalRef(env, s);
    }
    return r;
}
#define AUDIO_MAX_FRAMES 5760 /* 120 ms at 48 kHz, the longest Opus packet */
#define AUDIO_MAX_LAG_MS 80
static void audio_close(void) {
    JNIEnv *env = environment();
    if (opus) { opus_multistream_decoder_destroy(opus); opus = NULL; }
    if (pcm && env) (*env)->DeleteGlobalRef(env, pcm);
    pcm = NULL;
}
/* Sound is optional: a failure here leaves the session silent instead of refusing it. */
static int audio_init(int configuration, const POPUS_MULTISTREAM_CONFIGURATION config, void *context, int flags) {
    (void)configuration; (void)context; (void)flags;
    JNIEnv *env = environment(); int error = 0;
    audio_close();
    if (!env || config->channelCount < 1 || config->channelCount > 2) return 0;
    opus = opus_multistream_decoder_create(config->sampleRate, config->channelCount, config->streams,
                                           config->coupledStreams, config->mapping, &error);
    if (!opus) return 0;
    opus_channels = config->channelCount; opus_frames = config->samplesPerFrame;
    jshortArray fresh = (*env)->NewShortArray(env, AUDIO_MAX_FRAMES * opus_channels);
    if (fresh) { pcm = (*env)->NewGlobalRef(env, fresh); (*env)->DeleteLocalRef(env, fresh); }
    jobject s = thrown(env) || !pcm ? NULL : listener(env);
    if (!s) { audio_close(); return 0; }
    (*env)->CallVoidMethod(env, s, m_audio, config->sampleRate, opus_channels); thrown(env);
    (*env)->DeleteLocalRef(env, s);
    return 0;
}
static void audio_sample(char *data, int length) {
    static opus_int16 out[AUDIO_MAX_FRAMES * 2]; /* one audio thread per process */
    if (!opus) return;
    /* No data means a lost packet: Opus conceals one frame. */
    int n = opus_multistream_decode(opus, (const unsigned char *)data, data ? length : 0, out,
                                    data && length ? AUDIO_MAX_FRAMES : opus_frames, 0);
    if (n <= 0 || LiGetPendingAudioDuration() > AUDIO_MAX_LAG_MS) return; /* catch up instead of drifting behind the video */
    JNIEnv *env = environment(); jobject s = env ? listener(env) : NULL;
    if (!s) return;
    (*env)->SetShortArrayRegion(env, pcm, 0, n * opus_channels, out);
    if (!thrown(env)) { (*env)->CallVoidMethod(env, s, m_samples, pcm, n); thrown(env); }
    (*env)->DeleteLocalRef(env, s);
}

static void connected(void) {
    JNIEnv *env = environment(); jobject s = env ? listener(env) : NULL;
    if (s) { (*env)->CallVoidMethod(env, s, m_started); thrown(env); (*env)->DeleteLocalRef(env, s); }
}
static void stage_failed(int stage, int error) {
    JNIEnv *env = environment(); jobject s = env ? listener(env) : NULL;
    if (s) { (*env)->CallVoidMethod(env, s, m_stage, stage, error); thrown(env); (*env)->DeleteLocalRef(env, s); }
}
static void terminated(int error) {
    JNIEnv *env = environment(); jobject s = env ? listener(env) : NULL;
    if (s) { (*env)->CallVoidMethod(env, s, m_terminated, error); thrown(env); (*env)->DeleteLocalRef(env, s); }
}
static void message(const char *format, ...) {
    va_list args; va_start(args, format);
#ifdef __ANDROID__
    __android_log_vprint(ANDROID_LOG_INFO, "CyberdeckStream", format, args);
#else
    if (getenv("CYBERDECK_STREAM_LOG")) vfprintf(stderr, format, args);
#endif
    va_end(args);
}

#define API(type, name) JNIEXPORT type JNICALL Java_app_cyberdeck_StreamNative_##name

API(jstring, launchQuery)(JNIEnv *env, jclass c) { (void)c; return (*env)->NewStringUTF(env, LiGetLaunchUrlQueryParameters()); }

API(jint, start)(JNIEnv *env, jclass c, jobject target, jstring host, jstring version, jstring gfe, jstring url,
                 jint codecs, jint width, jint height, jint fps, jint kbps, jbyteArray key, jbyteArray iv) {
    (void)c;
    SERVER_INFORMATION server; STREAM_CONFIGURATION stream;
    DECODER_RENDERER_CALLBACKS video; AUDIO_RENDERER_CALLBACKS audio; CONNECTION_LISTENER_CALLBACKS events;
    LiInitializeServerInformation(&server); LiInitializeStreamConfiguration(&stream);
    LiInitializeVideoCallbacks(&video); LiInitializeAudioCallbacks(&audio); LiInitializeConnectionCallbacks(&events);
    if (!host || !version || (*env)->GetArrayLength(env, key) != 16 || (*env)->GetArrayLength(env, iv) != 16) return -1;

    pthread_mutex_lock(&lock);
    int busy = sink != NULL; if (!busy) sink = (*env)->NewGlobalRef(env, target);
    pthread_mutex_unlock(&lock);
    if (busy) return -1;

    server.address = (*env)->GetStringUTFChars(env, host, NULL);
    server.serverInfoAppVersion = (*env)->GetStringUTFChars(env, version, NULL);
    server.serverInfoGfeVersion = gfe ? (*env)->GetStringUTFChars(env, gfe, NULL) : NULL;
    server.rtspSessionUrl = url ? (*env)->GetStringUTFChars(env, url, NULL) : NULL;
    server.serverCodecModeSupport = codecs;
    stream.width = width; stream.height = height; stream.fps = fps; stream.bitrate = kbps;
    /* 1024-byte payloads: a NetBird route has private addresses but a 1280-byte MTU, so "local" sizing would fragment. */
    stream.packetSize = 1024; stream.streamingRemotely = STREAM_CFG_REMOTE;
    stream.audioConfiguration = AUDIO_CONFIGURATION_STEREO;
    stream.supportedVideoFormats = VIDEO_FORMAT_H264;
    stream.colorSpace = COLORSPACE_REC_709; stream.colorRange = COLOR_RANGE_LIMITED;
    stream.encryptionFlags = ENCFLG_ALL;
    (*env)->GetByteArrayRegion(env, key, 0, 16, (jbyte *)stream.remoteInputAesKey);
    (*env)->GetByteArrayRegion(env, iv, 0, 16, (jbyte *)stream.remoteInputAesIv);
    video.setup = video_setup; video.submitDecodeUnit = video_frame;
    audio.init = audio_init; audio.cleanup = audio_close; audio.decodeAndPlaySample = audio_sample;
    audio.capabilities = CAPABILITY_SUPPORTS_ARBITRARY_AUDIO_DURATION;
    events.connectionStarted = connected; events.stageFailed = stage_failed;
    events.connectionTerminated = terminated; events.logMessage = message;

    int r = server.address && server.serverInfoAppVersion
        ? LiStartConnection(&server, &stream, &events, &video, &audio, NULL, 0, NULL, 0) : -1;
    memset(&stream, 0, sizeof(stream));
    if (server.address) (*env)->ReleaseStringUTFChars(env, host, server.address);
    if (server.serverInfoAppVersion) (*env)->ReleaseStringUTFChars(env, version, server.serverInfoAppVersion);
    if (server.serverInfoGfeVersion) (*env)->ReleaseStringUTFChars(env, gfe, server.serverInfoGfeVersion);
    if (server.rtspSessionUrl) (*env)->ReleaseStringUTFChars(env, url, server.rtspSessionUrl);
    if (r) release(env); /* LiStartConnection already undid its own stages */
    return r;
}
API(void, interrupt)(JNIEnv *env, jclass c) { (void)env; (void)c; LiInterruptConnection(); }
API(void, stop)(JNIEnv *env, jclass c) { (void)c; LiStopConnection(); release(env); }
API(jint, sendKey)(JNIEnv *env, jclass c, jint vk, jboolean down, jint modifiers) {
    (void)env; (void)c;
    return LiSendKeyboardEvent((short)(0x8000 | (vk & 0xff)), down ? KEY_ACTION_DOWN : KEY_ACTION_UP, (char)modifiers);
}
API(jint, sendButton)(JNIEnv *env, jclass c, jint button, jboolean down) {
    (void)env; (void)c; return LiSendMouseButtonEvent(down ? BUTTON_ACTION_PRESS : BUTTON_ACTION_RELEASE, button);
}
API(jint, sendMove)(JNIEnv *env, jclass c, jint dx, jint dy) { (void)env; (void)c; return LiSendMouseMoveEvent((short)dx, (short)dy); }
API(jint, sendScroll)(JNIEnv *env, jclass c, jint clicks) { (void)env; (void)c; return LiSendScrollEvent((signed char)clicks); }
API(jint, sendText)(JNIEnv *env, jclass c, jbyteArray utf8) {
    (void)c;
    char text[32]; jsize n = (*env)->GetArrayLength(env, utf8);
    if (n < 1 || n > (jsize)sizeof(text)) return -1;
    (*env)->GetByteArrayRegion(env, utf8, 0, n, (jbyte *)text);
    return LiSendUtf8TextEvent(text, (unsigned)n);
}
