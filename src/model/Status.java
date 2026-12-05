package model;

public enum Status {
    REPORTED, TRIAGED, ASSIGNED, IN_PROGRESS, RESOLVED, CLOSED;

    /** Status berikutnya sesuai urutan, atau null jika sudah di ujung. */
    public Status next() {
        Status[] all = values();
        return ordinal() + 1 < all.length ? all[ordinal() + 1] : null;
    }
}