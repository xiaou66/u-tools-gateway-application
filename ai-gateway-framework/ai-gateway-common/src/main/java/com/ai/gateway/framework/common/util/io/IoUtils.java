package com.ai.gateway.framework.common.util.io;

import java.io.IOException;
import java.io.Writer;

/**
 * @date 2024/2/3
 */
public final class IoUtils {
    public static void close(Writer writer) {
        if (writer != null) {
            try {
                writer.close();
            } catch (IOException ignored) {}
        }
    }
}
