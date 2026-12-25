# Guiced MicroProfile OpenAPI

![Java 25+](https://img.shields.io/badge/Java-25%2B-green)
![MicroProfile OpenAPI 4.1](https://img.shields.io/badge/MicroProfile%20OpenAPI-4.1-green)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue)](https://www.apache.org/licenses/LICENSE-2.0)

MicroProfile OpenAPI annotations and document generation for [Guiced](https://github.com/GuicedEE). The module registers the `org.eclipse.microprofile.openapi.annotations.*` types with the Guiced core discovery SPIs, resolves the annotated application classes through `com.guicedee.client.utils.Discovery` and generates the OpenAPI document from them. It adds no classpath scanner of its own. [`com.guicedee.openapi`](https://github.com/GuicedEE/OpenAPI) serves the finished model on `GET /openapi`.

JPMS module `com.guicedee.microprofile.openapi` · Java 25+ · MicroProfile OpenAPI API 4.1.1 · SmallRye OpenAPI 4.3.5 (as the Guiced named-module wrappers) · Jackson 3 only

## Engine decision

**Decision: wrap SmallRye OpenAPI. The engine is not native.**

SmallRye OpenAPI is the MicroProfile OpenAPI reference implementation that Quarkus, Open Liberty and others ship. It already implements the model API and its `OASFactoryResolver`, the annotation and Jakarta REST scanners, the static document merge, `OASModelReader` and `OASFilter` handling, and every `mp.openapi.*` setting. A native engine would re-implement that behaviour to pass the same TCK.

The Guiced parts stay native. SmallRye never walks a class path here. It is handed a Jandex index, and that index is built only from what the Guiced discovery SPIs report (see [How discovery works](#how-discovery-works)). Its configuration comes from the Guiced MicroProfile Config module. Its lifecycle is the Guiced lifecycle.

### Dependency impact

| Concern | What this module does | Consequence |
| --- | --- | --- |
| Jackson | **Jackson 2 is never shipped.** SmallRye OpenAPI 4.3.5 reads and writes through `JsonIO`, whose only reachable implementation is written against Jackson 2. The Guiced wrapper [`smallrye-openapi-core`](https://github.com/GuicedEE/Services/tree/master/MicroProfile/smallrye-openapi-core) replaces that one class (`JacksonJsonIO`) with a Jackson 3 implementation (`tools.jackson.databind`, `tools.jackson.dataformat.yaml`, SnakeYAML Engine). | The module graph contains Jackson 3 (`tools.jackson`, 3.3.1, managed by the Guiced BOM) and no `com.fasterxml.jackson.databind`, `.core` or `.dataformat.*`. `com.fasterxml.jackson.annotation` 2.x is the single Jackson 2 artifact that remains, because Jackson 3 itself depends on it. A `maven-enforcer-plugin` rule in this pom (`enforce-no-jackson-2`) fails the build if `jackson-databind`, `jackson-core`, a Jackson 2 dataformat, module or datatype, or `org.yaml:snakeyaml` reaches the dependency tree. |
| SmallRye OpenAPI as named modules | `com.guicedee.services:smallrye-openapi-core`, `-model` and `-jaxrs` (Services repository) repackage the upstream `smallrye-open-api-*` 4.3.5 artifacts with real descriptors: `io.smallrye.openapi.core`, `io.smallrye.openapi.model`, `io.smallrye.openapi.jaxrs`, as for `jandex`, `config-core` and `health-core`. | No filename-based automatic module is on the module path, so Maven prints no "Required filename-based automodules" publish warning. The upstream artifacts are not dependencies; keep one provider of `io.smallrye.openapi` on the module path. |
| Jandex | Uses the Guiced Jandex module (`com.guicedee.services:jandex`, module `jandex`). `io.smallrye:jandex` is not a dependency of the wrappers. | One owner of `org.jboss.jandex`, no split package. The index is built in memory from the discovery results. |
| MicroProfile Config | `microprofile-config-api` is not a dependency of the wrappers. `org.eclipse.microprofile.config` is exported by the Guiced config module (`io.smallrye.config.core`). The module requires `com.guicedee.microprofile.config`. | `mp.openapi.*` is resolved through the Guiced config instance, including `META-INF/microprofile-config.properties` of the deployment, system properties and environment. |
| `OASFactoryResolver` | Provided by `io.smallrye.openapi.core` (`provides ... with io.smallrye.openapi.spi.OASFactoryResolverImpl`). This module deliberately does not add a second provider. | `OASFactoryResolver.instance()` fails with "Multiple OASFactoryResolver implementations found" when two providers are present. |
| Other transitive artifacts | `smallrye-common-classloader`, `jboss-logging`, `snakeyaml-engine` (Jackson 3 YAML). | All already named modules. |

## Installation

```xml
<dependency>
  <groupId>com.guicedee</groupId>
  <artifactId>microprofile-openapi</artifactId>
</dependency>
```

Add `com.guicedee:openapi` as well to serve the document on `GET /openapi`, `/openapi.json` and `/openapi.yaml`. `openapi` treats this module as optional: with this module present and `guicedee.openapi.model` at its default (`auto`), `openapi` serves this module's document instead of the Swagger-annotation model.

## How discovery works

The Guiced SPIs are the only way classes reach the generator.

| Guiced SPI | Registration |
| --- | --- |
| `IGuiceConfigurator` | `OpenApiScanConfig` turns on annotation, field and method information in the Guiced scan. It does nothing in `GUICEDEE_DISCOVERY_MODE=spi`. |
| `Discovery` (client) | `OpenApiIndexer` asks `Discovery.annotatedClasses`, `classesWithMethodAnnotation`, `classesWithFieldAnnotation` and `classesWithParameterAnnotation` for every type in `MicroProfileOpenApiAnnotations`, and for `@Path` and `@ApplicationPath`. It adds `Discovery.registeredClasses()`. In scan mode it also reads the class files of the classes in the Guiced scan result, without loading them. Types that those classes refer to (model classes from other libraries) are added from their class files. |
| `IGuiceDiscovery` | Applications in SPI mode list their resource, application and model classes here, as for every other Guiced integration. See the client [SPI discovery guide](https://github.com/GuicedEE/Client/blob/master/SPI_DISCOVERY.md). |
| `IGuiceModule` | `OpenApiModule` binds `org.eclipse.microprofile.openapi.models.OpenAPI` to the generated model. |
| `IGuicePostStartup`, `IGuicePreDestroy` | `OpenApiLifecycle` generates the document after startup and discards it on destroy, so a later deployment in the same process never sees an earlier model. |
| `provides` and `META-INF/services` | Registered in `module-info.java` and, for class path launches of the test fixtures, in `src/test/resources/META-INF/services`. |

`@OpenAPIDefinition` is read from `jakarta.ws.rs.core.Application` subclasses and `package-info`, as the MicroProfile OpenAPI specification and SmallRye define it.

## Use

```java
@OpenAPIDefinition(info = @Info(title = "Pets", version = "1.0"))
@ApplicationPath("/")
public class PetApplication extends Application {}

@Path("/pets")
public class PetResource {
    @GET @Path("/{id}")
    @Operation(summary = "Find a pet")
    @APIResponse(responseCode = "200", content = @Content(schema = @Schema(implementation = Pet.class)))
    public Pet find(@PathParam("id") String id) { ... }
}
```

```java
String yaml = MicroProfileOpenApi.yaml();       // or json(), or model()
OpenAPI model = IGuiceContext.get(OpenAPI.class); // org.eclipse.microprofile.openapi.models.OpenAPI
```

Static documents (`META-INF/openapi.yaml|yml|json`), `mp.openapi.model.reader`, `mp.openapi.filter`, `mp.openapi.scan.*`, `mp.openapi.servers*`, `mp.openapi.schema.*` and the other `mp.openapi.*` settings are handled by SmallRye OpenAPI from the Guiced config.

## Limits

- Jakarta REST is the only resource scanner. SmallRye's Spring and Vert.x scanners are not included.
- MicroProfile OpenAPI API 4.1.1 has no `@Webhook` annotation. Webhooks come from a model reader or a static document.
- Swagger annotations (`io.swagger.v3.oas.annotations`) are not read by this module. `com.guicedee.openapi` serves either the Swagger model or this module's model on `/openapi`, `/openapi.json` and `/openapi.yaml`, never both merged. This module is selected when it is present and `guicedee.openapi.model` is `auto` or `microprofile`; `swagger` keeps the Swagger model. See [Choosing the OpenAPI model](https://github.com/GuicedEE/OpenAPI#choosing-the-openapi-model).
- In `GUICEDEE_DISCOVERY_MODE=spi` every resource, application and model class that is not reachable from a registered class must be registered.
- Native image has not been exercised.
- The wrappers are not published from here. Publishing the Services wrappers and this module is a maintainer action.

## Verification

- `mvn dependency:tree` shows `tools.jackson.*` and `com.fasterxml.jackson.core:jackson-annotations` only; the `enforce-no-jackson-2` rule runs in every build.
- `GeneratedDocumentTest` generates a document in SPI mode from annotations registered through `IGuiceDiscovery`, checks the YAML and JSON output and the injected model, and checks that a new Guiced lifecycle generates its own document.
- The official MicroProfile OpenAPI TCK 4.1.1 runs against the product through the `openapi` lane of [MicroProfile-TCK](https://github.com/GuicedEE/MicroProfile-TCK) (`python scripts/prepare_jpms.py --suite openapi`, then `python scripts/run_tcks.py --suite openapi --jvm-args-file target/jpms-openapi/jvm.args`).
