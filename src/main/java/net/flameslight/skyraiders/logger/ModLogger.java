package net.flameslight.skyraiders.logger;

import net.flameslight.skyraiders.SkyRaiders;
import net.flameslight.skyraiders.config.CommonConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.text.MessageFormat;

/**
 * The mod's logger: prefixes every line with the mod's name and prints debug lines only when isDebugMod is on.
 */
public class ModLogger {
    private static final Logger LOGGER = LoggerFactory.getLogger(SkyRaiders.MOD_ID);

    /**
     * Logs an info line.
     *
     * @param message the message, with {} placeholders
     * @param args    the placeholder values
     */
    public static void info(String message, Object ... args) {
        LOGGER.info(buildMessageLog(message), args);
    }

    /**
     * Logs a [DEBUG] line at info level, only when isDebugMod is on.
     *
     * @param message the message, with {} placeholders
     * @param args    the placeholder values
     */
    public static void debug(String message, Object ... args) {
        if (CommonConfig.isDebugMod())
            LOGGER.info(buildMessageLog("[DEBUG]: " + message), args);
    }

    /**
     * Logs a warning line.
     *
     * @param message the message, with {} placeholders
     * @param args    the placeholder values
     */
    public static void warn(String message, Object ... args) {
        LOGGER.warn(buildMessageLog(message), args);
    }

    /**
     * Logs an error line.
     *
     * @param message the message, with {} placeholders
     * @param args    the placeholder values
     */
    public static void error(String message, Object ... args) {
        LOGGER.error(buildMessageLog(message), args);
    }

    /**
     * Logs an error line with its exception.
     *
     * @param message the message
     * @param error   the exception
     */
    public static void error(String message, Throwable error) {
        LOGGER.error(buildMessageLog(message), error);
    }

    /**
     * Prefixes a message with the mod's name.
     *
     * @param message the message
     * @return the prefixed message
     */
    private static String buildMessageLog(String message) {
        return MessageFormat.format("{0}: {1}", "Sky Raiders-logger", message);
    }
}
