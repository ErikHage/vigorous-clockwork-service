package com.tfr.vigilant.model.message;

import java.time.Instant;

public record Message(String messageId,
                      MessageType messageType,
                      String content,
                      Instant receivedAt) {
}
