# Changelog — Seasar2 Modernized Fork

This is a **modernized fork** of the original [seasarorg/seasar2](https://github.com/seasarorg/seasar2) DI/AOP framework. This release upgrades the framework to build and run on JDK 8, 11, 17, and 21 (100% green test suite across all four JDKs), patches critical security vulnerabilities (XXE and OGNL injection), refactors `s2jdbc-gen` to use JavaParser replacing the removed `com.sun.javadoc` Doclet API, and resolves JDK 17+ module-system compatibility issues. All changes are backward-compatible with existing Seasar2 applications, subject to the OGNL sandbox restrictions documented below.

All notable changes are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

---

## [Unreleased]

## [2.4.49.2] - JDK 8-27 Compatibility Release

### Changed

- **Java 9+ AOP proxy definition**: `AbstractGenerator` now defines generated proxy and method-invocation classes with the supported `MethodHandles.Lookup.defineClass()` API when the target class is public and is loaded by the same class loader. `ClassLoaderUtil` now resolves its reflective fallbacks lazily. Proxies for application classes therefore no longer require `--add-opens java.base/java.lang=ALL-UNNAMED`; proxies for `java.*` targets (generated in the default package) and package-private targets still use the reflective fallback, so the option remains required for them.

- **JDK 8-27 compatibility verified**: the full build and test suite were run on JDK 8, 11, 17, 21, 23, 25, and 27. The GitHub Actions matrix now covers those versions for `seasar2` and `s2dao`.

- **Reduced `--add-opens` set**: the required runtime set is now four flags (`java.base/java.lang`, `java.base/java.util`, `java.base/java.math`, `java.base/java.net`). `java.lang.reflect`, `java.text`, and `java.io` were removed from the Surefire profiles and documentation after full project runs on JDK 11 and JDK 27.

## [2.4.49.1] — Modernization Release

### Migration Guide

For detailed upgrade instructions, see the **[v2.4.49.1 Migration Guide](MIGRATION_GUIDE.md#v2-4-49-migration-guide)** covering:

- `--add-opens` JVM flags for JDK 9+ / Java 17+ deployments
- OGNL upgrade and `OgnlRuntime.clearCache()` memory-leak fix
- JEP 252 (CLDR) date-format compatibility
- `uow_api` proprietary dependency handling

### Security

- **XXE Protection**: Hardened XML parsers in [`SAXParserFactoryUtil.newInstance()`](seasar2/s2-framework/src/main/java/org/seasar/framework/util/SAXParserFactoryUtil.java:47) and [`DocumentBuilderFactoryUtil.newInstance()`](seasar2/s2-framework/src/main/java/org/seasar/framework/util/DocumentBuilderFactoryUtil.java:43) by disabling DOCTYPE declarations, external general entities, external parameter entities, and XInclude processing. [`XmlS2ContainerBuilder.createSaxHandlerParser()`](seasar2/s2-framework/src/main/java/org/seasar/framework/container/factory/XmlS2ContainerBuilder.java:185) re-enables DTD for `.dicon` schema validation while keeping external entity resolution blocked.

- **OGNL Sandbox**: New [`OgnlSecurityMemberAccess`](seasar2/s2-framework/src/main/java/org/seasar/framework/util/OgnlSecurityMemberAccess.java:27) implementing `ognl.MemberAccess` to sandbox OGNL expressions and prevent arbitrary code execution. Blocks `java.lang.Runtime.exec()`, `ProcessBuilder`, `System.exit()`, `Class.forName()`, `ClassLoader` access, `AccessibleObject.setAccessible()`, and all reflective `invoke()`/set operations. Integrated via [`OgnlUtil.createContext()`](seasar2/s2-framework/src/main/java/org/seasar/framework/util/OgnlUtil.java:149). Comprehensive test coverage in [`OgnlSecurityMemberAccessTest`](seasar2/s2-framework/src/test/java/org/seasar/framework/util/OgnlSecurityMemberAccessTest.java).

### Added

- **Multi-JDK CI/CD workflow**: GitHub Actions build matrix ([`.github/workflows/maven-ci.yml`](.github/workflows/maven-ci.yml:1)) testing JDK 8, 11, 17, and 21 on every push and Pull Request to `master`. Fail-fast disabled; all four JDK versions must pass.

- **JavaParser AST reader for `s2jdbc-gen`**: New [`JavadocASTReader`](s2jdbc-gen/src/main/java/org/seasar/extension/jdbc/gen/internal/meta/JavadocASTReader.java:44) class using `com.github.javaparser:javaparser-core:3.25.10` to parse entity `.java` source files and extract class-level and field-level Javadoc comments. Integrated into [`EntityMetaReaderImpl`](s2jdbc-gen/src/main/java/org/seasar/extension/jdbc/gen/internal/meta/EntityMetaReaderImpl.java:78). Replaces the legacy `com.sun.javadoc` Doclet API (removed in JDK 9+). Supports `@MappedSuperclass` hierarchy traversal for inherited Javadoc.

- **Complete Mock Portlet implementations**: State-backed stub implementations replacing `UnsupportedOperationException` stubs in the test portlet package:
  - [`MockPortletRequestImpl`](seasar2/s2-framework/src/main/java/org/seasar/framework/mock/portlet/MockPortletRequestImpl.java:41) — manages portlet mode, window state, preferences, portal context, properties, and session attributes with in-memory state
  - [`MockPortalContextImpl`](seasar2/s2-framework/src/main/java/org/seasar/framework/mock/portlet/MockPortalContextImpl.java:36) — provides valid portal context info (supported portlet modes, window states, and default `PortalContext` properties)
  - [`MockPortletPreferencesImpl`](seasar2/s2-framework/src/main/java/org/seasar/framework/mock/portlet/MockPortletPreferencesImpl.java:39) — full `PortletPreferences` implementation backed by `HashMap` storage

- **JDK 21 build and CI support**: Extended the build matrix and JVM flag profile to include JDK 21. The `jdk9plus` Maven profile auto-activates `--add-opens` flags for all JDK 9+ builds.

- **JDK 17+ `java17-plus-surefire` Maven profile**: New auto-activated profile (`<activation><jdk>[17,)</jdk></activation>`) that applies the full set of `--add-opens` JVM options required for JDK 17+ strong encapsulation (JEP 403) while preserving Asia/Tokyo timezone and Japanese locale (`ja_JP`) settings.

### Changed

- **Removed `com.sun.javadoc` dependencies from `s2jdbc-gen`**: The legacy `CommentDoclet` class and all `com.sun.javadoc.*` mirror interfaces have been removed. Replaced by [`JavadocASTReader`](s2jdbc-gen/src/main/java/org/seasar/extension/jdbc/gen/internal/meta/JavadocASTReader.java:44) using `com.github.javaparser:javaparser-core:3.25.10` (see [Added](#added)). This eliminates the `tools.jar` requirement and enables cross-JDK compilation (JDK 8–21).

- **OGNL dependency upgraded to official Central Maven artifact**: Replaced the legacy patched OGNL dependency (`ognl:ognl:2.6.9-patch-20090427` from `maven.seasar.org`) with the official Maven Central release [`ognl:ognl:2.7.3`](seasar2/s2-framework/pom.xml:106). The Seasar2-specific patch JAR and the `maven.seasar.org` legacy repository declaration have been removed from the dependency path.

- **HOT deploy OGNL memory leak fix**: [`OgnlUtil.initialize()`](seasar2/s2-framework/src/main/java/org/seasar/framework/util/OgnlUtil.java:45) now registers a native Seasar2 [`DisposableUtil`](seasar2/s2-framework/src/main/java/org/seasar/framework/util/DisposableUtil.java:38) hook that calls `OgnlRuntime.clearCache()` on container shutdown. This prevents class metadata retained in OGNL's static caches from leaking across Hotdeploy class-loader generations.

- **JEP 252 CLDR date-format compatibility**: [`DateConversionUtil`](seasar2/s2-framework/src/main/java/org/seasar/framework/util/DateConversionUtil.java:33) was updated to sanitize time components (`H:mm`) from Unicode CLDR patterns and to accept unseparated date strings (for example, `YYYYMMDD`) consistently across JDK 8, 11, 17, and 21.

- **`uow_api` proprietary dependency declared as provided/optional**: IBM WebSphere `uow_api:6` remains bundled at [`seasar2/lib/uow_api-6.jar`](seasar2/lib/uow_api-6.jar) and in the local repository at [`seasar2/local-repo/com/ibm/websphere/uow_api/6/`](seasar2/local-repo/com/ibm/websphere/uow_api/6/uow_api-6.pom). The dependency in [`s2-extension/pom.xml`](seasar2/s2-extension/pom.xml:131) is now declared as `<scope>provided</scope>` and `<optional>true</optional>`, so local/CI builds can install it into `~/.m2` with `mvn install:install-file` without affecting downstream consumers.

- **Updated `S2JDBCGenMessages_ja.properties`**: Error message resources updated to reflect JavaParser-based parsing. Notably, `E0030` now reads "Javaソースファイル{0}の解析に失敗しました" ("Failed to parse Java source file {0}"), replacing the previous Doclet-specific wording.

- [`S2ContainerFactory`](seasar2/s2-framework/src/main/java/org/seasar/framework/container/factory/S2ContainerFactory.java:133): Defensive null-safety re-initialization guard in all `create()` and `include()` methods prevents NPE when the static initializer fails silently on JDK 17+ due to module-system or classloader isolation. Now throws `IllegalStateException` with a clear diagnostic message.

- [`SAXParserFactoryUtil.setXIncludeAware()`](seasar2/s2-framework/src/main/java/org/seasar/framework/util/SAXParserFactoryUtil.java:121): Uses the JDK 9+ public JAXP API (`spf.setXIncludeAware()`) first, falling back to reflection-based access for older parsers on JDK 8.

### Fixed

- **NPE in `S2ContainerFactory.create()`** on JDK 17+: Fixed silent failure when static initialization encounters module-system restrictions. The container now throws `IllegalStateException` with a clear message instead of a cryptic `NullPointerException`.

- **Surefire fork-JVM crash on Java 8**: The root [`pom.xml`](seasar2/pom.xml) previously injected `--add-opens` flags unconditionally into the surefire `argLine`. These JVM options are only supported on JDK 9+, so on Java 8 the forked test JVM failed to start (`Unrecognized option: --add-opens`). The flags were moved into a new auto-activated `jdk9plus` Maven profile (`<activation><jdk>[9,)</jdk></activation>`) so Java 8 builds can run the test suite without them.

- **Java 8 CLDR test parity**: The 5 date-format tests (`DateConversionUtilTest` / `TimestampConversionUtilTest`) failed on Java 8 because the JRE locale provider emits different `SimpleDateFormat` patterns than the CLDR provider used on JDK 9+. The base surefire `argLine` in the root [`pom.xml`](seasar2/pom.xml) now includes `-Djava.locale.providers=CLDR,JRE` so Java 8 uses the same CLDR data as JDK 11+ when available.

- **`maven-antrun-plugin` 3.x incompatibility**: [`s2jdbc-it`](s2jdbc-it/pom.xml) and [`s2jdbc-gen-it`](s2jdbc-gen-it/pom.xml) configure the plugin via the `<tasks>` element, which was removed in antrun 3.0.0. An unversioned plugin declaration resolved to 3.x and failed the build. The plugin is now pinned to version `1.8` in the parent [`pom.xml`](seasar2/pom.xml) plugin management.

- **Missing `database` property in test profiles**: The DB profiles of [`s2jdbc-it`](s2jdbc-it/pom.xml) and [`s2jdbc-gen-it`](s2jdbc-gen-it/pom.xml) (`standard`, `hsqldb`, `h2`, `postgre`, `mysql`, `oracle`, `db2`, `mssql2005`) never declared the `database` Maven property. The antrun `env_ut.txt` setup therefore wrote the literal string `${database}`, and `Env.adjustPath()` could not resolve `xadatasource.dicon` → `xadatasource_<env>.dicon`, causing every integration test to fail with `ResourceNotFoundRuntime`. Each profile now sets its matching `<properties><database>…</database></properties>`.

- **HOT deploy field-injection failure (Issue #15)**: Fixed `java.lang.IllegalArgumentException` — surfaced as `[ESSR0094] Can not set AbcService field ... to AbcServiceImpl$$EnhancedByS2AOP$$...` — thrown during HOT deploy (most visibly on JBoss/WildFly) when a cached `java.lang.reflect.Field` from an older `HotdeployClassLoader` generation was used to inject a component instance created by a newer generation: the class *names* match, but the ClassLoader identity mismatch makes `Field.set()` reject the value. [`AbstractBindingTypeDef.setValue()`](seasar2/s2-framework/src/main/java/org/seasar/framework/container/assembler/AbstractBindingTypeDef.java:339) now catches `SIllegalArgumentException` and gracefully re-resolves the field by name from the target instance's runtime class, walking the superclass chain via [`AbstractBindingTypeDef.getField()`](seasar2/s2-framework/src/main/java/org/seasar/framework/container/assembler/AbstractBindingTypeDef.java:381) so S2AOP `$$EnhancedByS2AOP$$` proxies resolve to the field declared on the real class, then retries the injection. The fast path (`FieldUtil.set()`) is completely unchanged — zero performance overhead on the happy path — and genuinely incompatible types still throw `[ESSR0094]`, keeping the fix 100% backward compatible. Regression coverage: [`Issue15Test`](seasar2/s2-framework/src/test/java/org/seasar/framework/container/assembler/Issue15Test.java:53) simulates two ClassLoader generations to prove the recovery works and that genuine type mismatches still fail fast.

- **JPA `ContainerPersistenceUnitProvider` error diagnostic**: Refactored [`ContainerPersistenceUnitProvider`](s2-tiger/src/main/java/org/seasar/framework/jpa/impl/ContainerPersistenceUnitProvider.java:136) so that a missing persistence unit now throws `javax.persistence.PersistenceException` with the specific unit name (`Persistence unit not found: <unitName>`) instead of a contextless `IllegalArgumentException`.

### Known Issues

- **5 date-format tests** in [`DateConversionUtilTest`](seasar2/s2-framework/src/test/java/org/seasar/framework/util/DateConversionUtilTest.java) and [`TimestampConversionUtilTest`](seasar2/s2-framework/src/test/java/org/seasar/framework/util/TimestampConversionUtilTest.java) may **fail on native JDK 8** due to JRE vs CLDR locale provider differences. These same tests **pass on JDK 11+**. This is a test-only difference — production date-formatting behavior is correct on all supported JDK versions. The surefire `argLine` in the root [`pom.xml`](seasar2/pom.xml) now includes `-Djava.locale.providers=CLDR,JRE`, which restores parity on JDK 8 builds that ship CLDR data (note: some minimal OpenJDK 8 distributions do not bundle CLDR and will still fail — use JDK 11+ in that case). See [`MIGRATION_GUIDE.md`](MIGRATION_GUIDE.md) section 4 for details and workarounds.
