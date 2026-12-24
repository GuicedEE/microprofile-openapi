// SPDX-License-Identifier: Apache-2.0
package com.guicedee.microprofile.openapi;

import org.eclipse.microprofile.openapi.annotations.Components;
import org.eclipse.microprofile.openapi.annotations.ExternalDocumentation;
import org.eclipse.microprofile.openapi.annotations.OpenAPIDefinition;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.callbacks.Callback;
import org.eclipse.microprofile.openapi.annotations.callbacks.Callbacks;
import org.eclipse.microprofile.openapi.annotations.extensions.Extension;
import org.eclipse.microprofile.openapi.annotations.extensions.Extensions;
import org.eclipse.microprofile.openapi.annotations.headers.Header;
import org.eclipse.microprofile.openapi.annotations.links.Link;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.media.SchemaProperty;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameters;
import org.eclipse.microprofile.openapi.annotations.parameters.RequestBody;
import org.eclipse.microprofile.openapi.annotations.parameters.RequestBodySchema;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponseSchema;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponses;
import org.eclipse.microprofile.openapi.annotations.security.OAuthScope;
import org.eclipse.microprofile.openapi.annotations.security.SecurityRequirement;
import org.eclipse.microprofile.openapi.annotations.security.SecurityRequirements;
import org.eclipse.microprofile.openapi.annotations.security.SecurityRequirementsSet;
import org.eclipse.microprofile.openapi.annotations.security.SecurityScheme;
import org.eclipse.microprofile.openapi.annotations.security.SecuritySchemes;
import org.eclipse.microprofile.openapi.annotations.servers.Server;
import org.eclipse.microprofile.openapi.annotations.servers.Servers;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;
import org.eclipse.microprofile.openapi.annotations.tags.Tags;

import java.lang.annotation.Annotation;
import java.util.List;

/**
 * The MicroProfile OpenAPI annotation types this module registers with the Guiced discovery SPIs.
 *
 * <p>Each type is queried through {@code com.guicedee.client.utils.Discovery}, which answers from the classes
 * registered through {@code IGuiceDiscovery} and, in scan mode, from the Guiced scan result. The queries cover
 * classes, methods, fields and parameters, so the classes that carry any of these annotations reach the document
 * generator without a scanner of this module's own.</p>
 */
public final class MicroProfileOpenApiAnnotations {
    private static final List<Class<? extends Annotation>> TYPES = List.of(
            OpenAPIDefinition.class, Components.class, ExternalDocumentation.class, Operation.class,
            Callback.class, Callbacks.class, Extension.class, Extensions.class, Header.class, Link.class,
            Schema.class, SchemaProperty.class,
            Parameter.class, Parameters.class, RequestBody.class, RequestBodySchema.class,
            APIResponse.class, APIResponseSchema.class, APIResponses.class,
            OAuthScope.class, SecurityRequirement.class, SecurityRequirements.class, SecurityRequirementsSet.class,
            SecurityScheme.class, SecuritySchemes.class,
            Server.class, Servers.class, Tag.class, Tags.class);

    private MicroProfileOpenApiAnnotations() {}

    /**
     * Returns the registered annotation types, including the repeatable containers.
     *
     * @return an immutable list of MicroProfile OpenAPI annotation types
     */
    public static List<Class<? extends Annotation>> types() {
        return TYPES;
    }
}
