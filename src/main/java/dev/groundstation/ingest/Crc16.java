package dev.groundstation.ingest;

/** CRC-16-CCITT (poly 0x1021, init 0xFFFF), matching firmware/src/crc16.c. */
public final class Crc16 {

    private Crc16() {
    }

    /** CRC over the LEN byte followed by the body, as the frame defines it. */
    public static int ccitt(int lenByte, byte[] body) {
        int crc = update(0xFFFF, lenByte);
        for (byte b : body) crc = update(crc, b & 0xFF);
        return crc;
    }

    private static int update(int crc, int b) {
        crc ^= b << 8;
        for (int i = 0; i < 8; i++) crc = (crc & 0x8000) != 0 ? (crc << 1) ^ 0x1021 : crc << 1;
        return crc & 0xFFFF;
    }
}
