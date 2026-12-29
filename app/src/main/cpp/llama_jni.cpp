#include <jni.h>
#include <string>
#include <vector>
#include <atomic>
#include <mutex>
#include "llama.h"

static std::atomic<bool> g_stop{false};
static std::mutex g_mutex;
static llama_model* g_model = nullptr;
static std::string g_model_path;

extern "C" JNIEXPORT void JNICALL Java_com_example_extra_LlamaBridge_nativeStop(JNIEnv*, jobject) { g_stop = true; }

extern "C" JNIEXPORT jstring JNICALL Java_com_example_extra_LlamaBridge_nativeGenerate(JNIEnv* env, jobject, jstring jpath, jstring jprompt, jobject callback) {
    std::lock_guard<std::mutex> lock(g_mutex);
    g_stop = false;
    const char* path_c = env->GetStringUTFChars(jpath, nullptr);
    const char* prompt_c = env->GetStringUTFChars(jprompt, nullptr);
    std::string path = path_c ? path_c : "";
    std::string prompt = prompt_c ? prompt_c : "";
    if (path_c) env->ReleaseStringUTFChars(jpath, path_c);
    if (prompt_c) env->ReleaseStringUTFChars(jprompt, prompt_c);
    jclass cbClass = env->GetObjectClass(callback);
    jmethodID onToken = env->GetMethodID(cbClass, "onToken", "(Ljava/lang/String;)V");
    auto emit = [&](const std::string& s) { if (!s.empty() && onToken) { jstring js = env->NewStringUTF(s.c_str()); env->CallVoidMethod(callback, onToken, js); env->DeleteLocalRef(js); } };
    llama_backend_init();
    if (!g_model || g_model_path != path) {
        if (g_model) { llama_model_free(g_model); g_model = nullptr; }
        llama_model_params mp = llama_model_default_params();
        mp.n_gpu_layers = 0;
        g_model = llama_model_load_from_file(path.c_str(), mp);
        g_model_path = path;
        if (!g_model) return env->NewStringUTF("failed to load offline model");
    }
    llama_context_params cp = llama_context_default_params();
    cp.n_ctx = 2048; cp.n_batch = 512; cp.n_threads = 4; cp.n_threads_batch = 4;
    llama_context* ctx = llama_init_from_model(g_model, cp);
    if (!ctx) return env->NewStringUTF("failed to create offline context (low RAM?)");
    const llama_vocab* vocab = llama_model_get_vocab(g_model);
    int n_prompt = -llama_tokenize(vocab, prompt.c_str(), (int)prompt.size(), nullptr, 0, true, true);
    if (n_prompt <= 0) { llama_free(ctx); return env->NewStringUTF("tokenize failed"); }
    if (n_prompt > 1600) n_prompt = 1600;
    std::vector<llama_token> tokens(n_prompt);
    int got = llama_tokenize(vocab, prompt.c_str(), (int)prompt.size(), tokens.data(), n_prompt, true, true);
    if (got < 0) { llama_free(ctx); return env->NewStringUTF("tokenize failed"); }
    tokens.resize(got);
    llama_batch batch = llama_batch_get_one(tokens.data(), (int)tokens.size());
    if (llama_decode(ctx, batch) != 0) { llama_free(ctx); return env->NewStringUTF("decode prompt failed"); }
    llama_sampler* sampler = llama_sampler_chain_init(llama_sampler_chain_default_params());
    llama_sampler_chain_add(sampler, llama_sampler_init_top_k(40));
    llama_sampler_chain_add(sampler, llama_sampler_init_top_p(0.9f, 1));
    llama_sampler_chain_add(sampler, llama_sampler_init_temp(0.7f));
    llama_sampler_chain_add(sampler, llama_sampler_init_dist(42));
    std::string pending;
    for (int i = 0; i < 512 && !g_stop; i++) {
        llama_token token = llama_sampler_sample(sampler, ctx, -1);
        if (llama_vocab_is_eog(vocab, token)) break;
        char buf[256];
        int n = llama_token_to_piece(vocab, token, buf, sizeof(buf), 0, true);
        if (n > 0) {
            pending.append(buf, n);
            // Emit only valid UTF-8 boundary chunks to avoid broken Arabic glyphs.
            size_t cut = pending.size();
            while (cut > 0 && (pending[cut-1] & 0xC0) == 0x80) cut--;
            if (cut > 0 && (pending[cut-1] & 0x80)) {
                unsigned char lead = pending[cut-1];
                int need = (lead & 0xE0) == 0xC0 ? 2 : (lead & 0xF0) == 0xE0 ? 3 : (lead & 0xF8) == 0xF0 ? 4 : 1;
                if ((int)(pending.size() - (cut-1)) < need) cut--;
            }
            if (cut > 0) { emit(pending.substr(0, cut)); pending.erase(0, cut); }
        }
        llama_batch next = llama_batch_get_one(&token, 1);
        if (llama_decode(ctx, next) != 0) break;
    }
    if (!pending.empty()) emit(pending);
    llama_sampler_free(sampler);
    llama_free(ctx);
    return env->NewStringUTF("");
}
