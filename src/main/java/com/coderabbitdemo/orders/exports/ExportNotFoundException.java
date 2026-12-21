package com.coderabbitdemo.orders.exports;

/** Thrown when a requested export file does not exist. */
public class ExportNotFoundException extends RuntimeException {

    public ExportNotFoundException(String fileName) {
        super("No export found named " + fileName);
    }
}
