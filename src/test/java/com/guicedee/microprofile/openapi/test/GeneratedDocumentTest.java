// SPDX-License-Identifier: Apache-2.0
package com.guicedee.microprofile.openapi.test;

import com.guicedee.client.IGuiceContext;
import com.guicedee.client.services.IGuiceDiscovery;
import com.guicedee.microprofile.openapi.MicroProfileOpenApi;
import jakarta.ws.rs.ApplicationPath;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Application;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.openapi.OASFactory;
import org.eclipse.microprofile.openapi.annotations.OpenAPIDefinition;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.info.Info;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;
import org.eclipse.microprofile.openapi.models.OpenAPI;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Collection;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Generates a document from MicroProfile OpenAPI annotations that are registered through {@link IGuiceDiscovery},
 * in SPI discovery mode, so no class path scan is involved.
 */
public class GeneratedDocumentTest {
    private String previousMode;

    @BeforeEach
    void spiMode() {
        previousMode = System.setProperty("GUICEDEE_DISCOVERY_MODE", "spi");
        MicroProfileOpenApi.reset();
    }

    @AfterEach
    void restore() {
        MicroProfileOpenApi.reset();
        if (previousMode == null) System.clearProperty("GUICEDEE_DISCOVERY_MODE");
        else System.setProperty("GUICEDEE_DISCOVERY_MODE", previousMode);
    }

    @Test
    void documentComesFromTheRegisteredAnnotations() {
        OpenAPI model = MicroProfileOpenApi.model();
        assertEquals("Guiced Pets", model.getInfo().getTitle());
        assertEquals("1.2.3", model.getInfo().getVersion());
        var pet = model.getPaths().getPathItem("/pets/{id}");
        assertNotNull(pet, "The JAX-RS resource path is described");
        assertEquals("Find a pet", pet.getGET().getSummary());
        assertEquals(List.of("pets"), pet.getGET().getTags());
        assertNotNull(pet.getGET().getResponses().getAPIResponse("200"));
        assertNotNull(model.getComponents().getSchemas().get("PetModel"), "A referenced, unannotated type is indexed");
    }

    @Test
    void yamlAndJsonCarryTheSameDocument() {
        assertTrue(MicroProfileOpenApi.yaml().contains("title: Guiced Pets"));
        assertTrue(MicroProfileOpenApi.json().contains("\"title\" : \"Guiced Pets\"")
                || MicroProfileOpenApi.json().contains("\"title\":\"Guiced Pets\""));
    }

    @Test
    void factoryResolverBuildsModelObjects() {
        var info = OASFactory.createInfo().title("Built").version("1");
        assertEquals("Built", info.getTitle());
    }

    @Test
    void documentIsBoundAndDiscardedWithTheGuicedLifecycle() throws Exception {
        var context = IGuiceContext.instance();
        try {
            IGuiceContext.registerModule(GeneratedDocumentTest.class);
            context.inject();
            context.getLoadingFinished().toCompletionStage().toCompletableFuture()
                    .get(30, java.util.concurrent.TimeUnit.SECONDS);
            var injected = IGuiceContext.get(OpenAPI.class);
            assertEquals("Guiced Pets", injected.getInfo().getTitle());
            assertSame(injected, MicroProfileOpenApi.model());
            var first = MicroProfileOpenApi.document();
            context.destroy();
            assertNotSame(first, MicroProfileOpenApi.document(), "A new lifecycle generates its own document");
        } finally {
            context.destroy();
        }
    }

    @OpenAPIDefinition(info = @Info(title = "Guiced Pets", version = "1.2.3"))
    @ApplicationPath("/")
    public static class PetApplication extends Application {}

    @Path("/pets")
    @Tag(name = "pets")
    public static class PetResource {
        @GET
        @Path("/{id}")
        @Produces(MediaType.APPLICATION_JSON)
        @Operation(summary = "Find a pet")
        @APIResponse(responseCode = "200", description = "The pet",
                content = @Content(schema = @Schema(implementation = PetModel.class)))
        public PetModel find(@PathParam("id") String id) {
            return new PetModel();
        }
    }

    public static class PetModel {
        public String name;
        public int age;
    }

    public static final class Fixture implements IGuiceDiscovery<Fixture> {
        @Override
        public Collection<Class<?>> classes() {
            return List.of(PetApplication.class, PetResource.class);
        }
    }
}
