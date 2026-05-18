package com.oscar.database.server;

import com.oscar.database.domain.Inventory;

public interface InventoryService {

    Inventory getByProductPid(String productPid);

    Inventory createOrUpdate(String productPid, int quantity);

    boolean reserveStock(String productPid, int quantity);

    void releaseReservation(String productPid, int quantity);

    void confirmDeduction(String productPid, int quantity);
}
