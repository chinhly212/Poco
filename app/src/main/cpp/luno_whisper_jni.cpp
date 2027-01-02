#include <jni.h>
#include <android/log.h>
#include <whisper.h>

#include <algorithm>
#include <cstdint>
#include <fstream>
#include <string>
#include <stdexcept>
#include <vector>

#define LUNO_LOG_TAG "LunoWhisper"
#define LUNO_LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LUNO_LOG_TAG, __VA_ARGS__)

namespace {
void throwIllegalState(JNIEnv *env, const std::string &message) {
    jclass exceptionClass = env->FindClass("java/lang/IllegalStateException");
    if (exceptionClass != nullptr) {
        env->ThrowNew(exceptionClass, message.c_str());
    }
}

std::string transcribeFile(
    const std::string &modelPath,
    const std::string &audioPath,
    int requestedThreads
) {
    std::ifstream audio(audioPath, std::ios::binary | std::ios::ate);
    if (!audio) throw std::runtime_error("Không mở được tệp âm thanh PCM.");
    const auto byteCount = audio.tellg();
    if (byteCount <= 0 || (static_cast<uint64_t>(byteCount) % sizeof(float)) != 0) {
        throw std::runtime_error("Tệp PCM không hợp lệ hoặc không có dữ liệu.");
    }
    audio.seekg(0, std::ios::beg);

    whisper_context_params contextParams = whisper_context_default_params();
    contextParams.use_gpu = false;
    whisper_context *context = whisper_init_from_file_with_params(modelPath.c_str(), contextParams);
    if (context == nullptr) {
        throw std::runtime_error("Không nạp được model Whisper. Hãy kiểm tra lại gói model.");
    }

    std::string transcript;
    constexpr size_t chunkSamples = 30U * WHISPER_SAMPLE_RATE;
    std::vector<float> samples(chunkSamples);
    const int threads = std::max(1, std::min(requestedThreads, 4));

    try {
        while (audio) {
            audio.read(
                reinterpret_cast<char *>(samples.data()),
                static_cast<std::streamsize>(samples.size() * sizeof(float))
            );
            const auto bytesRead = audio.gcount();
            if (bytesRead <= 0) break;
            if ((bytesRead % static_cast<std::streamsize>(sizeof(float))) != 0) {
                throw std::runtime_error("Dữ liệu PCM bị cắt giữa một mẫu âm thanh.");
            }
            const size_t sampleCount = static_cast<size_t>(bytesRead) / sizeof(float);
            if (sampleCount == 0) continue;

            whisper_full_params params = whisper_full_default_params(WHISPER_SAMPLING_GREEDY);
            params.print_realtime = false;
            params.print_progress = false;
            params.print_timestamps = false;
            params.print_special = false;
            params.translate = false;
            params.language = "auto";
            params.n_threads = threads;
            params.no_context = true;
            params.single_segment = false;
            params.suppress_blank = true;

            if (whisper_full(context, params, samples.data(), static_cast<int>(sampleCount)) != 0) {
                throw std::runtime_error("Whisper không xử lý được một đoạn âm thanh.");
            }
            const int segmentCount = whisper_full_n_segments(context);
            for (int index = 0; index < segmentCount; ++index) {
                const char *segment = whisper_full_get_segment_text(context, index);
                if (segment != nullptr) transcript.append(segment);
            }
            std::fill(samples.begin(), samples.end(), 0.0f);
        }
    } catch (...) {
        whisper_free(context);
        throw;
    }
    whisper_free(context);

    if (transcript.empty()) {
        throw std::runtime_error("Whisper không nhận diện được lời nói trong video.");
    }
    return transcript;
}
} // namespace

extern "C"
JNIEXPORT jstring JNICALL
Java_com_contentautomation_video_WhisperNative_transcribeNative(
    JNIEnv *env,
    jobject /* thiz */,
    jstring modelPathValue,
    jstring audioPathValue,
    jint threadCount
) {
    if (modelPathValue == nullptr || audioPathValue == nullptr) {
        throwIllegalState(env, "Thiếu đường dẫn model hoặc âm thanh.");
        return nullptr;
    }

    const char *modelChars = env->GetStringUTFChars(modelPathValue, nullptr);
    const char *audioChars = env->GetStringUTFChars(audioPathValue, nullptr);
    if (modelChars == nullptr || audioChars == nullptr) {
        if (modelChars != nullptr) env->ReleaseStringUTFChars(modelPathValue, modelChars);
        if (audioChars != nullptr) env->ReleaseStringUTFChars(audioPathValue, audioChars);
        throwIllegalState(env, "Không đọc được đường dẫn model hoặc âm thanh.");
        return nullptr;
    }

    std::string result;
    std::string errorMessage;
    try {
        result = transcribeFile(modelChars, audioChars, static_cast<int>(threadCount));
    } catch (const std::exception &error) {
        errorMessage = error.what();
        LUNO_LOGE("Transcription failed: %s", error.what());
    } catch (...) {
        errorMessage = "Lỗi không xác định trong Whisper native.";
    }

    env->ReleaseStringUTFChars(modelPathValue, modelChars);
    env->ReleaseStringUTFChars(audioPathValue, audioChars);

    if (!errorMessage.empty()) {
        throwIllegalState(env, errorMessage);
        return nullptr;
    }
    return env->NewStringUTF(result.c_str());
}
