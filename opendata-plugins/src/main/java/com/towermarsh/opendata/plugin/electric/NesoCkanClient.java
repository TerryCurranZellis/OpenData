
/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.electric;

import com.towermarsh.opendata.foundation.HttpRequests;
import com.towermarsh.opendata.foundation.ApplicationIdentity;
import com.towermarsh.opendata.parsing.JsonParserService;
import com.towermarsh.opendata.parsing.JsonValue;
import java.io.IOException;
import java.net.URI;
import static java.net.URI.create;
import static java.net.URLEncoder.encode;
import static java.net.http.HttpRequest.newBuilder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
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
 * @version 4.5.1
 */
public final class NesoCkanClient {

    private static final Logger LOG = Logger.getLogger(NesoCkanClient.class.getName());

    private final NesoSettings settings;
    private final JsonParserService jsonParser;
    private final HttpClient http;

    /**
     * Creates a client.
     *
     * @param settings NESO settings
     * @param jsonParser framework JSON service
     */
    public NesoCkanClient(NesoSettings settings, JsonParserService jsonParser) {
        this.settings = Objects.requireNonNull(settings, "settings");
        this.jsonParser = Objects.requireNonNull(jsonParser, "jsonParser");
        this.http = HttpClient.newBuilder()
                .connectTimeout(settings.connectTimeout())
                // Follow HTTPS redirects, but never downgrade HTTPS to HTTP.
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    /**
     * Lists CSV resources in the configured dataset matching the name filter.
     *
     * @param nameFilter resource name filter
     * @return matching resources, without local files
     * @throws IOException on network or catalogue failure
     * @throws InterruptedException if interrupted
     */
    public List<NesoResource> listCsvResources( Predicate<String> nameFilter)
            throws IOException, InterruptedException {
        Objects.requireNonNull(nameFilter, "nameFilter");

        var separator = settings.baseUrl().contains("?") ? "&" : "?";
        var uri = create(settings.baseUrl() + separator + "id="
                + encode(settings.datasetId(), StandardCharsets.UTF_8));
        var response = HttpRequests.send(http, request(uri), BodyHandlers.ofString(), settings.retryPolicy());
        if (response.statusCode() != 200) {
            throw new IOException("NESO catalogue request failed with HTTP %d for %s"
                    .formatted(response.statusCode(), HttpRequests.destination(uri)));
        }
        return parseManifest(response.body(), nameFilter);
    }

    /**
     * Interprets catalogue metadata independently of its HTTP transport.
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
                LOG.log(Level.WARNING,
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
     */
    private URI resolveDownloadUrl( JsonValue resource, String name)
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
                LOG.log(Level.WARNING,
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
            LOG.log(Level.INFO, "Upgraded NESO resource URL to HTTPS: {0}", name);
        }
        if (!"https".equalsIgnoreCase(candidate.getScheme())
                || candidate.getHost() == null
                || candidate.getRawUserInfo() != null) {
            if (datastoreUrl != null) {
                LOG.log(Level.WARNING,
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
     * Checks whether uuid.
     *
     * @param id requested id
     * @return result of is uuid
     */
    private static boolean isUuid( String id) {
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
        LOG.log(Level.INFO, "Downloading {0} from NESO", resource.name());
        var target = directory.resolve("resource-%03d.csv".formatted(index));
        var response = HttpRequests.send(http, request(uri), BodyHandlers.ofInputStream(), settings.retryPolicy());
        var part = target.resolveSibling(target.getFileName() + ".part");
        try (var stream = response.body()) {
            if (!"https".equalsIgnoreCase(response.uri().getScheme())) {
                throw new IOException("NESO redirected download to a non-HTTPS URL: "
                        + response.uri());
            }
            if (response.statusCode() != 200) {
                throw new IOException("NESO download failed with HTTP %d for %s"
                        .formatted(response.statusCode(), HttpRequests.destination(uri)));
            }
            Files.copy(stream, part, StandardCopyOption.REPLACE_EXISTING);
            Files.move(part, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException | RuntimeException exception) {
            try {
                Files.deleteIfExists(part);
            } catch (IOException cleanup) {
                exception.addSuppressed(cleanup);
            }
            throw exception;
        }
        return resource.withFile(target);
    }

    /**
     * Request.
     *
     * @param uri input uri
     * @return result of request
     */
    private HttpRequest request( URI uri) {
        return newBuilder(uri)
                .timeout(settings.requestTimeout())
                .header("User-Agent", ApplicationIdentity.current().userAgent())
                .GET()
                .build();
    }
}
