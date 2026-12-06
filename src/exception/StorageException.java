package exception;

// Kegagalan membaca atau menulis berkas penyimpanan (dibedakan dari pelanggaran aturan bisnis)
public class StorageException extends Exception {
    public StorageException(String message) { super(message); }

    public StorageException(String message, Throwable cause) { super(message, cause); }
}
