Optional files for the real-engine tests (`RealEngineTest`). Not committed.

Download and unpack the matching sherpa-onnx 2.0.1 Linux x64 JNI runtime:

```bash
curl -LO https://github.com/k2-fsa/sherpa-onnx/releases/download/v2.0.1/sherpa-onnx-native-lib-linux-x64-2.0.1.jar
mkdir -p sherpa-onnx-v2.0.1-linux-x64-jni
echo '744330a68a7024d9412f029c23b06f847b8444787c94e5118e0fdaf1b4b2cb3f  sherpa-onnx-native-lib-linux-x64-2.0.1.jar' | sha256sum -c -
unzip -o sherpa-onnx-native-lib-linux-x64-2.0.1.jar -d sherpa-onnx-v2.0.1-linux-x64-jni
```

The extracted JAR layout places the JNI shared libraries under
`sherpa-onnx-v2.0.1-linux-x64-jni/sherpa-onnx/native/linux-x64`, as expected by
Gradle's real-engine test configuration.

Download the existing English fixtures:

```bash
mkdir models && cd models
curl -L -o kokoro.tar.bz2 https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/kokoro-int8-en-v0_19.tar.bz2
curl -L -o kws.tar.bz2 https://github.com/k2-fsa/sherpa-onnx/releases/download/kws-models/sherpa-onnx-kws-zipformer-gigaspeech-3.3M-2024-01-01.tar.bz2
curl -L -o asr.tar.bz2 https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models/sherpa-onnx-streaming-zipformer-en-kroko-2025-08-06.tar.bz2
```

Then run:

```bash
./gradlew testDebugUnitTest -Preal
```


## Persian real-model ASR smoke test

This is separate from the default mocked/unit suite. It loads the actual Sherpa-ONNX 2.0.1 Linux JNI runtime, downloads the pinned Persian Zipformer assets through Jarvis's own `ModelDownloader`, and transcribes the upstream Persian `sample.wav` fixture.

From the repository root:

```bash
bash scripts/setup-real-persian-asr.sh
./gradlew testDebugUnitTest -PrealPersian
```

The test downloads about 115 MB of ASR model files on its first run. The setup script pins and verifies the Sherpa JNI archive and sample WAV by SHA-256. CI runs this path only when a push commit message contains `[real-persian-asr]`; ordinary builds do not download the large model or run the native test.
