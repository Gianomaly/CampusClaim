package com.campusclaim.model;

/** Represents one item reported to the campus Lost & Found office. */
public class LostItem {
    private String itemId;
    private String itemName;
    private String category;
    private String locationFound;
    private String dateFound;
    private String status;

    public LostItem(String itemId, String itemName, String category,
                    String locationFound, String dateFound, String status) {
        this.itemId = itemId;
        this.itemName = itemName;
        this.category = category;
        this.locationFound = locationFound;
        this.dateFound = dateFound;
        this.status = status;
    }

    public String getItemId() { return itemId; }
    public void setItemId(String itemId) { this.itemId = itemId; }

    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getLocationFound() { return locationFound; }
    public void setLocationFound(String locationFound) { this.locationFound = locationFound; }

    public String getDateFound() { return dateFound; }
    public void setDateFound(String dateFound) { this.dateFound = dateFound; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}