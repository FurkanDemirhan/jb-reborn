# block-writer — ok

Process API tests: exitValue state, isAlive, destroy/destroyForcibly identity, waitFor blocking, waitFor(timeout) return values, zero/negative timeouts, null unit, interruption, plus guarded real-child-process cases.

### questions
- Does the selftest harness allow spawning /system/bin/sh from app_process? The two real-process tests skip themselves if not.
