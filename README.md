# starlarkt

<div align="center">

![project logo](.idea/icon.svg)

</div>

Implementation of [Starlark](https://github.com/bazelbuild/starlark) in pure Kotlin.

> Starlark is strongly influenced by Python, Starlark syntax is
> a strict subset of Python, and Starlark semantics is almost a subset of
> that language.
>
> – [Starlark spec](https://github.com/bazelbuild/starlark/blob/master/spec.md)

## Goals

- works
- passes upstream test suite even
- pure Kotlin Multiplatform (no dependency on the JVM)
- simplicity of implementation
- well-documented and reasonably clean code

## Non-goals

- performance

  starlarkt is currently a tree-walk interpreter.
  [The Go implementation of Starlark is a bytecode virtual machine](https://github.com/google/starlark-go/blob/master/internal/compile/compile.go).
  In the future a bytecode virtual machine may be implemented for starlarkt, but it's not deemed important.

## Resources

- [overview](https://bazel.build/rules/language)
- [Starlark implementation in Go by Google](https://github.com/google/starlark-go):
    - [spec (Bazel (official?) version)][bazel_spec]
    - [spec (Go version)][go_spec], including [grammar][go_grammar]
    - [implementation doc](https://github.com/google/starlark-go/blob/master/doc/impl.md)
- [Starlark implementation in Java by Google](https://github.com/bazelbuild/bazel/tree/master/src/main/java/net/starlark/java)
    - [spec (Java version)][java_spec], including [grammar][java_grammar]
    - [PR: explicitly state that Starlark syntax is a strict subset of Python](https://github.com/bazelbuild/starlark/pull/258)
- [Starlark implementation in Rust by Facebook](https://github.com/facebook/starlark-rust)
- [test suite](https://github.com/bazelbuild/starlark/tree/master/test_suite)
- [language design](https://github.com/bazelbuild/starlark/blob/master/design.md)
- [awesome-starlark](https://github.com/laurentlb/awesome-starlark)

Yes, the useful info is kinda all over the place.

## Development

**Practices**

- Follow [Kotlin coding conventions](https://kotlinlang.org/docs/coding-conventions.html)
- Follow [Kotlin best practices for library designers](https://kotlinlang.org/docs/api-guidelines-introduction.html)
- Follow [Semantic Line Breaks](https://sembr.org)

### Native executable

Build a native executable (here, Apple Silicon):

```console
$ ./gradlew :app:linkDebugExecutableMacosArm64
```

Run it:

```console
$ ./app/build/bin/macosArm64/debugExecutable/starlarkt.kexe
```

### JVM

Build a JVM jar and startup script:

```console
$ ./gradlew :app:installJvmDist
```

Run it:

```console
$ ./app/build/install/app-jvm/bin/app
```

### Tests

Run tests (on JVM, because it supports JUnit, which has more cool features than plain `kotlin.test`):

```console
$ ./gradlew :interpreter:jvmTest
```

[bazel_spec]: https://github.com/bazelbuild/starlark/blob/master/spec.md

[go_spec]: https://github.com/google/starlark-go/blob/master/doc/spec.md

[go_grammar]: https://github.com/google/starlark-go/blob/master/syntax/grammar.txt

[java_spec]: https://github.com/bazelbuild/starlark/blob/master/spec.md

[java_grammar]: https://github.com/bazelbuild/starlark/blob/master/spec.md#grammar-reference
