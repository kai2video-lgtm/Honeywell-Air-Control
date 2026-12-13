package ie.aircontrol;
public class ProtocolTest {
    private static void check(boolean b){if(!b)throw new AssertionError();}
    public static void main(String[] args){
        check(Protocol.hex(Protocol.OFF).equals("7B410009264301000000AB637D"));
        check(Protocol.hex(Protocol.ON).equals("7B4100092643010000012B667D"));
        check(Protocol.hex(Protocol.QUERY).equals("7B4100072623010009C07D"));
        // Actual response from the owner's HTRAM, without device identifiers.
        check(Protocol.soundState(Protocol.bytes("7B410009272301000001C2657D"))==1);
        // Synthetic mute reply with computed CRC, not yet observed on hardware.
        check(Protocol.soundState(Protocol.bytes("7B41000927230100000042607D"))==0);
        check(Protocol.soundState(Protocol.bytes("7B41000927230100000100007D"))==-1);
        check(Protocol.soundState(Protocol.OFF)==-1);
        check(Protocol.soundState(new byte[]{0x7b,0x41})==-1);
        check(Protocol.soundState(null)==-1);
        check(Protocol.valid(Protocol.INIT));
        check(Protocol.valid(Protocol.REALTIME));
        check(Protocol.valid(Protocol.QUERY));
        check(Protocol.valid(Protocol.OFF));
        check(Protocol.valid(Protocol.ON));
        check(Protocol.valid(Protocol.HEARTBEAT));
        java.util.Calendar utc=java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"));
        utc.clear();utc.set(2026,11,13,20,58,18);
        byte[] clock=Protocol.syncTime(utc);
        check(Protocol.valid(clock));
        check(Protocol.hex(clock).startsWith("7B41000C2242011A0C0D143A12"));
        System.out.println("17 protocol checks passed; one captured response, synthetic mute response.");
    }
}
