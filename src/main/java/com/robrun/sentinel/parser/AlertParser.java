
package com.robrun.sentinel.parser;

import com.robrun.sentinel.domain.GameAlert;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class AlertParser {

    private static final Pattern ALERT_PATTERN = Pattern.compile(
            "(?iu)(\\d{1,2}:\\d{2})\\s+.*?base\\s+de\\s+(.+?)\\s+en\\s+(.+?)\\s+#\\s*(\\d{2})\\s+está\\s+siendo\\s+vulnerada"
    );

    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("H:mm");

    public Optional<GameAlert> parse(String message) {

        if (message == null || message.isBlank()) {
            return Optional.empty();
        }

        Matcher matcher = ALERT_PATTERN.matcher(message.trim());

        if (!matcher.find()) {
            return Optional.empty();
        }

        try {

            LocalTime time = LocalTime.parse(
                    matcher.group(1),
                    TIME_FORMAT
            );

            String userName = matcher.group(2).trim();
            String location = matcher.group(3).trim();

            int baseId = Integer.parseInt(matcher.group(4));

            return Optional.of(
                    new GameAlert(
                            time,
                            userName,
                            location,
                            baseId,
                            message.trim()
                    )
            );

        } catch (DateTimeParseException | NumberFormatException exception) {

            return Optional.empty();
        }
    }
}
