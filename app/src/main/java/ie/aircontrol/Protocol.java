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
    // CMBLERequest.changeBleMode(true): mode 01 00, length 08 and CRC16.
    static final byte[] INIT = bytes("7B4100087458010100AB5D7D");
    static final byte[] REALTIME = bytes("7B41000740440200FC3E7D");
    // Dedicated heartbeat is present in Honeywell CMBLERequest. Its use here is experimental.
    static final byte[] HEARTBEAT = bytes("7B41000624010178227D");
    static byte[] syncTime(java.util.Calendar utc) {
        byte[] b=bytes("7B41000C22420100000000000000007D");
        b[7]=(byte)(utc.get(java.util.Calendar.YEAR)%100);
        b[8]=(byte)(utc.get(java.util.Calendar.MONTH)+1);
        b[9]=(byte)utc.get(java.util.Calendar.DAY_OF_MONTH);
        b[10]=(byte)utc.get(java.util.Calendar.HOUR_OF_DAY);
        b[11]=(byte)utc.get(java.util.Calendar.MINUTE);
        b[12]=(byte)utc.get(java.util.Calendar.SECOND);
        int c=crc16(b,13);b[13]=(byte)(c>>8);b[14]=(byte)c;
        return b;
    }
    static int crc16(byte[] b,int length) {
        int crc=0;
        for(int i=0;i<length;i++) { crc^=(b[i]&255)<<8; for(int j=0;j<8;j++) crc=((crc<<1)^((crc&0x8000)!=0?0x8005:0))&0xffff; }
        return crc;
    }
    static boolean valid(byte[] b) {
        if(b==null||b.length<9||b[0]!=0x7b||b[1]!=0x41||b[b.length-1]!=0x7d) return false;
        int n=(b[2]&255)*256+(b[3]&255);
        return n+4==b.length && crc16(b,b.length-3)==(((b[b.length-3]&255)<<8)|(b[b.length-2]&255));
    }
    static byte[] bytes(String s) { byte[] b=new byte[s.length()/2]; for(int i=0;i<b.length;i++) b[i]=(byte)Integer.parseInt(s.substring(i*2,i*2+2),16); return b; }
    static String hex(byte[] b) { StringBuilder s=new StringBuilder(); for(byte v:b) s.append(String.format(java.util.Locale.ROOT,"%02X",v&255)); return s.toString(); }
    // Honeywell DeviceSettingPresenter parses command at offset 4 and state at offset 9.
    static int soundState(byte[] b) { if(!valid(b) || b.length!=13 || b[4]!=0x27 || b[5]!=0x23) return -1; return b[9]==0?0:b[9]==1?1:-1; }
}
