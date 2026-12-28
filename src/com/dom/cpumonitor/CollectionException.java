package com.dom.cpumonitor;

import java.io.IOException;

/** A host that was reached but isn't giving figures, with a reason that can be shown as it is. */
final class CollectionException extends IOException {
    private final boolean permanent;
    CollectionException(String message,boolean permanent) { super(message); this.permanent=permanent; }
    /** Whether trying again would only end the same way. */
    boolean permanent() { return permanent; }
}
