#include <jni.h>
#include <algorithm>
#include <atomic>
#include <string>
#include <thread>
#include <vector>
#include "llama.h"

namespace {

struct Engine {
    llama_model *model = nullptr;
    llama_context *context = nullptr;
    const llama_vocab *vocab = nullptr;
    std::atomic<jlong> latest{0};
    jlong running = 0;
};

bool isStale(void *data) {
    auto *engine = static_cast<Engine *>(data);
    return engine->running != engine->latest.load();
}

std::string toString(JNIEnv *env, jbyteArray bytes) {
    std::string out(env->GetArrayLength(bytes), '\0');
    env->GetByteArrayRegion(bytes, 0, out.size(), reinterpret_cast<jbyte *>(&out[0]));
    return out;
}

jbyteArray toBytes(JNIEnv *env, const std::string &text) {
    jbyteArray bytes = env->NewByteArray(text.size());
    env->SetByteArrayRegion(bytes, 0, text.size(), reinterpret_cast<const jbyte *>(text.data()));
    return bytes;
}

std::vector<llama_token> tokenize(const llama_vocab *vocab, const std::string &text) {
    std::vector<llama_token> tokens(text.size() + 1);
    int32_t count = llama_tokenize(vocab, text.data(), text.size(), tokens.data(), tokens.size(), false, false);
    if (count < 0) {
        tokens.resize(-count);
        count = llama_tokenize(vocab, text.data(), text.size(), tokens.data(), tokens.size(), false, false);
    }
    tokens.resize(count > 0 ? count : 0);
    return tokens;
}

std::string piece(const llama_vocab *vocab, llama_token token) {
    std::vector<char> buffer(16);
    int32_t length = llama_token_to_piece(vocab, token, buffer.data(), buffer.size(), 0, false);
    if (length < 0) {
        buffer.resize(-length);
        length = llama_token_to_piece(vocab, token, buffer.data(), buffer.size(), 0, false);
    }
    return std::string(buffer.data(), length > 0 ? length : 0);
}

std::string greedy(Engine &engine, const std::string &prompt, int maxTokens) {
    llama_kv_cache_clear(engine.context);
    std::vector<llama_token> tokens = tokenize(engine.vocab, prompt);
    if (tokens.empty() || tokens.size() + maxTokens > llama_n_ctx(engine.context)) return "";
    if (llama_decode(engine.context, llama_batch_get_one(tokens.data(), tokens.size())) != 0) return "";

    std::string out;
    const llama_token eos = llama_vocab_eos(engine.vocab);
    const int32_t size = llama_vocab_n_tokens(engine.vocab);
    for (int i = 0; i < maxTokens; ++i) {
        const float *logits = llama_get_logits_ith(engine.context, -1);
        if (!logits) return "";
        llama_token next = 0;
        for (llama_token token = 1; token < size; ++token) {
            if (logits[token] > logits[next]) next = token;
        }
        if (next == eos) return out;
        if (!llama_vocab_is_control(engine.vocab, next)) out += piece(engine.vocab, next);
        if (llama_decode(engine.context, llama_batch_get_one(&next, 1)) != 0) return "";
    }
    return out;
}

}

extern "C" JNIEXPORT jlong JNICALL
Java_com_karasu256_kboard_realtime_ZenzModel_nativeLoad(JNIEnv *env, jobject, jbyteArray path, jint contextSize) {
    llama_backend_init();
    llama_model_params modelParams = llama_model_default_params();
    modelParams.n_gpu_layers = 0;
    llama_model *model = llama_model_load_from_file(toString(env, path).c_str(), modelParams);
    if (!model) return 0;

    const int threads = std::max(1u, std::min(4u, std::thread::hardware_concurrency()));
    llama_context_params contextParams = llama_context_default_params();
    contextParams.n_ctx = contextSize;
    contextParams.n_batch = contextSize;
    contextParams.n_threads = threads;
    contextParams.n_threads_batch = threads;
    llama_context *context = llama_init_from_model(model, contextParams);
    if (!context) {
        llama_model_free(model);
        return 0;
    }

    auto *engine = new Engine();
    engine->model = model;
    engine->context = context;
    engine->vocab = llama_model_get_vocab(model);
    llama_set_abort_callback(context, isStale, engine);
    return reinterpret_cast<jlong>(engine);
}

extern "C" JNIEXPORT jintArray JNICALL
Java_com_karasu256_kboard_realtime_ZenzModel_nativeTokenize(JNIEnv *env, jobject, jlong handle, jbyteArray text) {
    const auto &engine = *reinterpret_cast<Engine *>(handle);
    const std::vector<llama_token> tokens = tokenize(engine.vocab, toString(env, text));
    jintArray result = env->NewIntArray(tokens.size());
    env->SetIntArrayRegion(result, 0, tokens.size(), reinterpret_cast<const jint *>(tokens.data()));
    return result;
}

extern "C" JNIEXPORT jlong JNICALL
Java_com_karasu256_kboard_realtime_ZenzModel_nativeNextTicket(JNIEnv *, jobject, jlong handle) {
    return ++reinterpret_cast<Engine *>(handle)->latest;
}

extern "C" JNIEXPORT jbyteArray JNICALL
Java_com_karasu256_kboard_realtime_ZenzModel_nativeGenerate(
        JNIEnv *env, jobject, jlong handle, jlong ticket, jbyteArray prompt, jint maxTokens) {
    auto &engine = *reinterpret_cast<Engine *>(handle);
    engine.running = ticket;
    if (isStale(&engine)) return toBytes(env, "");
    const std::string result = greedy(engine, toString(env, prompt), maxTokens);
    return toBytes(env, isStale(&engine) ? "" : result);
}
