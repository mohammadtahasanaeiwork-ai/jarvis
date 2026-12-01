# Third-party notices

## Tiny-Ava v2 Persian speech frontend

Jarvis's Persian text normalizer, phoneme mapper, keyboard phoneme table, language-span splitter and WSOLA time-stretcher are adapted from [mallahyari/tiny-ava](https://github.com/mallahyari/tiny-ava), pinned to commit `e980a0c3e777c5a05566f32d86349985beef2255`.

- Frontend source code: Apache License 2.0. The full license text is included at `app/src/main/assets/licenses/TINY_AVA_APACHE_2.0.txt`.
- TTS model weights: Tiny-Ava v2 by Mehdi Allahyari / Oncilla AI, licensed CC BY 4.0 — [model and license](https://huggingface.co/mehdi-hf/tiny-ava).
- Persian G2P model: `persian-g2p-tiny`, MIT license — [model source](https://huggingface.co/mehdi-hf/persian-g2p-tiny).
- Mana voice data: CC0-1.0, as stated by the model author.

The model weights and G2P files are model assets, not source code. Their licenses and attribution remain distinct from the Apache-2.0 frontend code. The assets are not yet integrated into the APK or downloader in this milestone.
