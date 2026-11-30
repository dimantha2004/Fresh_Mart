package com.freshmart.repository;

import java.io.IOException;
import java.io.UncheckedIOException;

public class StorageException extends UncheckedIOException {

    public StorageException(String message, Throwable cause) {
        super(message, new IOException(cause));
    }
}
