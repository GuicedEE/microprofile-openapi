// SPDX-License-Identifier: Apache-2.0
package com.guicedee.microprofile.openapi.implementations;

import com.guicedee.client.utils.Discovery;
import com.guicedee.microprofile.openapi.MicroProfileOpenApiAnnotations;
import io.github.classgraph.ClassInfo;
import io.github.classgraph.Resource;
import io.github.classgraph.ScanResult;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jboss.jandex.IndexView;
import org.jboss.jandex.Indexer;

import java.io.IOException;
import java.io.InputStream;
import java.lang.annotation.Annotation;
import java.lang.reflect.GenericArrayType;
import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;
import java.lang.reflect.WildcardType;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Builds the Jandex index SmallRye OpenAPI reads, from what the Guiced discovery SPIs report.
 *
 * <p>The index is fed from {@code Discovery}: the classes registered through {@code IGuiceDiscovery}, the classes
 * that carry a MicroProfile OpenAPI or Jakarta REST annotation, and, in scan mode, the classes of the Guiced scan
 * result (their bytes are read from the scan, no class is loaded for that). Types that these classes refer to, such as
 * model classes from other libraries, are added from their class files so that schemas resolve. No file system,
 * JAR or class path is walked here.</p>
 */
final class OpenApiIndexer {
    private static final Logger log = LogManager.getLogger(OpenApiIndexer.class);
    private static final String[] JAKARTA_REST_ANNOTATIONS = {"jakarta.ws.rs.Path", "jakarta.ws.rs.ApplicationPath"};
    private static final String[] PLATFORM_PREFIXES = {"java.", "javax.", "jdk.", "sun.", "com.sun.", "jakarta.",
            "org.eclipse.microprofile.openapi.annotations.", "org.eclipse.microprofile.openapi.models.",
            "org.eclipse.microprofile.openapi.spi."};
    private static final String API_PACKAGE = "org.eclipse.microprofile.openapi.";

    private final Indexer indexer = new Indexer();
    private final Set<String> indexed = new HashSet<>();

    private OpenApiIndexer() {}

    static IndexView index() {
        var builder = new OpenApiIndexer();
        Set<Class<?>> seeds = new LinkedHashSet<>(Discovery.registeredClasses());
        for (Class<? extends Annotation> annotation : MicroProfileOpenApiAnnotations.types()) {
            seeds.addAll(Discovery.annotatedClasses(annotation));
            seeds.addAll(Discovery.classesWithMethodAnnotation(annotation));
            seeds.addAll(Discovery.classesWithFieldAnnotation(annotation));
            seeds.addAll(Discovery.classesWithParameterAnnotation(annotation));
        }
        for (String name : JAKARTA_REST_ANNOTATIONS) {
            annotation(name).ifPresent(annotation -> seeds.addAll(Discovery.annotatedClasses(annotation)));
        }
        ScanResult scan = Discovery.scanResult();
        if (scan != null) {
            builder.indexScan(scan);
        }
        builder.indexClosure(seeds);
        return builder.indexer.complete();
    }

    @SuppressWarnings("unchecked")
    private static java.util.Optional<Class<? extends Annotation>> annotation(String name) {
        try {
            Class<?> type = Class.forName(name, false, Thread.currentThread().getContextClassLoader());
            return type.isAnnotation()
                    ? java.util.Optional.of((Class<? extends Annotation>) type)
                    : java.util.Optional.empty();
        } catch (ClassNotFoundException | LinkageError absent) {
            return java.util.Optional.empty();
        }
    }

    private void indexScan(ScanResult scan) {
        for (ClassInfo info : scan.getAllClasses()) {
            if (isPlatform(info.getName()) || !indexed.add(info.getName())) {
                continue;
            }
            try (Resource resource = info.getResource(); InputStream input = resource.open()) {
                indexer.index(input);
            } catch (IOException | RuntimeException failure) {
                indexed.remove(info.getName());
                log.debug("Could not index scanned class {}", info.getName(), failure);
            }
        }
    }

    private void indexClosure(Set<Class<?>> seeds) {
        Deque<Class<?>> pending = new ArrayDeque<>(seeds);
        Set<Class<?>> visited = new HashSet<>();
        while (!pending.isEmpty()) {
            Class<?> type = pending.removeFirst();
            if (type.isArray()) {
                pending.add(type.getComponentType());
                continue;
            }
            if (type.isPrimitive() || isPlatform(type.getName()) || !visited.add(type)) {
                continue;
            }
            indexClass(type);
            try {
                references(type).forEach(pending::add);
            } catch (LinkageError | RuntimeException failure) {
                log.debug("Could not inspect the references of {}", type.getName(), failure);
            }
        }
    }

    private void indexClass(Class<?> type) {
        if (!indexed.add(type.getName())) {
            return;
        }
        String resource = type.getName().replace('.', '/') + ".class";
        try (InputStream input = open(type, resource)) {
            if (input == null) {
                indexed.remove(type.getName());
                return;
            }
            indexer.index(input);
        } catch (IOException | RuntimeException failure) {
            indexed.remove(type.getName());
            log.debug("Could not index class {}", type.getName(), failure);
        }
    }

    private static InputStream open(Class<?> type, String resource) throws IOException {
        InputStream input = type.getModule().getResourceAsStream(resource);
        if (input == null && type.getClassLoader() != null) {
            input = type.getClassLoader().getResourceAsStream(resource);
        }
        return input;
    }

    private static Set<Class<?>> references(Class<?> type) {
        Set<Class<?>> found = new LinkedHashSet<>();
        Set<Type> seen = new HashSet<>();
        collect(type.getGenericSuperclass(), found, seen);
        for (Type contract : type.getGenericInterfaces()) {
            collect(contract, found, seen);
        }
        for (var field : type.getDeclaredFields()) {
            collect(field.getGenericType(), found, seen);
        }
        for (Method method : type.getDeclaredMethods()) {
            collect(method.getGenericReturnType(), found, seen);
            for (Type parameter : method.getGenericParameterTypes()) {
                collect(parameter, found, seen);
            }
        }
        for (Class<?> member : type.getDeclaredClasses()) {
            found.add(member);
        }
        if (type.getEnclosingClass() != null) {
            found.add(type.getEnclosingClass());
        }
        return found;
    }

    private static void collect(Type type, Set<Class<?>> found, Set<Type> seen) {
        if (type != null && !(type instanceof Class<?>) && !seen.add(type)) {
            return;
        }
        switch (type) {
            case null -> { }
            case Class<?> clazz -> found.add(clazz);
            case ParameterizedType parameterized -> {
                collect(parameterized.getRawType(), found, seen);
                for (Type argument : parameterized.getActualTypeArguments()) {
                    collect(argument, found, seen);
                }
            }
            case GenericArrayType array -> collect(array.getGenericComponentType(), found, seen);
            case WildcardType wildcard -> {
                for (Type bound : wildcard.getUpperBounds()) {
                    collect(bound, found, seen);
                }
            }
            case TypeVariable<?> variable -> {
                for (Type bound : variable.getBounds()) {
                    collect(bound, found, seen);
                }
            }
            default -> { }
        }
    }

    private static boolean isPlatform(String name) {
        // The API types themselves, not the packages below it, which hold the application of the official suite.
        if (name.startsWith(API_PACKAGE) && name.indexOf('.', API_PACKAGE.length()) < 0) {
            return true;
        }
        for (String prefix : PLATFORM_PREFIXES) {
            if (name.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }
}
