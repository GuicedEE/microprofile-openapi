// SPDX-License-Identifier: Apache-2.0
module com.guicedee.microprofile.openapi.test {
    requires transitive com.guicedee.microprofile.openapi;
    requires org.junit.jupiter.api;
    requires jakarta.ws.rs;

    exports com.guicedee.microprofile.openapi.test to
            com.google.guice;

    opens com.guicedee.microprofile.openapi.test to
            org.junit.platform.commons,
            com.google.guice;

    provides com.guicedee.client.services.IGuiceDiscovery with
            com.guicedee.microprofile.openapi.test.GeneratedDocumentTest.Fixture;
}
