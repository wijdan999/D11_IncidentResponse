package gui;

import exception.BusinessRuleException;

// Yang boleh dilakukan layar terhadap kerangka aplikasi: pindah layar dan menampilkan pesan
public interface Navigator {
    void navigate(String screen);

    void status(String message, boolean error);

    // Pelanggaran aturan bisnis tampil sebagai dialog (+ status bar); kesalahan isian cukup di status bar
    void reportError(BusinessRuleException e, String dialogTitle);

    String backScreen();
}
