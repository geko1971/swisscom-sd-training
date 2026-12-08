package com.hcltech.demo.pdf;

import com.github.tomakehurst.wiremock.common.Json;
import com.github.tomakehurst.wiremock.extension.ResponseTransformerV2;
import com.github.tomakehurst.wiremock.http.HttpHeader;
import com.github.tomakehurst.wiremock.http.HttpHeaders;
import com.github.tomakehurst.wiremock.http.Request;
import com.github.tomakehurst.wiremock.http.Response;
import com.github.tomakehurst.wiremock.stubbing.ServeEvent;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Base64;
import java.util.Map;

public class PdfStorageTransformer implements ResponseTransformerV2 {

    private static final Path STORAGE_DIR = Paths.get("/home/wiremock/__files");

    @Override
    public Response transform(Response response, ServeEvent serveEvent) {
        Request request = serveEvent.getRequest();
        String method = request.getMethod().getName();
        String url = request.getUrl();

        try {
            if ("POST".equalsIgnoreCase(method) && url.startsWith("/api/pdf")) {
                PdfUpload upload = Json.read(request.getBodyAsString(), PdfUpload.class);
                String rawFilename = upload.filename() == null ? "documento.pdf" : upload.filename();
                String base64 = upload.base64() == null ? "" : upload.base64();

                String safeFilename = Paths.get(rawFilename).getFileName().toString();
                if (!safeFilename.endsWith(".pdf")) {
                    safeFilename += ".pdf";
                }

                if (base64.contains(",")) {
                    base64 = base64.substring(base64.indexOf(",") + 1);
                }

                byte[] pdfBytes = Base64.getDecoder().decode(base64.trim());
                Files.createDirectories(STORAGE_DIR);
                Path pending = Files.createTempFile(STORAGE_DIR, "pdf-", ".tmp");
                try {
                    Files.write(pending, pdfBytes);
                    Files.move(pending, STORAGE_DIR.resolve(safeFilename), StandardCopyOption.ATOMIC_MOVE,
                            StandardCopyOption.REPLACE_EXISTING);
                } finally {
                    Files.deleteIfExists(pending);
                }

                return Response.Builder.like(response)
                        .but()
                        .status(200)
                        .headers(new HttpHeaders(new HttpHeader("Content-Type", "application/json")))
                        .body(Json.write(Map.of("status", "saved", "filename", safeFilename)))
                        .build();
            }

            if ("GET".equalsIgnoreCase(method) && url.startsWith("/api/pdf/")) {
                String rawFilename = url.substring("/api/pdf/".length());
                String safeFilename = Paths.get(rawFilename).getFileName().toString();
                Path filePath = STORAGE_DIR.resolve(safeFilename);

                if (!Files.exists(filePath)) {
                    return Response.Builder.like(response)
                            .but()
                            .status(404)
                            .body("PDF not found: " + safeFilename)
                            .build();
                }

                byte[] pdfBytes = Files.readAllBytes(filePath);
                return Response.Builder.like(response)
                        .but()
                        .status(200)
                        .headers(new HttpHeaders(
                                new HttpHeader("Content-Type", "application/pdf"),
                                new HttpHeader("Content-Disposition", "attachment; filename=\"" + safeFilename + "\"")
                        ))
                        .body(pdfBytes)
                        .build();
            }

        } catch (Exception e) {
            return Response.Builder.like(response)
                    .but()
                    .status(500)
                    .body("Error handling PDF: " + e.getMessage())
                    .build();
        }

        return response;
    }

    @Override
    public String getName() {
        return "pdf-storage-transformer";
    }

    @Override
    public boolean applyGlobally() {
        return false;
    }

    private record PdfUpload(String filename, String base64) {
    }
}
