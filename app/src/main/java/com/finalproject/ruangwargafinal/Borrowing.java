package com.finalproject.ruangwargafinal;

public class Borrowing implements java.io.Serializable {
    public String id, assetId, assetName, userId, userEmail, duration, purpose, note, status;
    public java.util.Date createdAt;
    public java.util.Date returnedAt;

    public Borrowing() {}
}
