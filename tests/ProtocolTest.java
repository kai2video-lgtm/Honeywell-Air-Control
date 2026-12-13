package ie.aircontrol;
public class ProtocolTest {
    private static void check(boolean b){if(!b)throw new AssertionError();}
    public static void main(String[] args){
        check(Protocol.hex(Protocol.OFF).equals("7B410009264301000000AB637D"));
        check(Protocol.hex(Protocol.ON).equals("7B4100092643010000012B667D"));
        check(Protocol.hex(Protocol.QUERY).equals("7B4100072623010009C07D"));
        // Synthetic responses for parser tests; not captured from a physical monitor.
        check(Protocol.soundState(Protocol.bytes("7B41000927230100000000007D"))==0);
        check(Protocol.soundState(Protocol.bytes("7B41000927230100000100007D"))==1);
        check(Protocol.soundState(Protocol.bytes("7B41000927230100000200007D"))==-1);
        check(Protocol.soundState(Protocol.OFF)==-1);
        check(Protocol.soundState(new byte[]{0x7b,0x41})==-1);
        check(Protocol.soundState(null)==-1);
        System.out.println("9 protocol checks passed (synthetic responses).");
    }
}
