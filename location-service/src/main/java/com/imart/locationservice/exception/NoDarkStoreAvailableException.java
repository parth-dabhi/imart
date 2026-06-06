package com.imart.locationservice.exception;

public class NoDarkStoreAvailableException extends RuntimeException {
    public NoDarkStoreAvailableException(double lat, double lng) {
        super("No serviceable dark store found near location: [" + lat + ", " + lng + "]");
    }
}
