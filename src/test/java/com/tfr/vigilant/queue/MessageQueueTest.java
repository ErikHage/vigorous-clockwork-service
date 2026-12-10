package com.tfr.vigilant.queue;

import com.tfr.vigilant.model.message.Message;
import com.tfr.vigilant.model.message.MessageStatus;
import com.tfr.vigilant.model.message.MessageType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class MessageQueueTest {

    private final Instant dt1 = Instant.parse("2023-01-01T01:00:00Z");
    private final Message m_hp = new Message("some-id-1", MessageType.TEST_HP, "content", dt1);
    private final Message m_lp = new Message("some-id-2", MessageType.TEST_LP, "content", dt1);

    private MessageQueue mq;

    @BeforeEach
    public void setUp() {
        mq = new MessageQueue();
    }

    @AfterEach
    public void cleanUp() {
        mq.clear();
    }

    @Test
    public void testAdd_GivenHighPriorityMessage_ExpectAddedToHighPriorityQueue() {
        mq.add(m_hp);

        assertEquals(1, mq.highPrioritySize());
        assertEquals(0, mq.lowPrioritySize());
        assertEquals(1, mq.size());
    }

    @Test
    public void testAdd_GivenLowPriorityMessage_ExpectAddedToLowPriorityQueue() {
        mq.add(m_lp);

        assertEquals(0, mq.highPrioritySize());
        assertEquals(1, mq.lowPrioritySize());
        assertEquals(1, mq.size());
    }

    @Test
    public void testPoll_GivenMessagesInBothQueues_ExpectHighPriorityMessageFirst() {
        mq.add(m_lp);
        mq.add(m_hp);

        assertEquals(m_hp, mq.poll());
        assertEquals(m_lp, mq.poll());
    }

    @Test
    public void testGetMessageStatus_GivenMessagesInQueue_ExpectQueuedStatus() {
        mq.add(m_lp);

        assertEquals(MessageStatus.QUEUED, mq.getMessageStatus(m_lp.messageId()));
    }

    @Test
    public void testGetMessageStatus_GivenMessagesNotInQueue_ExpectNullStatus() {
        assertNull(mq.getMessageStatus(m_lp.messageId()));
    }

    @Test
    public void testGetMessageStatus_GivenMessagePolledButNotFinished_ExpectQueued() {
        mq.add(m_lp);
        mq.poll();

        assertEquals(MessageStatus.QUEUED, mq.getMessageStatus(m_lp.messageId()));
    }

    @Test
    public void testGetMessageStatus_GivenMessageProcessed_ExpectProcessed() {
        mq.add(m_lp);
        mq.poll();
        mq.markProcessed(m_lp.messageId());

        assertEquals(MessageStatus.PROCESSED, mq.getMessageStatus(m_lp.messageId()));
    }

    @Test
    public void testGetMessageStatus_GivenMessageFailed_ExpectFailed() {
        mq.add(m_lp);
        mq.poll();
        mq.markFailed(m_lp.messageId());

        assertEquals(MessageStatus.FAILED, mq.getMessageStatus(m_lp.messageId()));
    }

    @Test
    public void testEvictExpiredStatuses_KeepsFinishedStatusesForTheRetentionPeriod() {
        MutableClock clock = new MutableClock(dt1);
        MessageQueue timed = new MessageQueue(clock, Duration.ofHours(1));
        timed.add(m_lp);
        timed.add(m_hp);
        timed.poll();
        timed.markProcessed(m_hp.messageId());

        clock.advance(Duration.ofMinutes(59));
        timed.evictExpiredStatuses();
        assertEquals(MessageStatus.PROCESSED, timed.getMessageStatus(m_hp.messageId()));

        clock.advance(Duration.ofMinutes(1));
        timed.evictExpiredStatuses();
        assertNull(timed.getMessageStatus(m_hp.messageId()));
    }

    @Test
    public void testEvictExpiredStatuses_NeverForgetsAQueuedMessage() {
        MutableClock clock = new MutableClock(dt1);
        MessageQueue timed = new MessageQueue(clock, Duration.ofHours(1));
        timed.add(m_lp);

        clock.advance(Duration.ofDays(2));
        timed.evictExpiredStatuses();

        assertEquals(MessageStatus.QUEUED, timed.getMessageStatus(m_lp.messageId()));
    }

    @Test
    public void testOffer_GivenAFullQueue_ExpectRejectedUntilAMessageLeaves() {
        MessageQueue small = new MessageQueue(Clock.systemUTC(), Duration.ofHours(1), 2);
        Message third = new Message("third", MessageType.LOG, "content", dt1);

        assertTrue(small.offer(m_lp));
        assertTrue(small.offer(m_hp));
        assertFalse(small.offer(third));
        assertNull(small.getMessageStatus("third"));
        assertEquals(2, small.size());

        small.poll();
        assertTrue(small.offer(third));
    }

    @Test
    public void testAdd_GivenAFullQueue_ExpectException() {
        MessageQueue small = new MessageQueue(Clock.systemUTC(), Duration.ofHours(1), 1);
        small.add(m_lp);

        assertThrows(IllegalStateException.class, () -> small.add(m_hp));
    }

    @Test
    public void testClear_FreesTheCapacity() {
        MessageQueue small = new MessageQueue(Clock.systemUTC(), Duration.ofHours(1), 1);
        small.add(m_lp);
        small.clear();

        assertTrue(small.offer(m_hp));
    }

    @Test
    public void testConstructor_GivenNoCapacity_ExpectException() {
        assertThrows(IllegalArgumentException.class, () -> new MessageQueue(Clock.systemUTC(), Duration.ofHours(1), 0));
    }

    /** A clock the test moves by hand. */
    private static final class MutableClock extends Clock {
        private Instant now;

        MutableClock(Instant start) {
            this.now = start;
        }

        void advance(Duration by) {
            now = now.plus(by);
        }

        @Override
        public Instant instant() {
            return now;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            throw new UnsupportedOperationException();
        }
    }

    @Test
    public void testPoll_GivenEmptyQueue_ExpectNull() {
        assertNull(mq.poll());
    }

    @Test
    public void testPoll_GivenMessagesOfSamePriority_ExpectArrivalOrder() {
        List<Message> added = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            // The same timestamp for all ten: order must come from arrival, not the clock.
            Message message = new Message("m" + i, MessageType.LOG, "content", dt1);
            added.add(message);
            mq.add(message);
        }

        List<Message> polled = new ArrayList<>();
        while (!mq.isEmpty()) polled.add(mq.poll());

        assertEquals(added, polled);
    }

    @Test
    public void testPoll_GivenLaterMessageWithEarlierTimestamp_ExpectArrivalOrder() {
        Message first = new Message("first", MessageType.LOG, "content", dt1);
        Message second = new Message("second", MessageType.LOG, "content", dt1.minusSeconds(60));

        mq.add(first);
        mq.add(second);

        assertEquals(first, mq.poll());
        assertEquals(second, mq.poll());
    }

    @Test
    public void testClear_GivenQueuedMessages_ExpectQueuesAndStatusesEmpty() {
        mq.add(m_hp);
        mq.add(m_lp);

        mq.clear();

        assertTrue(mq.isEmpty());
        assertEquals(0, mq.size());
        assertNull(mq.getMessageStatus(m_hp.messageId()));
        assertNull(mq.getMessageStatus(m_lp.messageId()));
    }

    @Test
    void testIsEmpty_GivenEmptyQueue_ReturnTrue() {
        assertTrue(mq.isEmpty());
    }

    @Test
    void testIsEmpty_GivenNonEmptyQueue_ReturnFalse() {
        mq.add(m_lp);
        assertFalse(mq.isEmpty());
    }
}
