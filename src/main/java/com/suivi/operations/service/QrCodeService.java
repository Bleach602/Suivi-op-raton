package com.suivi.operations.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.util.Base64;
import java.util.Map;

@Service
public class QrCodeService {

    public String genererDataUri(String contenu) {
        try {
            BitMatrix matrice = new MultiFormatWriter().encode(
                    contenu,
                    BarcodeFormat.QR_CODE,
                    280,
                    280,
                    Map.of(EncodeHintType.MARGIN, 1)
            );

            ByteArrayOutputStream sortie = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matrice, "PNG", sortie);

            return "data:image/png;base64," + Base64.getEncoder().encodeToString(sortie.toByteArray());
        } catch (Exception exception) {
            throw new IllegalStateException("La génération du QR Code a échoué.", exception);
        }
    }
}
