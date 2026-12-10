package com.tfr.vigilant.queue;

import com.tfr.vigilant.model.message.Message;
import com.tfr.vigilant.model.message.MessagePriority;
import com.tfr.vigilant.model.message.MessageStatus;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * The high and low priority queues, and the status of each message. A message is {@code QUEUED}
 * from {@link #add} until the consumer marks it {@code PROCESSED} or {@code FAILED}; a finished
 * status is kept for the retention period, then {@link #evictExpiredStatuses} forgets it.
 */
public class MessageQueue {

    private static final Duration DEFAULT_RETENTION = Duration.ofHours(1);
    public static final int DEFAULT_CAPACITY = 10_000;

    private final Queue<Message> queue;
    private final Queue<Message> priorityQueue;
    private final Map<String, Status> messageStatuses;
    private final Clock clock;
    private final Duration retention;
    private final int capacity;
    /** Messages waiting in both queues; kept apart because ConcurrentLinkedQueue.size() walks the queue. */
    private final AtomicInteger waiting = new AtomicInteger();

    /** A finished status records when it finished, so it can be forgotten after the retention period. */
    private record Status(MessageStatus value, Instant finishedAt) {
    }

    public MessageQueue() {
        this(Clock.systemUTC(), DEFAULT_RETENTION);
    }

    public MessageQueue(Clock clock, Duration retention) {
        this(clock, retention, DEFAULT_CAPACITY);
    }

    /** @param capacity the most messages that may wait at once, across both priorities */
    public MessageQueue(Clock clock, Duration retention, int capacity) {
        if (capacity < 1) {
            throw new IllegalArgumentException("capacity must be at least 1, got " + capacity);
        }
        // First in, first out: within a priority, messages are consumed in the order they arrived.
        queue = new ConcurrentLinkedQueue<>();
        priorityQueue = new ConcurrentLinkedQueue<>();
        messageStatuses = new ConcurrentHashMap<>();
        this.clock = clock;
        this.retention = retention;
        this.capacity = capacity;
    }

    /**
     * Queues the message unless the queue is full.
     *
     * @return false, queueing nothing and recording no status, if {@code capacity} messages are waiting
     */
    public boolean offer(Message message) {
        if (waiting.incrementAndGet() > capacity) {
            waiting.decrementAndGet();
            return false;
        }
        if (message.messageType().getPriority() == MessagePriority.HIGH) {
            priorityQueue.add(message);
        } else {
            queue.add(message);
        }
        messageStatuses.put(message.messageId(), new Status(MessageStatus.QUEUED, null));
        return true;
    }

    /** As {@link #offer}, but throws when the queue is full. */
    public void add(Message message) {
        if (!offer(message)) {
            throw new IllegalStateException("queue full: " + capacity + " messages waiting");
        }
    }

    /**
     * Returns true if there are no messages in either the high or normal
     * priority queues, otherwise returns false.
     * @return boolean
     */
    public boolean isEmpty() {
        return priorityQueue.isEmpty() && queue.isEmpty();
    }

    /**
     * Get the next item from the queue, checking the high priority queue first,
     * then checking the normal priority queue. If no message is present,
     * returns null. The message stays {@code QUEUED} until it is marked finished.
     *
     * @return Message
     */
    public Message poll() {
        Message message = priorityQueue.poll();
        if (message == null) {
            message = queue.poll();
        }
        if (message != null) {
            waiting.decrementAndGet();
        }
        return message;
    }

    public void markProcessed(String messageId) {
        finish(messageId, MessageStatus.PROCESSED);
    }

    public void markFailed(String messageId) {
        finish(messageId, MessageStatus.FAILED);
    }

    private void finish(String messageId, MessageStatus status) {
        messageStatuses.put(messageId, new Status(status, clock.instant()));
    }

    /** Forgets finished statuses older than the retention period. Queued ones are always kept. */
    public void evictExpiredStatuses() {
        Instant cutoff = clock.instant().minus(retention);
        messageStatuses.values().removeIf(status -> status.finishedAt() != null && !status.finishedAt().isAfter(cutoff));
    }

    /**
     * Get the status of the message with the given id, or null if it was never queued or its
     * status has expired.
     */
    public MessageStatus getMessageStatus(String messageId) {
        Status status = messageStatuses.get(messageId);
        return status == null ? null : status.value();
    }

    /**
     * Get the current size of the message queue
     * @return int
     */
    public int size() {
        return queue.size() + priorityQueue.size();
    }

    /**
     * Get the current size of the low priority message queue
     * @return int
     */
    public int lowPrioritySize() {
        return queue.size();
    }

    /**
     * Get the current size of the high priority message queue
     * @return int
     */
    public int highPrioritySize() {
        return priorityQueue.size();
    }

    /**
     * Clear the message queue
     */
    public void clear() {
        queue.clear();
        priorityQueue.clear();
        messageStatuses.clear();
        waiting.set(0);
    }
}
