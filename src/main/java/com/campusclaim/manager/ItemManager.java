package com.campusclaim.manager;

import com.campusclaim.model.LostItem;
import com.campusclaim.model.User;

/**
 * In-memory data manager. All records are stored in fixed-size arrays;
 * no database, collections, or external data files are used.
 */
public class ItemManager {
    private LostItem[] items = new LostItem[100];
    private int itemCount = 0;
    private User[] users = new User[3];

    public ItemManager() {
        users[0] = new User("admin", "admin123", "Campus Administrator");
        users[1] = new User("staff1", "staff123", "Maria Santos");
        users[2] = new User("staff2", "staff123", "Juan Dela Cruz");

        // Eight sample reports make the dashboard useful immediately.
        addItem("CC-001", "Black Android Phone", "Electronics", "University Library", "2026-11-18", "Unclaimed");
        addItem("CC-002", "Student ID - Ana Reyes", "IDs & Documents", "Main Canteen", "2026-11-19", "Claimed");
        addItem("CC-003", "Waterproof Stainless Bottle", "Bottles & Food Containers", "Science Building, Room 204", "2026-11-20", "Unclaimed");
        addItem("CC-004", "Introduction to Programming Book", "Books & School Supplies", "Computer Laboratory 1", "2026-11-21", "Claimed");
        addItem("CC-005", "Brown Leather Wallet", "Wallets & Bags", "Covered Court", "2026-11-22", "Unclaimed");
        addItem("CC-006", "White Wireless Earbuds", "Electronics", "Registrar's Office", "2026-11-24", "Unclaimed");
        addItem("CC-007", "Green Water Bottle", "Bottles & Food Containers", "Administration Building", "2026-11-25", "Claimed");
        addItem("CC-008", "Blue Umbrella", "Umbrellas & Rain Gear", "Campus Gate", "2026-11-26", "Unclaimed");
    }

    public User authenticate(String username, String password) {
        for (int i = 0; i < users.length; i++) {
            if (users[i] != null && users[i].validateLogin(username, password)) {
                return users[i];
            }
        }
        return null;
    }

    public boolean addItem(String id, String name, String category,
                           String location, String date, String status) {
        if (itemCount >= items.length || itemExists(id)) {
            return false;
        }
        items[itemCount] = new LostItem(id, name, category, location, date, status);
        itemCount++;
        return true;
    }

    /** Returns a compact array containing only active records. */
    public LostItem[] getAllItems() {
        LostItem[] activeItems = new LostItem[itemCount];
        for (int i = 0; i < itemCount; i++) {
            activeItems[i] = items[i];
        }
        return activeItems;
    }

    public LostItem[] searchItems(String keyword, String categoryFilter) {
        String search = keyword == null ? "" : keyword.trim().toLowerCase();
        boolean allCategories = categoryFilter == null || categoryFilter.equals("All Categories");
        int matches = 0;

        for (int i = 0; i < itemCount; i++) {
            if (matches(items[i], search, categoryFilter, allCategories)) matches++;
        }

        LostItem[] results = new LostItem[matches];
        int resultIndex = 0;
        for (int i = 0; i < itemCount; i++) {
            if (matches(items[i], search, categoryFilter, allCategories)) {
                results[resultIndex++] = items[i];
            }
        }
        return results;
    }

    private boolean matches(LostItem item, String keyword, String category, boolean allCategories) {
        boolean textMatch = keyword.isEmpty()
                || item.getItemId().toLowerCase().contains(keyword)
                || item.getItemName().toLowerCase().contains(keyword)
                || item.getCategory().toLowerCase().contains(keyword)
                || item.getLocationFound().toLowerCase().contains(keyword)
                || item.getDateFound().toLowerCase().contains(keyword)
                || item.getStatus().toLowerCase().contains(keyword);
        boolean categoryMatch = allCategories || item.getCategory().equals(category);
        return textMatch && categoryMatch;
    }

    public boolean updateItem(String itemId, String name, String category,
                              String location, String date, String status) {
        int index = findItemIndex(itemId);
        if (index == -1) return false;

        items[index].setItemName(name);
        items[index].setCategory(category);
        items[index].setLocationFound(location);
        items[index].setDateFound(date);
        items[index].setStatus(status);
        return true;
    }

    public boolean deleteItem(String itemId) {
        int index = findItemIndex(itemId);
        if (index == -1) return false;

        for (int j = index; j < itemCount - 1; j++) {
            items[j] = items[j + 1];
        }
        itemCount--;
        items[itemCount] = null;
        return true;
    }

    public boolean itemExists(String itemId) {
        return findItemIndex(itemId) != -1;
    }

    private int findItemIndex(String itemId) {
        if (itemId == null) return -1;
        for (int i = 0; i < itemCount; i++) {
            if (items[i].getItemId().equalsIgnoreCase(itemId.trim())) return i;
        }
        return -1;
    }

    public int countByStatus(String status) {
        int count = 0;
        for (int i = 0; i < itemCount; i++) {
            if (items[i].getStatus().equalsIgnoreCase(status)) count++;
        }
        return count;
    }

    public int countByCategory(String category) {
        int count = 0;
        for (int i = 0; i < itemCount; i++) {
            if (items[i].getCategory().equals(category)) count++;
        }
        return count;
    }

    public int getItemCount() { return itemCount; }
}