package com.tfr.vigilant.queue;

import com.tfr.vigilant.model.message.Message;
import com.tfr.vigilant.model.message.MessageType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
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

        assertEquals("QUEUED", mq.getMessageStatus(m_lp.messageId()));
    }

    @Test
    public void testGetMessageStatus_GivenMessagesNotInQueue_ExpectNullStatus() {
        assertNull(mq.getMessageStatus(m_lp.messageId()));
    }

    // DocumentsCurrentBehavior: the status is removed. Should report the message as consumed.
    @Test
    public void testGetMessageStatus_GivenMessagePolled_ExpectNullStatus() {
        mq.add(m_lp);
        mq.poll();

        assertNull(mq.getMessageStatus(m_lp.messageId()));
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
