# block-writer — ok

ReflectPackageTests covers java.lang.Package: name/toString/hashCode/equals, metadata getters, sealing (isSealed and isSealed(URL) with sameFile semantics), isCompatibleWith version comparison and error cases, AnnotatedElement methods, and static/ClassLoader package access.

### questions
- Can the harness emit an annotated package-info class (or a helper jar) so package annotation presence cases can be tested?
