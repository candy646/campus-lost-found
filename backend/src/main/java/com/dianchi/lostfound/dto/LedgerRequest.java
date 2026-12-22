package com.dianchi.lostfound.dto;

/** 失物台账登记：入库编号、存放位置、出库去向 */
public record LedgerRequest(String ledgerNo, String storagePlace, String outboundNote) {
}
