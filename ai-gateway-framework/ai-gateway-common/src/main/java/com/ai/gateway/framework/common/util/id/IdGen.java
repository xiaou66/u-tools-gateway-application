package com.ai.gateway.framework.common.util.id;

import com.github.yitter.contract.IdGeneratorOptions;
import com.github.yitter.idgen.YitIdHelper;

public class IdGen {


    private static final String[] WORDS = {"2", "s", "t", "u", "v", "w", "x", "y", "z",
            "G", "H", "I","0", "1", "3","a", "b", "c", "d", "e", "f", "4", "5", "6", "7", "8", "9", "J", "K","g",
            "h", "i", "j", "k", "l", "m", "n", "o", "p","A", "B", "C", "D", "E", "F", "q",
            "r", "L", "M", "N", "O", "P", "Q", "R", "S", "T", "U", "V", "W", "X", "Y", "Z"};

    static {
        //region 雪花算法
        IdGeneratorOptions snowflake = new IdGeneratorOptions((short) 6);
        YitIdHelper.setIdGenerator(snowflake);
        //endregion
    }

    public static long snowflake() {
        return YitIdHelper.nextId();
    }
    public static String snowflakeStr() {
        return String.valueOf(YitIdHelper.nextId());
    }



    /**
     * 生成短id
     */
    public static String shortId() {
        return shortId(YitIdHelper.nextId());
    }

    /**
     * 将一个长数字转换为短字符串 id
     * @param id
     * @return
     */
    public static String shortId(long id) {
        StringBuilder shortId = new StringBuilder();
        long temp = id;
        while (temp > 0) {
            int wei = (int) (temp % 100);
            temp /= 100;
            if (wei > WORDS.length - 1) {
                int remain = wei % (WORDS.length - 1);
                wei -= remain;
                temp += remain;
            }
            shortId.append(WORDS[wei]);
        }
        return shortId.toString();
    }
}
