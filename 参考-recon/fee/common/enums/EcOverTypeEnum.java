package org.bsq.tms.fee.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * @author: William
 * @description:
 * @date: 2025/10/29
 */
@Getter
@AllArgsConstructor
public enum EcOverTypeEnum {

    /**
     * 包裹实重
     */
    WEIGHT("weight", "10"),

    /**
     * 重量(SKU)
     */
    WEIGHT_SKU("weightSku", "14"),

    /**
     * 体积（长x宽x高）
     */
    VOLUME("volume", "20"),

    /**
     * 最长边（长）
     */
    LENGTH("length", "30"),

    /**
     * 第二长边（宽）
     */
    WIDTH("width", "40"),

    /**
     * 围长（长+2x（宽+高））
     */
    GIRTH("girth", "50"),

    /**
     * 三边之和
     */
    THREE_SIDES("edgeSum", "15"),

    /**
     * PCS(总数量)
     */
    PCS_QUANTITY("pcsCount", "16"),


    /**
     * 包裹计费重（件）
     */
    CHARGE_WEIGHT("chargeWeight", "70"),

    /**
     * 最短边（高）
     */
    HEIGHT("height", "80");

    private final String type;
    private final String code;
}
