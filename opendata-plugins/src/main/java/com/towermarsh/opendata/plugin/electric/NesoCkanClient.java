
/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.electric;

import com.towermarsh.opendata.foundation.HttpRequests;
import com.towermarsh.opendata.transport.HttpTransport;
import com.towermarsh.opendata.transport.HttpTransportOptions;
import com.towermarsh.opendata.parsing.JsonParserService;
import com.towermarsh.opendata.parsing.JsonValue;
import java.io.IOException;
import java.net.URI;
import static java.net.URI.create;
import static java.net.URLEncoder.encode;
import static java.net.http.HttpRequest.newBuilder;
import java.net.http.HttpRequest;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * NESO CKAN client: discovers CSV resources and downloads them using HTTPS.
 * Handles CKAN's relative, HTTP and DataStore resource URL variants.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
public final class NesoCkanClient {

    /** Logger for CKAN discovery and download diagnostics. */
    private static final Logger LOGGER = Logger.getLogger(NesoCkanClient.class.getName());

    /** Validated NESO endpoint, dataset and download settings. */
    private final NesoSettings settings;
    /** Shared JSON service decoding CKAN catalogue responses. */
    private final JsonParserService jsonParser;
    /** Shared HTTP transport retrieving catalogue and resource data. */
    private final HttpTransport transport;
    /** HTTPS-only transport policy derived from NESO connection and retry settings. */
    private final HttpTransportOptions transportOptions;

    /**
     * Creates a client.
     *
     * @param settings NESO settings
     * @param jsonParser framework JSON service
     * @param transport shared HTTP transport
     */
    public NesoCkanClient(NesoSettings settings, JsonParserService jsonParser, HttpTransport transport) {
        this.settings = Objects.requireNonNull(settings, "settings");
        this.jsonParser = Objects.requireNonNull(jsonParser, "jsonParser");
        this.transport = Objects.requireNonNull(transport, "transport");
        this.transportOptions = HttpTransportOptions.secure(settings.connectTimeout(), settings.retryPolicy());
    }

    /**
     * Lists CSV resources in the configured dataset matching the name filter.
     *
     * @param nameFilter resource name filter
     * @return matching resources, without local files
     * @throws IOException on network or catalogue failure
     * @throws InterruptedException if interrupted
     */
    public List<NesoResource> listCsvResources(Predicate<String> nameFilter)
            throws IOException, InterruptedException {
        Objects.requireNonNull(nameFilter, "nameFilter");

        var separator = settings.baseUrl().contains("?") ? "&" : "?";
        var uri = create(settings.baseUrl() + separator + "id="
                + encode(settings.datasetId(), StandardCharsets.UTF_8));
        var response = transport.getBytes(request(uri), transportOptions);
        return parseManifest(HttpRequests.decodeJsonUtf8(response), nameFilter);
    }

    /**
     * Interprets catalogue metadata independently of its HTTP transport.
     *
     * @param json CKAN response body
     * @param nameFilter resource name filter
     * @return matching CSV resources
     * @throws IOException if the catalogue or resource metadata is invalid
     */
    public List<NesoResource> parseManifest(String json, Predicate<String> nameFilter) throws IOException {
        Objects.requireNonNull(nameFilter, "nameFilter");
        var manifest = jsonParser.readTree(json);
        if (!manifest.field("success").booleanValue(false)) {
            throw new IOException("CKAN dataset lookup failed: " + settings.datasetId()
                    + "; details: " + manifest.field("error").json());
        }
        List<NesoResource> resources = new ArrayList<>();
        for (var resource : manifest.field("result").field("resources").elements()) {
            var name = resource.field("name").text("");

            if (!"CSV".equalsIgnoreCase(resource.field("format").text(""))
                    || !nameFilter.test(name)) {
                continue;
            }
            var downloadUrl = resolveDownloadUrl(resource, name);
            if (downloadUrl == null) {
                LOGGER.log(Level.WARNING,
                        "Skipping NESO CSV resource without usable URL: {0}", name);
                continue;
            }
            resources.add(new NesoResource(name, downloadUrl.toString(), null));
        }
        return List.copyOf(resources);
    }

