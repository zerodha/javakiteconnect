package com.zerodhatech.ticker;

import com.zerodhatech.models.Depth;
import com.zerodhatech.models.Tick;
import org.junit.Test;

import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class KiteTickerUnsignedFieldsTest {

    private static final long VOLUME_ABOVE_SIGNED_INT = 2419188400L;
    private static final long BUY_QTY_ABOVE_SIGNED_INT = 3000000000L;
    private static final long SELL_QTY_ABOVE_SIGNED_INT = 2500000000L;
    private static final long LTQ_ABOVE_SIGNED_INT = 2200000000L;
    private static final long OI_ABOVE_SIGNED_INT = 2800000000L;

    @Test
    public void quotePacketReadsQuantitiesAboveSignedIntMaxAsUnsigned() throws Exception {
        byte[] packet = new byte[44];
        putInt(packet, 0, tokenForSegment(1));
        putInt(packet, 4, 31285);
        putInt(packet, 8, (int) LTQ_ABOVE_SIGNED_INT);
        putInt(packet, 12, 31000);
        putInt(packet, 16, (int) VOLUME_ABOVE_SIGNED_INT);
        putInt(packet, 20, (int) BUY_QTY_ABOVE_SIGNED_INT);
        putInt(packet, 24, (int) SELL_QTY_ABOVE_SIGNED_INT);
        putInt(packet, 28, 31110);
        putInt(packet, 32, 31545);
        putInt(packet, 36, 31050);
        putInt(packet, 40, 31025);

        Tick tick = parseOne(packet);

        assertEquals(312.85, tick.getLastTradedPrice(), 0.0001);
        assertEquals(LTQ_ABOVE_SIGNED_INT, (long) tick.getLastTradedQuantity());
        assertEquals(VOLUME_ABOVE_SIGNED_INT, tick.getVolumeTradedToday());
        assertEquals(BUY_QTY_ABOVE_SIGNED_INT, (long) tick.getTotalBuyQuantity());
        assertEquals(SELL_QTY_ABOVE_SIGNED_INT, (long) tick.getTotalSellQuantity());
        assertEquals(310.25, tick.getClosePrice(), 0.0001);
    }

    @Test
    public void fullPacketReadsOpenInterestAndDepthQuantityAsUnsigned() throws Exception {
        byte[] packet = new byte[184];
        putInt(packet, 0, tokenForSegment(2));
        putInt(packet, 4, 10000);
        putInt(packet, 8, 10);
        putInt(packet, 12, 9900);
        putInt(packet, 16, (int) VOLUME_ABOVE_SIGNED_INT);
        putInt(packet, 20, 100);
        putInt(packet, 24, 200);
        putInt(packet, 28, 9900);
        putInt(packet, 32, 10100);
        putInt(packet, 36, 9800);
        putInt(packet, 40, 9950);
        putInt(packet, 44, 1700000000);
        putInt(packet, 48, (int) OI_ABOVE_SIGNED_INT);
        putInt(packet, 52, (int) OI_ABOVE_SIGNED_INT);
        putInt(packet, 56, (int) BUY_QTY_ABOVE_SIGNED_INT);
        putInt(packet, 60, 1700000000);
        putInt(packet, 64, 1500);
        putInt(packet, 68, 10050);
        putShort(packet, 72, 40000);

        Tick tick = parseOne(packet);

        assertEquals(VOLUME_ABOVE_SIGNED_INT, tick.getVolumeTradedToday());
        assertEquals(OI_ABOVE_SIGNED_INT, (long) tick.getOi());
        assertEquals(OI_ABOVE_SIGNED_INT, (long) tick.getOpenInterestDayHigh());
        assertEquals(BUY_QTY_ABOVE_SIGNED_INT, (long) tick.getOpenInterestDayLow());
        Depth bid = tick.getMarketDepth().get("buy").get(0);
        assertEquals(1500, bid.getQuantity());
        assertEquals(100.50, bid.getPrice(), 0.0001);
        assertEquals(40000, bid.getOrders());
    }

    @Test
    public void negativePricesStayNegative() throws Exception {
        byte[] packet = new byte[8];
        putInt(packet, 0, tokenForSegment(7));
        putInt(packet, 4, -4000);

        Tick tick = parseOne(packet);
        assertEquals(-40.0, tick.getLastTradedPrice(), 0.0001);
    }

    @Test
    public void heartbeatPacketIsIgnored() throws Exception {
        ArrayList<Tick> ticks = parse(new byte[] {0});
        assertTrue(ticks.isEmpty());
    }

    private static int tokenForSegment(int segment) {
        return (408065 & ~0xff) | segment;
    }

    private static Tick parseOne(byte[] packet) throws Exception {
        byte[] frame = new byte[4 + packet.length];
        putShort(frame, 0, 1);
        putShort(frame, 2, packet.length);
        System.arraycopy(packet, 0, frame, 4, packet.length);
        ArrayList<Tick> ticks = parse(frame);
        assertEquals(1, ticks.size());
        return ticks.get(0);
    }

    @SuppressWarnings("unchecked")
    private static ArrayList<Tick> parse(byte[] frame) throws Exception {
        KiteTicker ticker = new KiteTicker("access", "key");
        Method method = KiteTicker.class.getDeclaredMethod("parseBinary", byte[].class);
        method.setAccessible(true);
        return (ArrayList<Tick>) method.invoke(ticker, frame);
    }

    private static void putInt(byte[] buffer, int offset, int value) {
        ByteBuffer.wrap(buffer).order(ByteOrder.BIG_ENDIAN).putInt(offset, value);
    }

    private static void putShort(byte[] buffer, int offset, int value) {
        ByteBuffer.wrap(buffer).order(ByteOrder.BIG_ENDIAN).putShort(offset, (short) value);
    }
}
