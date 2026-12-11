package com.campusclaim.model;

/** Represents one item report and its claim handover details. */
public class LostItem {
    private String itemId;
    private String itemName;
    private String category;
    private String locationFound;
    private String dateFound;
    private String status;
    private String claimedBy;
    private String claimedAt;

    public LostItem(String itemId, String itemName, String category,
                    String locationFound, String dateFound, String status) {
        this.itemId=itemId; this.itemName=itemName; this.category=category;
        this.locationFound=locationFound; this.dateFound=dateFound; this.status=status;
        this.claimedBy=""; this.claimedAt="";
    }
    public String getItemId(){return itemId;}
    public void setItemId(String value){itemId=value;}
    public String getItemName(){return itemName;}
    public void setItemName(String value){itemName=value;}
    public String getCategory(){return category;}
    public void setCategory(String value){category=value;}
    public String getLocationFound(){return locationFound;}
    public void setLocationFound(String value){locationFound=value;}
    public String getDateFound(){return dateFound;}
    public void setDateFound(String value){dateFound=value;}
    public String getStatus(){return status;}
    public void setStatus(String value){status=value;}
    public String getClaimedBy(){return claimedBy==null?"":claimedBy;}
    public void setClaimedBy(String value){claimedBy=value==null?"":value;}
    public String getClaimedAt(){return claimedAt==null?"":claimedAt;}
    public void setClaimedAt(String value){claimedAt=value==null?"":value;}
}