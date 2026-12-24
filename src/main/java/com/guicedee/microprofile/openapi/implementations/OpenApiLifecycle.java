// SPDX-License-Identifier: Apache-2.0
package com.guicedee.microprofile.openapi.implementations;

import com.guicedee.client.services.lifecycle.IGuicePostStartup;
import com.guicedee.client.services.lifecycle.IGuicePreDestroy;
import com.guicedee.microprofile.openapi.MicroProfileOpenApi;
import io.smallrye.mutiny.Uni;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.List;

/**
 * Generates the document once the injector is ready and discards it when the Guiced lifecycle ends.
 */
public class OpenApiLifecycle implements IGuicePostStartup<OpenApiLifecycle>, IGuicePreDestroy<OpenApiLifecycle> {
    private static final Logger log = LogManager.getLogger(OpenApiLifecycle.class);

    @Override
    public List<Uni<Boolean>> postLoad() {
        return List.of(Uni.createFrom().item(() -> {
            try {
                MicroProfileOpenApi.document();
            } catch (RuntimeException failure) {
                // The document is requested again on first use, which reports the failure to the caller.
                log.error("MicroProfile OpenAPI document generation failed", failure);
                MicroProfileOpenApi.reset();
            }
            return true;
        }));
    }

    @Override
    public void onDestroy() {
        MicroProfileOpenApi.reset();
    }
}
