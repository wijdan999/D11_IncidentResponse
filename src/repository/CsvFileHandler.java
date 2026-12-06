package repository;

import exception.StorageException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

// Baca/tulis CSV sederhana: kolom yang berisi koma, tanda kutip, atau baris baru dibungkus tanda kutip
final class CsvFileHandler {
    private CsvFileHandler() { }

    // Ditulis ke berkas sementara lalu dipindahkan, supaya berkas lama tidak rusak jika proses terhenti di tengah
    static void write(Path file, List<String[]> rows) throws StorageException {
        StringBuilder sb = new StringBuilder();
        for (String[] row : rows) {
            for (int i = 0; i < row.length; i++) {
                if (i > 0) sb.append(',');
                sb.append(escape(row[i]));
            }
            sb.append('\n');
        }
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(tmp, sb.toString(), StandardCharsets.UTF_8);
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new StorageException("Gagal menulis berkas " + file.getFileName() + ": " + e.getMessage(), e);
        }
    }

    static List<String[]> read(Path file) throws StorageException {
        String text;
        try {
            text = Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new StorageException("Gagal membaca berkas " + file.getFileName() + ": " + e.getMessage(), e);
        }
        List<String[]> rows = new ArrayList<>();
        List<String> row = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (quoted) {
                if (c == '"') {
                    if (i + 1 < text.length() && text.charAt(i + 1) == '"') { field.append('"'); i++; }
                    else quoted = false;
                } else {
                    field.append(c);
                }
            } else if (c == '"') {
                quoted = true;
            } else if (c == ',') {
                row.add(field.toString());
                field.setLength(0);
            } else if (c == '\n' || c == '\r') {
                if (c == '\r' && i + 1 < text.length() && text.charAt(i + 1) == '\n') i++;
                if (!row.isEmpty() || field.length() > 0) {
                    row.add(field.toString());
                    rows.add(row.toArray(new String[0]));
                    row = new ArrayList<>();
                    field.setLength(0);
                }
            } else {
                field.append(c);
            }
        }
        if (quoted) throw new StorageException("Berkas " + file.getFileName() + " rusak: tanda kutip tidak tertutup");
        if (!row.isEmpty() || field.length() > 0) {
            row.add(field.toString());
            rows.add(row.toArray(new String[0]));
        }
        return rows;
    }

    private static String escape(String value) {
        String v = value == null ? "" : value;
        if (v.contains(",") || v.contains("\"") || v.contains("\n") || v.contains("\r")) {
            return "\"" + v.replace("\"", "\"\"") + "\"";
        }
        return v;
    }
}
