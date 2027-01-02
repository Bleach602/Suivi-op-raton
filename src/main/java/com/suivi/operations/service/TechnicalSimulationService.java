package com.suivi.operations.service;

import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;

@Service
public class TechnicalSimulationService {

    private static final DateTimeFormatter REFERENCE_DATE =
            DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final SecureRandom random = new SecureRandom();

    public TechnicalSimulationMetadata generate() {
        String timestamp = LocalDateTime.now().format(REFERENCE_DATE);
        String suffix = randomDigits(6);
        String token = HexFormat.of().withUpperCase().formatHex(randomBytes(6));

        return new TechnicalSimulationMetadata(
                "SIMULATED ACK — NO SWIFT NETWORK CONTACT",
                "SIM-MIR-" + timestamp + "-" + suffix,
                "SIM-CHK-" + token,
                "SIMULATED — NO PKI/MAC SIGNATURE"
        );
    }

    private String randomDigits(int length) {
        StringBuilder value = new StringBuilder(length);
        for (int index = 0; index < length; index++) {
            value.append(random.nextInt(10));
        }
        return value.toString();
    }

    private byte[] randomBytes(int length) {
        byte[] bytes = new byte[length];
        random.nextBytes(bytes);
        return bytes;
    }

    public record TechnicalSimulationMetadata(
            String networkStatus,
            String messageReference,
            String checkToken,
            String signatureStatus
    ) {
    }
}
