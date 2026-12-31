#include <fcntl.h>
#include <jni.h>
#include <sys/mman.h>
#include <unistd.h>

#include <cstdint>
#include <memory>
#include <string>
#include <vector>

#include "engine.h"

namespace {

class Mapping {
public:
    Mapping(JNIEnv* env, jstring path, jlong offset, jlong length) {
        const char* name = env->GetStringUTFChars(path, nullptr);
        const int file = open(name, O_RDONLY);
        env->ReleaseStringUTFChars(path, name);
        if (file < 0) return;
        const jlong delta = offset % sysconf(_SC_PAGE_SIZE);
        mapped_size_ = size_t(length + delta);
        void* mapped = mmap(nullptr, mapped_size_, PROT_READ, MAP_SHARED, file, off_t(offset - delta));
        close(file);
        if (mapped == MAP_FAILED) return;
        mapped_ = mapped;
        data_ = static_cast<const char*>(mapped) + delta;
        size_ = size_t(length);
    }

    ~Mapping() {
        if (mapped_) munmap(mapped_, mapped_size_);
    }

    Mapping(const Mapping&) = delete;
    Mapping& operator=(const Mapping&) = delete;

    const void* data() const { return data_; }
    size_t size() const { return size_; }

private:
    void* mapped_ = nullptr;
    size_t mapped_size_ = 0;
    const void* data_ = nullptr;
    size_t size_ = 0;
};

struct Handle {
    std::unique_ptr<Mapping> lex;
    std::unique_ptr<Mapping> model;
    kkc_engine* engine = nullptr;

    ~Handle() {
        if (engine) kkc_close(engine);
    }
};

}

extern "C" JNIEXPORT jlong JNICALL Java_com_karasu256_kboard_shuntiime_ShuntiModel_nativeOpen(
    JNIEnv* env, jclass, jstring lexPath, jlong lexOffset, jlong lexLength,
    jstring modelPath, jlong modelOffset, jlong modelLength, jint threads) {
    auto handle = std::make_unique<Handle>();
    handle->lex = std::make_unique<Mapping>(env, lexPath, lexOffset, lexLength);
    handle->model = std::make_unique<Mapping>(env, modelPath, modelOffset, modelLength);
    if (!handle->lex->data() || !handle->model->data()) return 0;
    handle->engine = kkc_open(handle->lex->data(), handle->lex->size(), handle->model->data(), handle->model->size());
    if (!handle->engine) return 0;
    kkc_set_threads(handle->engine, threads);
    return reinterpret_cast<jlong>(handle.release());
}

extern "C" JNIEXPORT jintArray JNICALL Java_com_karasu256_kboard_shuntiime_ShuntiModel_nativeTokenize(
    JNIEnv* env, jclass, jlong pointer, jstring reading, jstring text) {
    auto* handle = reinterpret_cast<Handle*>(pointer);
    const jsize readingLength = env->GetStringLength(reading);
    const jsize textLength = env->GetStringLength(text);
    const size_t capacity = size_t(readingLength) + 1;
    std::vector<int32_t> ends(capacity), lengths(capacity), leftIds(capacity), rightIds(capacity);
    const jchar* readingChars = env->GetStringChars(reading, nullptr);
    const jchar* textChars = env->GetStringChars(text, nullptr);
    int count = kkc_path_pos(handle->engine, reinterpret_cast<const uint16_t*>(readingChars), readingLength,
                             reinterpret_cast<const uint16_t*>(textChars), textLength, ends.data(), lengths.data(),
                             leftIds.data(), rightIds.data(), int(capacity));
    env->ReleaseStringChars(reading, readingChars);
    env->ReleaseStringChars(text, textChars);
    if (count < 0) count = 0;
    jintArray tokens = env->NewIntArray(count);
    env->SetIntArrayRegion(tokens, 0, count, reinterpret_cast<const jint*>(leftIds.data()));
    return tokens;
}

extern "C" JNIEXPORT jobjectArray JNICALL Java_com_karasu256_kboard_shuntiime_ShuntiModel_nativeConvert(
    JNIEnv* env, jclass, jlong pointer, jstring context, jstring reading, jint maxCandidates) {
    auto* handle = reinterpret_cast<Handle*>(pointer);
    const jsize contextLength = env->GetStringLength(context);
    const jsize readingLength = env->GetStringLength(reading);
    const jchar* contextChars = env->GetStringChars(context, nullptr);
    const jchar* readingChars = env->GetStringChars(reading, nullptr);
    std::vector<uint16_t> output(1 << 15);
    int count = kkc_convert(handle->engine, reinterpret_cast<const uint16_t*>(contextChars), contextLength,
                            reinterpret_cast<const uint16_t*>(readingChars), readingLength, maxCandidates, 1,
                            output.data(), int(output.size()));
    env->ReleaseStringChars(context, contextChars);
    env->ReleaseStringChars(reading, readingChars);
    if (count < 0) count = 0;
    jobjectArray candidates = env->NewObjectArray(count, env->FindClass("java/lang/String"), nullptr);
    size_t start = 0;
    for (int i = 0; i < count; i++) {
        size_t end = start;
        while (output[end]) end++;
        jstring candidate = env->NewString(reinterpret_cast<const jchar*>(output.data() + start), jsize(end - start));
        env->SetObjectArrayElement(candidates, i, candidate);
        env->DeleteLocalRef(candidate);
        start = end + 1;
    }
    return candidates;
}
