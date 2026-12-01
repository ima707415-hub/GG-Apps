# Third-party notices

GG AI includes Android integration code from [llama.cpp](https://github.com/ggml-org/llama.cpp), pinned to commit `441d0459869d534e94919e61c2193b4b7e8ef4a4`. The llama.cpp project is distributed under the MIT license; see `third_party/llama.cpp/LICENSE` in the build checkout.

The Android sample integration files in this module are copied from llama.cpp's `examples/llama.android/lib`. Qwen3.5 model weights are distributed separately by their publisher under Apache-2.0; the GG AI app downloads the Q4_0 GGUF file directly from the `ggml-org/Qwen3.5-0.8B-GGUF` repository on Hugging Face.