    /**
     * Resolves resource metadata to a secure CSV download URL. CKAN can publish
     * HTTP URLs even when HTTPS works on its API host. DataStore resources have
     * a canonical HTTPS export path based on their ID.
     *
     * @param resource the JSON response
     * @param name name for the csv resource
     * @return a URI mapping data onto the name
     * @throws IOException if data cannot be read
     */
    private URI resolveDownloadUrl(JsonValue resource, String name)
            throws IOException {

        var base = create(settings.baseUrl()).resolve("/");
        var id = resource.field("id").text("").trim();
        var rawUrl = resource.field("url").text("").trim();
        var datastore = "datastore".equalsIgnoreCase(
                resource.field("url_type").text(""));
        var datastoreActive
                = resource.field("datastore_active").booleanValue(false);
        var datastoreUrl = (datastore || datastoreActive) && isUuid(id)
                ? base.resolve("datastore/dump/" + id) : null;
        // DataStore exports have a reliable canonical URL; CKAN may return
        // an outdated or insecure URL for this kind of resource.
        if (datastore && datastoreUrl != null) {
            return datastoreUrl;
        }
        if (rawUrl.isEmpty()) {
            return datastoreUrl;
        }
        URI parsed;
        try {
            parsed = URI.create(rawUrl);
        } catch (IllegalArgumentException exception) {
            if (datastoreUrl != null) {
                LOGGER.log(Level.WARNING,
                        "Invalid NESO URL for {0}; using HTTPS DataStore export instead",
                        name);
                return datastoreUrl;
            }
            throw new IOException("Invalid NESO CSV URL for resource '" + name
                    + "' (id=" + id + "): " + rawUrl, exception);
        }
        var candidate = parsed;
        if (!candidate.isAbsolute()) {
            // Resolve relative paths from the NESO API root,
            // not from /api/3/action/.
            candidate = base.resolve(candidate.getRawAuthority() == null
                    && !rawUrl.startsWith("/") ? "/" + rawUrl : rawUrl);
        }
        if ("http".equalsIgnoreCase(candidate.getScheme())
                && candidate.getHost() != null
                && candidate.getHost().equalsIgnoreCase(base.getHost())
                && candidate.getRawUserInfo() == null) {
            // Upgrade HTTP only for the same host as the HTTPS catalogue.
            candidate = URI.create("https:" + candidate.toString().substring(
                    candidate.getScheme().length() + 1));
            LOGGER.log(Level.INFO, "Upgraded NESO resource URL to HTTPS: {0}", name);
        }
        if (!"https".equalsIgnoreCase(candidate.getScheme())
                || candidate.getHost() == null
                || candidate.getRawUserInfo() != null) {
            if (datastoreUrl != null) {
                LOGGER.log(Level.WARNING,
                        "Non-HTTPS NESO URL for {0}; using HTTPS DataStore export instead",
                        name);
                return datastoreUrl;
            }
            throw new IOException("No safe HTTPS download URL for NESO CSV resource '"
                    + name + "' (id=" + id + "): " + rawUrl);
        }
        return candidate;
    }

    /**
     * Checks whether the id string is a uuid.
     *
     * @param id requested id
     * @return result of is uuid
     */
    private static boolean isUuid(String id) {
        try {
            return UUID.fromString(id).toString().equalsIgnoreCase(id);
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    /**
     * Downloads a resource into a working directory.
     *
     * @param resource resource to download
     * @param directory target directory
     * @param index sequence number for the temporary filename
     * @return resource with local file attached
     * @throws IOException on download or filesystem failure
     * @throws InterruptedException if interrupted
     */
    public NesoResource download(
            NesoResource resource, Path directory, int index)
            throws IOException, InterruptedException {
        Objects.requireNonNull(resource, "resource");
        var uri = create(resource.url());
        if (!"https".equalsIgnoreCase(uri.getScheme())) {
            throw new IOException("Refusing non-HTTPS NESO download URL: " + uri);
        }
        LOGGER.log(Level.INFO, "Downloading {0} from NESO", resource.name());
        var target = directory.resolve("resource-%03d.csv".formatted(index));
        var result = transport.download(request(uri), transportOptions, target, true, 0);
        return resource.withFile(result.localFile());
    }

    /**
     * Request.
     *
     * @param uri input uri
     * @return result of request
     */
    private HttpRequest request(URI uri) {
        var builder = newBuilder(uri).timeout(settings.requestTimeout()).GET();
        HttpRequests.applyHeaders(builder, Map.of());
        return builder.build();
    }
}
