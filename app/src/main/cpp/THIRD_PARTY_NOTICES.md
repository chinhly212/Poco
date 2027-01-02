# Third-party notices

The APK delta updater vendors the Android patch engine from
[SmartAppUpdates](https://github.com/cundong/SmartAppUpdates), licensed under Apache-2.0.

The BSDIFF implementation in `bspatch.c` retains the original copyright and
redistribution conditions of Colin Percival in that source file.

The bzip2 1.0.6 sources in `bzip2/` retain their original notices. The complete
bzip2 license is included as `bzip2/LICENSE.txt`.

These notices apply only to the vendored patching code; they do not change the
license or ownership of the rest of Poco.

The offline speech-recognition runtime uses
[whisper.cpp](https://github.com/ggml-org/whisper.cpp), pinned to commit
`96ec4d9823e9d0211944172da35f9f29134af990` (release v1.9.6), together with
its bundled ggml CPU backend. Both are distributed under the MIT License.
Copyright (c) 2023-2026 The ggml authors. The upstream license text is
available at https://github.com/ggml-org/whisper.cpp/blob/96ec4d9823e9d0211944172da35f9f29134af990/LICENSE.
