package com.joshsoftware.templateDrivenDocumentService.controller.admin;

import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

// Binary responses of the admin API (preview PDFs, export zips), with the same safe headers as the download API.
final class AdminResponses {

    private static final String NO_SNIFF = "nosniff";
    private static final String X_CONTENT_TYPE_OPTIONS = "X-Content-Type-Options";

    private AdminResponses() {
    }

    static ResponseEntity<byte[]> pdf(byte[] pdf, String fileName) {
        return binary(pdf, MediaType.APPLICATION_PDF, ContentDisposition.inline().filename(fileName).build());
    }

    static ResponseEntity<byte[]> zip(byte[] zip, String fileName) {
        return binary(zip, MediaType.parseMediaType("application/zip"),
                ContentDisposition.attachment().filename(fileName).build());
    }

    private static ResponseEntity<byte[]> binary(byte[] body, MediaType type, ContentDisposition disposition) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(type);
        headers.setContentLength(body.length);
        headers.setContentDisposition(disposition);
        headers.setCacheControl(CacheControl.noStore());
        headers.set(X_CONTENT_TYPE_OPTIONS, NO_SNIFF);
        return ResponseEntity.ok().headers(headers).body(body);
    }
}
