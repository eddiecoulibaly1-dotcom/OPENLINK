# OPENLINK RF Mobile — Batch 36: OS-backed destination ownership

Date: 2026-12-02 UTC  
Branch: import/full-p2-2-h

## Change

Replaced the process-only destination exclusion with a two-layer lock:

- A reentrant in-process lock still supports the existing Worker/UIDT wrapper and nested DownloadEngine acquisition.
- A Java NIO exclusive FileLock is held on a stable, SHA-256-named file in the destination's private .openlink-locks directory for the full lease lifetime.
- A competing OPENLINK process receives BUSY for the same canonical destination. Different destinations remain independent.
- The kernel releases the OS lock after abrupt process death. The stable lock file is intentionally retained after normal release to avoid unlink/recreate inode races.
- Lock directory and lock file symlinks are rejected; the file is opened with NOFOLLOW_LINKS.
- Existing partial payload and strong-ETag metadata are not deleted by this lock. A later user/system retry must still validate them through DownloadResumeStore.

## Tests

- Standalone Kotlin/JVM runner: 10/10 PASS.
- Includes a real child-JVM contention test: second process is denied while the first holds the lock; after forcibly terminating the child process, the parent can acquire the same destination.
- JUnit source extended with stable lock-file and symlink fail-closed cases. Android Run 55 (46841742317) completed SUCCESS on code/report commit 2fd2058a4cdd354642a7fd49a9d31b84af2160d6: source verifier, testDebugUnitTest, assembleDebug, SHA-256 and artifact upload all passed (BUILD SUCCESSFUL in 1m 19s). Model Run 72 (46841742131) completed SUCCESS with 313 PASS lines, 0 FAIL lines; the destination-lock runner is 10/10 PASS.
- Local compiler: Kotlin/JVM and Java 21; local runner 10/10 PASS and JUnit source syntax checked with minimal stubs. GitHub CI uses JDK 17 / Kotlin 2.0.21.

## Scope and limitations

This is cross-process exclusion per destination, not a durable global quota ledger. Cache and daily-budget aggregate reservations remain process-local; the current Worker and UIDT service use the default app process. A future multi-process deployment must add a cross-process global quota/budget transaction or continue to reject multi-process scheduling.

Lock files are retained to preserve inode identity and currently are not garbage-collected. Their directory is outside the .bin/.resume.part payload accounting; bounded lock-file maintenance remains a follow-up.

No phone/ADB validation is available. No claim of Android 14/16 runtime acceptance is made. The original ProxySafe archive (113 files; expected SHA-256 87eafc420846308fadc11e1aa26c6a80f3ca60f13b1552948ecebcfc49de2f6a) remains unavailable for exact path/hash reconciliation.

## Safety

No radio scanning, network switching, captive-portal bypass, private-network access, TLS bypass, or operator-policy circumvention is introduced. The lock protects only OPENLINK's own app-private download destination.
