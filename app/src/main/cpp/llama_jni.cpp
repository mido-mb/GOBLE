// GOBLE OFFLINE native engine (llama.cpp b6100), tuned for low-end ARM phones.
#include <jni.h>
#include <string>
#include <vector>
#include <mutex>
#include <atomic>
#include <algorithm>
#include <thread>
#include "llama.h"

static llama_model* g_model = nullptr;
static llama_context* g_ctx = nullptr;
static std::string g_path;
static std::mutex g_mu;
static std::atomic<bool> g_stop{false};

static bool ensure_loaded(const std::string& path, std::string& err) {
    if (g_model && g_ctx && g_path == path) return true;
    if (g_ctx) { llama_free(g_ctx); g_ctx = nullptr; }
    if (g_model) { llama_model_free(g_model); g_model = nullptr; }
    g_path.clear();
    llama_backend_init();
    llama_model_params mp = llama_model_default_params();
    mp.n_gpu_layers = 0;          // CPU only: no Vulkan/NNAPI backend in this build
    mp.use_mmap = true;           // fast load, low RAM
    mp.use_mlock = false;
    g_model = llama_model_load_from_file(path.c_str(), mp);
    if (!g_model) { err = "تعذر تحميل النموذج"; return false; }
    const bool fast = path.find("0.5b") != std::string::npos;
    unsigned cores = std::thread::hardware_concurrency();
    if (cores == 0) cores = 4;
    llama_context_params cp = llama_context_default_params();
    cp.n_ctx = fast ? 1024 : 1536;
    cp.n_batch = 256;
    cp.n_ubatch = 256;
    cp.n_threads = (int)std::min(4u, cores);                    // decode: big cores win, little cores hurt
    cp.n_threads_batch = (int)std::min(cores >= 8 ? 6u : 4u, cores); // prefill: more threads help
    cp.flash_attn = true;
    cp.type_k = GGML_TYPE_Q8_0;   // quantized KV cache: less RAM + bandwidth
    cp.type_v = GGML_TYPE_Q8_0;
    cp.offload_kqv = true;
    g_ctx = llama_init_from_model(g_model, cp);
    if (!g_ctx) { err = "تعذر إنشاء سياق النموذج"; llama_model_free(g_model); g_model = nullptr; return false; }
    llama_set_warmup(g_ctx, true);
    g_path = path;
    return true;
}

