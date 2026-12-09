package com.example.facilities.workorder;

public class WorkOrderStoreFullException extends RuntimeException {

    public WorkOrderStoreFullException(int maxWorkOrders) {
        super("The work-order store is full (" + maxWorkOrders
                + " work orders); no new work orders can be created");
    }
}
