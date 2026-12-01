# GitHub source import — status (2026-12-01)

- Repository: https://github.com/eddiecoulibaly1-dotcom/OPENLINK
- Branch: `main` (repository initialized)
- Current complete local archive: `OPENLINK_RF_Mobile_P2_2_I_Android16_QuotaPolicy.zip`
- Archive SHA-256: `d02d0258d91652aaa8d7bd82902a2ba5be550a363980224610a8a4f4e35b11ff`
- Archive contains 113 source/document/script files (142 entries including directory records).
- Previous P2.2-H archive SHA-256: `d70cdae0f27d786a9ba58a9672afbc78f972529228e11dabcbbb0adbf22f3049` (110 files).
- A small P2.2-I scheduler-policy module, focused test runner and research note have been committed under `prototype/p2.2-i/` (partial import, not the full app).\n- **Full source import remains pending.** The GitHub connector supports text-file commits but no bulk upload of a local archive. Container networking also cannot resolve github.com for a direct git push.
- CI will fail fast with a clear source-missing error until the full source is extracted under `android/P2.2-H/`.

## Recommended local import
1. Download the P2.2-I ZIP from this conversation.
2. Extract its `OPENLINK_RF_Mobile_P2_2_H` directory as `android/P2.2-H` in the repository clone.
3. Commit/push all files, including Gradle files, app, docs, scripts, tests.
4. Check the Android CI run and APK artifact. No build or device connectivity is claimed before this.
