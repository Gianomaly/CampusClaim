package com.campusclaim.manager;

import com.campusclaim.model.LostItem;
import com.campusclaim.model.User;

/** In-memory data manager. Records use fixed-size arrays, with no database or ArrayList. */
public class ItemManager {
    private final LostItem[] items = new LostItem[100];
    private int itemCount = 0;
    private final User[] users = new User[3];

    public ItemManager() {
        users[0]=new User("admin","admin123","Campus Administrator");
        users[1]=new User("staff1","staff123","Maria Santos");
        users[2]=new User("staff2","staff123","Juan Dela Cruz");
        addItem("CC-001","Black Android Phone","Electronics","University Library","2026-11-18","Unclaimed");
        addItem("CC-002","Student ID - Ana Reyes","IDs & Documents","Main Canteen","2026-11-19","Claimed");
        addItem("CC-003","Waterproof Stainless Bottle","Bottles & Food Containers","Science Building, Room 204","2026-11-20","Unclaimed");
        addItem("CC-004","Introduction to Programming Book","Books & School Supplies","Computer Laboratory 1","2026-11-21","Claimed");
        addItem("CC-005","Brown Leather Wallet","Wallets & Bags","Covered Court","2026-11-22","Unclaimed");
        addItem("CC-006","White Wireless Earbuds","Electronics","Registrar's Office","2026-11-24","Unclaimed");
        addItem("CC-007","Green Water Bottle","Bottles & Food Containers","Administration Building","2026-11-25","Claimed");
        addItem("CC-008","Blue Umbrella","Umbrellas & Rain Gear","Campus Gate","2026-11-26","Unclaimed");

        // Fictional claim details make the preloaded demo records look complete.
        updateItem("CC-002","Student ID - Ana Reyes","IDs & Documents","Main Canteen","2026-11-19","Claimed",
            "Ana Reyes","Nov 20, 2026 • 10:35 AM");
        updateItem("CC-004","Introduction to Programming Book","Books & School Supplies","Computer Laboratory 1","2026-11-21","Claimed",
            "Mark Villanueva","Nov 22, 2026 • 02:15 PM");
        updateItem("CC-007","Green Water Bottle","Bottles & Food Containers","Administration Building","2026-11-25","Claimed",
            "Carla Mendoza","Nov 27, 2026 • 09:40 AM");
    }

    public User authenticate(String username,String password) {
        for(int i=0;i<users.length;i++) if(users[i]!=null&&users[i].validateLogin(username,password)) return users[i];
        return null;
    }
    public boolean addItem(String id,String name,String category,String location,String date,String status) {
        if(itemCount>=items.length||itemExists(id)) return false;
        items[itemCount++]=new LostItem(id,name,category,location,date,status);
        return true;
    }
    public LostItem[] getAllItems() {
        LostItem[] active=new LostItem[itemCount];
        for(int i=0;i<itemCount;i++) active[i]=items[i];
        return active;
    }
    public LostItem[] searchItems(String keyword,String categoryFilter) {
        String search=keyword==null?"":keyword.trim().toLowerCase();
        boolean all=categoryFilter==null||categoryFilter.equals("All Categories");
        int matches=0;
        for(int i=0;i<itemCount;i++) if(matches(items[i],search,categoryFilter,all)) matches++;
        LostItem[] results=new LostItem[matches]; int index=0;
        for(int i=0;i<itemCount;i++) if(matches(items[i],search,categoryFilter,all)) results[index++]=items[i];
        return results;
    }
    private boolean matches(LostItem item,String keyword,String category,boolean all) {
        boolean text=keyword.isEmpty()||item.getItemId().toLowerCase().contains(keyword)
            ||item.getItemName().toLowerCase().contains(keyword)||item.getCategory().toLowerCase().contains(keyword)
            ||item.getLocationFound().toLowerCase().contains(keyword)||item.getDateFound().toLowerCase().contains(keyword)
            ||item.getStatus().toLowerCase().contains(keyword)||item.getClaimedBy().toLowerCase().contains(keyword);
        return text&&(all||item.getCategory().equals(category));
    }
    public boolean updateItem(String id,String name,String category,String location,String date,String status) {
        return updateItem(id,name,category,location,date,status,null,null);
    }
    public boolean updateItem(String id,String name,String category,String location,String date,String status,
                              String claimedBy,String claimedAt) {
        int index=findItemIndex(id); if(index==-1)return false;
        LostItem item=items[index];
        item.setItemName(name); item.setCategory(category); item.setLocationFound(location);
        item.setDateFound(date); item.setStatus(status);
        if("Claimed".equalsIgnoreCase(status)) {
            if(claimedBy!=null&&!claimedBy.isBlank()) item.setClaimedBy(claimedBy);
            if(claimedAt!=null&&!claimedAt.isBlank()) item.setClaimedAt(claimedAt);
        } else {
            item.setClaimedBy(""); item.setClaimedAt("");
        }
        return true;
    }
    public boolean recordClaim(String id,String claimant,String timestamp) {
        int index=findItemIndex(id);
        if(index==-1||claimant==null||claimant.isBlank()||items[index].getStatus().equalsIgnoreCase("Claimed")) return false;
        items[index].setStatus("Claimed");
        items[index].setClaimedBy(claimant.trim());
        items[index].setClaimedAt(timestamp);
        return true;
    }
    public boolean deleteItem(String id) {
        int index=findItemIndex(id); if(index==-1)return false;
        for(int i=index;i<itemCount-1;i++) items[i]=items[i+1];
        items[--itemCount]=null; return true;
    }
    /** Returns the first available sequential ID for a new report. */
    public String getNextItemId() {
        for(int number=1;number<=999;number++) {
            String candidate=String.format("CC-%03d",number);
            if(!itemExists(candidate)) return candidate;
        }
        return "";
    }
    public boolean itemExists(String id){return findItemIndex(id)!=-1;}
    private int findItemIndex(String id) {
        if(id==null)return -1;
        for(int i=0;i<itemCount;i++) if(items[i].getItemId().equalsIgnoreCase(id.trim())) return i;
        return -1;
    }
    public int countByStatus(String status) {
        int count=0; for(int i=0;i<itemCount;i++) if(items[i].getStatus().equalsIgnoreCase(status))count++; return count;
    }
    public int countByCategory(String category) {
        int count=0; for(int i=0;i<itemCount;i++) if(items[i].getCategory().equals(category))count++; return count;
    }
    public int getItemCount(){return itemCount;}
}