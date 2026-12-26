package com.flower.exhibition.server;

import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;

@Service
public class TokenPdfService {

    public byte[] generate(String token, String contactEmail) {
        return generateWithContact(token, "Registered email: " + contactEmail);
    }

    // contactLine is printed as it is, e.g. "Registered email: a@b.com" or "Registered WhatsApp: +91 9876543210"
    public byte[] generateWithContact(String token, String contactLine) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4, 50, 50, 80, 50);

        try {
            PdfWriter.getInstance(document, out);
            document.open();

            Paragraph title = new Paragraph("Flower Exhibition",
                    FontFactory.getFont(FontFactory.HELVETICA_BOLD, 26));
            title.setAlignment(Element.ALIGN_CENTER);
            document.add(title);

            Paragraph label = new Paragraph("Your participation token",
                    FontFactory.getFont(FontFactory.HELVETICA, 16));
            label.setAlignment(Element.ALIGN_CENTER);
            label.setSpacingBefore(40);
            document.add(label);

            Paragraph tokenText = new Paragraph(token,
                    FontFactory.getFont(FontFactory.HELVETICA_BOLD, 72));
            tokenText.setAlignment(Element.ALIGN_CENTER);
            tokenText.setSpacingBefore(20);
            document.add(tokenText);

            Paragraph email = new Paragraph(contactLine,
                    FontFactory.getFont(FontFactory.HELVETICA, 12));
            email.setAlignment(Element.ALIGN_CENTER);
            email.setSpacingBefore(40);
            document.add(email);

            Paragraph note = new Paragraph("Please keep this token and show it at the exhibition.",
                    FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE, 11));
            note.setAlignment(Element.ALIGN_CENTER);
            note.setSpacingBefore(10);
            document.add(note);

            document.close();
        } catch (DocumentException e) {
            throw new IllegalStateException("Could not generate PDF", e);
        }
        return out.toByteArray();
    }
}
