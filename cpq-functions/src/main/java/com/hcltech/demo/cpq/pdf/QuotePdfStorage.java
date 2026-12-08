package com.hcltech.demo.cpq.pdf;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hp.ov.activator.mwfm.component.WFContext;
import com.hp.ov.activator.mwfm.component.WFException;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

public final class QuotePdfStorage {
    private static final URI UPLOAD_URL = URI.create("http://wiremock-pdf:8080/api/pdf");
    private static final String PUBLIC_BASE_ENV = "CPQ_PDF_PUBLIC_BASE_URL";
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
    private static final ObjectMapper JSON = new ObjectMapper();

    private QuotePdfStorage() {
    }

    public static Map<String, String> upload(WFContext context, String inputVariable, Boolean skipActivation) throws WFException {
        if (Boolean.TRUE.equals(skipActivation)) {
            return new HashMap<>();
        }
        // InvokeMethod includes its arguments in errors. Pass the variable name and read the payload here.
        String base64 = (String) context.getAttributeAndValidate(inputVariable, String.class);
        if (base64 == null || base64.isEmpty()) {
            throw new WFException("The workflow did not generate a Quote PDF");
        }
        String publicBase = System.getenv().getOrDefault(PUBLIC_BASE_ENV, "http://localhost:15020");
        try {
            return upload(UPLOAD_URL, downloadRoot(publicBase), context.getJobId(), base64);
        } catch (InterruptedException failure) {
            Thread.currentThread().interrupt();
            throw new WFException("Interrupted while saving the Quote PDF", failure);
        } catch (IOException | IllegalArgumentException failure) {
            throw new WFException("Cannot save the Quote PDF: " + failure.getMessage(), failure);
        }
    }

    static Map<String, String> upload(URI target, URI downloadRoot, long jobId, String base64)
        throws IOException, InterruptedException {
        String filename = "quote-" + jobId + ".pdf";
        var request = HttpRequest.newBuilder(target)
            .timeout(Duration.ofSeconds(10))
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofByteArray(JSON.writeValueAsBytes(Map.of("filename", filename, "base64", base64))))
            .build();
        var response = HTTP.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IOException("PDF storage returned HTTP " + response.statusCode());
        }
        JsonNode result;
        try {
            result = JSON.readTree(response.body());
        } catch (IOException failure) {
            throw new IOException("PDF storage returned invalid JSON");
        }
        if (result == null || !"saved".equals(result.path("status").asText())
            || !filename.equals(result.path("filename").asText())) {
            throw new IOException("PDF storage did not confirm the expected filename");
        }
        // SD consumes the entries in uploaded_data.
        return new HashMap<>(Map.of("pdffilename", filename, "pdfurl", downloadRoot.resolve(filename).toString()));
    }

    static URI downloadRoot(String base) {
        URI uri = URI.create(base);
        if (!("http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme()))
            || uri.getHost() == null || uri.getUserInfo() != null || uri.getQuery() != null || uri.getFragment() != null) {
            throw new IllegalArgumentException(PUBLIC_BASE_ENV + " must be an absolute HTTP(S) base URL");
        }
        return URI.create(base.replaceAll("/+$", "") + "/api/pdf/");
    }
}
