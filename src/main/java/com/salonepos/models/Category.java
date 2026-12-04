package com.salonepos.models;

/** Product category used to group catalogue items and dashboard inventory analytics. */
public record Category(String id, String name, String description) {
    public Category {
        id = id == null ? "" : id;
        name = name == null ? "" : name;
        description = description == null ? "" : description;
    }

    public static Category uncategorised() {
        return new Category("", "Uncategorised", "");
    }

    @Override public String toString() { return name; }
}
