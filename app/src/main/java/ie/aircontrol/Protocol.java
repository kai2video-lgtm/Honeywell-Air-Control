package ie.aircontrol;
import java.util.UUID;
final class Protocol {
    static final UUID SERVICE = UUID.fromString("fc247940-6e08-11e4-80fc-0002a5d5c51b");
    static final UUID WRITE = UUID.fromString("3d115840-6e0b-11e4-b24f-0002a5d5c51b");
    static final UUID NOTIFY = UUID.fromString("f833d6c0-6e0b-11e4-9136-0002a5d5c51b");
    static final UUID CCCD = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb");
    static final byte[] OFF = bytes("7B410009264301000000AB637D");
    static final byte[] ON = bytes("7B4100092643010000012B667D");
    static final byte[] QUERY = bytes("7B4100072623010009C07D");
    static byte[] bytes(String s) { byte[] b=new byte[s.length()/2]; for(int i=0;i<b.length;i++) b[i]=(byte)Integer.parseInt(s.substring(i*2,i*2+2),16); return b; }
    static String hex(byte[] b) { StringBuilder s=new StringBuilder(); for(byte v:b) s.append(String.format(java.util.Locale.ROOT,"%02X",v&255)); return s.toString(); }
    // Honeywell DeviceSettingPresenter parses command at offset 4 and state at offset 9.
    static int soundState(byte[] b) { if(b==null || b.length<13 || b[0]!=0x7b || b[b.length-1]!=0x7d || b[4]!=0x27 || b[5]!=0x23) return -1; return b[9]==0?0:b[9]==1?1:-1; }
}
