package com.citucss.jbphoto.Service;

public class ReferenceCodeUtil {
    // ReferenceCodeUtil.format("BK", 12) -> "BK-0012"
    public static String format(String prefix, int id) {
        return String.format("%s-%04d", prefix, id);
    }

    // Temporary unique value used until the real ID exists
    public static String temp() {
        return "TMP-" + java.util.UUID.randomUUID().toString().substring(0, 12);
    }
}