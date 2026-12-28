package me.machihatten.terrain.update;

import java.util.Optional;

/** Main-thread session state. Reconnecting never resets the automatic check or notification budget. */
public final class UpdateCheckSession {
    public enum Status { IDLE, CHECKING, CURRENT, AVAILABLE, FAILED }
    private Status status = Status.IDLE;
    private UpdateCatalog.Release release;
    private boolean automaticStarted, notified;
    public Status status() { return status; }
    public UpdateCatalog.Release release() { return release; }
    public boolean beginAutomatic(boolean enabled) {
        if (!enabled || automaticStarted) return false;
        automaticStarted = true;
        return begin();
    }
    public boolean begin() {
        if (status == Status.CHECKING) return false;
        status = Status.CHECKING;
        release = null;
        return true;
    }
    public void complete(Optional<UpdateCatalog.Release> result) {
        release = result.orElse(null);
        status = release == null ? Status.CURRENT : Status.AVAILABLE;
    }
    public void fail() { release = null; status = Status.FAILED; }
    public boolean claimNotification(boolean enabled, boolean inWorld) {
        if (!enabled || !inWorld || notified || status != Status.AVAILABLE) return false;
        notified = true;
        return true;
    }
}
