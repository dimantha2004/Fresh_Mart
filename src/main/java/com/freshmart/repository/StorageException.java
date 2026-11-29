package com.freshmart.repository;

import java.io.IOException;
import java.io.UncheckedIOException;

/** Data could not be loaded or saved. The user interface shows its message in a dialog. */
public class StorageException extends UncheckedIOException {

    public StorageException(String message, Throwable cause) {
        super(message, new IOException(cause));
    }
}