static std::string piece(llama_context* ctx, llama_token tok) {
    char buf[256];
    int n = llama_token_to_piece(llama_model_get_vocab(g_model), tok, buf, sizeof(buf), 0, true);
    if (n < 0) return "";
    return std::string(buf, n);
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_example_extra_LlamaBridge_nativePreload(JNIEnv* env, jobject, jstring jpath) {
    const char* p = env->GetStringUTFChars(jpath, nullptr);
    std::string path = p ? p : ""; env->ReleaseStringUTFChars(jpath, p);
    std::lock_guard<std::mutex> lock(g_mu);
    std::string err;
    if (!ensure_loaded(path, err)) return env->NewStringUTF(err.c_str());
    // Warm up kernels / page in weights with one tiny decode, then clear KV.
    llama_token bos = llama_vocab_bos(llama_model_get_vocab(g_model));
    llama_batch b = llama_batch_get_one(&bos, 1);
    llama_decode(g_ctx, b);
    llama_memory_clear(llama_get_memory(g_ctx), true);
    return env->NewStringUTF("");
}

extern "C" JNIEXPORT void JNICALL
Java_com_example_extra_LlamaBridge_nativeStop(JNIEnv*, jobject) { g_stop = true; }

extern "C" JNIEXPORT jstring JNICALL
Java_com_example_extra_LlamaBridge_nativeGenerate(JNIEnv* env, jobject, jstring jpath, jstring jprompt, jobject callback) {
    const char* p = env->GetStringUTFChars(jpath, nullptr);
    std::string path = p ? p : ""; env->ReleaseStringUTFChars(jpath, p);
    const char* pr = env->GetStringUTFChars(jprompt, nullptr);
    std::string prompt = pr ? pr : ""; env->ReleaseStringUTFChars(jprompt, pr);
    std::lock_guard<std::mutex> lock(g_mu);
    g_stop = false;
    std::string err;
    if (!ensure_loaded(path, err)) return env->NewStringUTF(err.c_str());
    const llama_vocab* vocab = llama_model_get_vocab(g_model);
    std::vector<llama_token> tokens(prompt.size() + 16);
    int n = llama_tokenize(vocab, prompt.c_str(), (int)prompt.size(), tokens.data(), (int)tokens.size(), false, true);
    if (n < 0) { tokens.resize(-n); n = llama_tokenize(vocab, prompt.c_str(), (int)prompt.size(), tokens.data(), (int)tokens.size(), false, true); }
    if (n <= 0) return env->NewStringUTF("تعذر قراءة الرسالة");
    tokens.resize(n);
    const int n_ctx = (int)llama_n_ctx(g_ctx);
    const int max_gen = 384;
    const int budget = n_ctx - max_gen - 8;
    if ((int)tokens.size() > budget) tokens.erase(tokens.begin(), tokens.begin() + ((int)tokens.size() - budget));
    llama_memory_clear(llama_get_memory(g_ctx), true);
    // Chunked prefill (256-token batches): correct for long prompts and faster.
    for (int i = 0; i < (int)tokens.size(); i += 256) {
        if (g_stop) return env->NewStringUTF("");
        int chunk = std::min(256, (int)tokens.size() - i);
        llama_batch b = llama_batch_get_one(tokens.data() + i, chunk);
        if (llama_decode(g_ctx, b) != 0) return env->NewStringUTF("فشل معالجة الرسالة");
    }
    llama_sampler* smpl = llama_sampler_chain_init(llama_sampler_chain_default_params());
    llama_sampler_chain_add(smpl, llama_sampler_init_top_k(20));
    llama_sampler_chain_add(smpl, llama_sampler_init_top_p(0.9f, 1));
    llama_sampler_chain_add(smpl, llama_sampler_init_temp(0.6f));
    llama_sampler_chain_add(smpl, llama_sampler_init_dist(42));
    jclass cls = env->GetObjectClass(callback);
    jmethodID on_token = env->GetMethodID(cls, "onToken", "(Ljava/lang/String;)V");
    std::string pending; // hold partial UTF-8 until it is valid, so Arabic streams cleanly
    for (int i = 0; i < max_gen && !g_stop; i++) {
        llama_token tok = llama_sampler_sample(smpl, g_ctx, -1);
        if (llama_vocab_is_eog(vocab, tok)) break;
        pending += piece(g_ctx, tok);
        bool incomplete = false;
        if (!pending.empty()) {
            size_t k = pending.size(); int cont = 0;
            while (k > 0 && (pending[k-1] & 0xC0) == 0x80 && cont < 3) { k--; cont++; }
            if (k > 0) { unsigned char lead = pending[k-1]; int need = (lead >= 0xF0) ? 4 : (lead >= 0xE0) ? 3 : (lead >= 0xC0) ? 2 : 1; if ((int)(pending.size() - (k-1)) < need) incomplete = true; }
        }
        if (!incomplete && !pending.empty() && on_token) {
            jstring js = env->NewStringUTF(pending.c_str());
            env->CallVoidMethod(callback, on_token, js);   // stream every token immediately
            env->DeleteLocalRef(js); pending.clear();
            if (env->ExceptionCheck()) { env->ExceptionClear(); break; }
        }
        llama_batch b = llama_batch_get_one(&tok, 1);
        if (llama_decode(g_ctx, b) != 0) break;
    }
    llama_sampler_free(smpl);
    return env->NewStringUTF("");
}
