package com.flower.exhibition;

import com.flower.exhibition.server.TokenPdfService;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

class TokenPdfServiceTest {

    @Test
    void writeSamplePdf() throws Exception {
        byte[] pdf = new TokenPdfService().generate("0003", "test@example.com");
        Files.write(Path.of("sample-token.pdf"), pdf);
        System.out.println("PDF size = " + pdf.length + " bytes");
    }
}
