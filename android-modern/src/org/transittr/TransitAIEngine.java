package org.transittr;

import android.content.Context;
import java.io.File;

/** Small Java bridge to the pinned llama.cpp Android JNI implementation. */
final class TransitAIEngine {
    private static boolean initialized;
    private static boolean modelLoaded;

    private TransitAIEngine() {}

    static synchronized void load(Context context, File model) throws Exception {
        if (modelLoaded) return;
        if (!model.isFile() || !model.canRead()) throw new IllegalStateException("Model dosyası okunamıyor.");
        if (!initialized) {
            System.loadLibrary("ai-chat");
            init(context.getApplicationInfo().nativeLibraryDir);
            initialized = true;
        }
        if (load(model.getAbsolutePath()) != 0) throw new IllegalStateException("Model açılamadı.");
        if (prepare() != 0) {
            unloadNative();
            throw new IllegalStateException("Model için bellek ayrılamadı.");
        }
        String system = "Sen Transit AI'sın; Türkçe toplu taşıma yardımcısısın. "
                + "Gerçek varış, hat veya saat bilgisi yalnız kullanıcı mesajında verilen güncel Transit TR uygulama verisine dayanır. "
                + "Bu veride yoksa bilmiyorum de; asla dakika, hat, durak veya sefer uydurma. "
                + "Rota sonucunu uygulamanın verdiği güzergâha göre sade Türkçe anlat. "
                + "Canlı tahmin ile tarifeyi açıkça ayır ve kısa cevap ver.";
        if (processSystemPrompt(system) != 0) {
            unloadNative();
            throw new IllegalStateException("Transit AI talimatları yüklenemedi.");
        }
        modelLoaded = true;
    }

    static synchronized String answer(String prompt) throws Exception {
        if (!modelLoaded) throw new IllegalStateException("Model yüklenmedi.");
        if (processUserPrompt(prompt, 220) != 0) throw new IllegalStateException("Soru modele gönderilemedi.");
        StringBuilder answer = new StringBuilder();
        String token;
        while ((token = generateNextToken()) != null) answer.append(token);
        String result = answer.toString();
        int thought = result.lastIndexOf("</think>");
        if (thought >= 0) result = result.substring(thought + 8);
        result = result.replace("<|im_end|>", "").replace("<|endoftext|>", "").trim();
        if (result.length() == 0) throw new IllegalStateException("Model yanıt üretemedi.");
        return result;
    }

    static synchronized void unload() {
        if (!modelLoaded) return;
        TransitAIEngine.unloadNative();
        modelLoaded = false;
    }

    private static native void init(String nativeLibDir);
    private static native int load(String path);
    private static native int prepare();
    private static native int processSystemPrompt(String prompt);
    private static native int processUserPrompt(String prompt, int predictLength);
    private static native String generateNextToken();
    private static native void unloadNative();
    private static native void shutdown();
}
