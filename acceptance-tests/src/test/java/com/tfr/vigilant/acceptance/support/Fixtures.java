package com.tfr.vigilant.acceptance.support;

import java.util.HexFormat;
import java.util.concurrent.ThreadLocalRandom;

/** Payload builders. Generated values carry the prefix and a random suffix, so residue is findable. */
public final class Fixtures {

    public static final String FIXTURE_PREFIX = "acc";

    private Fixtures() {
    }

    /** Three random bytes as hex, e.g. {@code 3f9a1c}. */
    public static String uniqueSuffix() {
        byte[] bytes = new byte[3];
        ThreadLocalRandom.current().nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }

    /** A message of the given type, with generated content. */
    public static NewMessage aMessage(String alias, String type) {
        return new NewMessage(type, FIXTURE_PREFIX + "-" + alias + "-" + uniqueSuffix());
    }

    /** The request body of {@code POST /messages/enqueue}. A {@code null} field is still sent. */
    public record NewMessage(String type, String content) {
        public NewMessage withContent(String newContent) {
            return new NewMessage(type, newContent);
        }

        public NewMessage withType(String newType) {
            return new NewMessage(newType, content);
        }
    }
}
