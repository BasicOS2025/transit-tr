"""Build the pinned llama.cpp JNI runtime for the Android 12+ APK only."""
from pathlib import Path
import os
import shutil
import subprocess
import tempfile

ROOT = Path(__file__).resolve().parents[1]
LLAMA_REF = "66f43d51f11f5e5300e3195a4e96add8fd359e2e"


def run(*args):
    subprocess.run([str(a) for a in args], check=True)


def main():
    if os.environ.get("ANDROID_VARIANT") != "android12plus":
        raise SystemExit("Transit AI native code is restricted to the Android 12+ APK")
    ndk = os.environ.get("ANDROID_NDK_HOME") or os.environ.get("ANDROID_NDK_ROOT")
    destination = os.environ.get("ANDROID_NATIVE_LIBS")
    if not ndk or not destination:
        raise SystemExit("Set ANDROID_NDK_HOME and ANDROID_NATIVE_LIBS")
    cmake = os.environ.get("CMAKE_EXE", "cmake")
    ndk = Path(ndk).resolve()
    out = Path(destination).resolve()
    out.mkdir(parents=True, exist_ok=True)
    toolchain = ndk / "build/cmake/android.toolchain.cmake"
    if not toolchain.is_file():
        raise SystemExit("Android NDK CMake toolchain not found")

    with tempfile.TemporaryDirectory(prefix="transit-ai-") as temp:
        temp = Path(temp)
        source = temp / "llama.cpp"
        source.mkdir()
        run("git", "-C", source, "init")
        run("git", "-C", source, "remote", "add", "origin", "https://github.com/ggml-org/llama.cpp.git")
        run("git", "-C", source, "fetch", "--depth", "1", "origin", LLAMA_REF)
        run("git", "-C", source, "checkout", "--detach", "FETCH_HEAD")
        revision = subprocess.check_output(["git", "-C", str(source), "rev-parse", "HEAD"], text=True).strip()
        if revision != LLAMA_REF:
            raise SystemExit("llama.cpp upstream revision changed; update the reviewed pin before building")
        for abi in ("arm64-v8a", "x86_64"):
            build = temp / ("build-" + abi)
            run(cmake, "-S", ROOT / "android-native", "-B", build,
                "-DCMAKE_TOOLCHAIN_FILE=" + str(toolchain),
                "-DANDROID_ABI=" + abi,
                "-DANDROID_PLATFORM=android-31",
                "-DLLAMA_SRC_DIR=" + str(source),
                "-DCMAKE_BUILD_TYPE=Release")
            run(cmake, "--build", build, "--target", "ai-chat", "--parallel", "2")
            libs = out / abi
            libs.mkdir(parents=True, exist_ok=True)
            copied = set()
            for library in build.rglob("*.so"):
                if library.name in copied:
                    continue
                shutil.copy2(library, libs / library.name)
                copied.add(library.name)
            if "libai-chat.so" not in copied:
                raise SystemExit("llama.cpp JNI library was not produced for " + abi)
            if not any(name.startswith("libggml") for name in copied):
                raise SystemExit("llama.cpp CPU backend libraries were not produced for " + abi)
            print(abi + ": packaged " + ", ".join(sorted(copied)))


if __name__ == "__main__":
    main()
