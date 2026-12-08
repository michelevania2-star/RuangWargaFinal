package com.finalproject.ruangwargafinal;

public class Asset implements java.io.Serializable {
    public String id, name, category, description, status;

    public Asset() {} // wajib untuk Firestore

    public Asset(String id, String name, String category, String description, String status) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.description = description;
        this.status = status;
    }
}
