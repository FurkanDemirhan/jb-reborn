# block-writer — ok

Reflect edge-case self tests: Parameter (names, types, varargs, equals, annotations), Executable/Constructor parameters, Method/Field/Class annotation lookups and default values, bridge methods, Package via definePackage (versions, sealing, annotations), Modifier flags and toString order, Proxy dispatch/Object-method/exception semantics, and the DelegateLastClassLoader/InMemoryDexClassLoader surface.

### questions
- Can the self-test build generate a tiny dex at runtime (e.g. an in-memory class loader fixture) so DelegateLastClassLoader/InMemoryDexClassLoader construction can be tested?
- Is Class.getAnnotationsByType part of the compat layer on this ROM (the test asserts the documented NullPointerException for a null annotation type)?
