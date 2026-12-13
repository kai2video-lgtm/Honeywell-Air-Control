package ie.aircontrol;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.bluetooth.*;
import android.bluetooth.le.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;

@SuppressLint("MissingPermission")
public class MainActivity extends Activity {
    private final Handler h = new Handler(Looper.getMainLooper());
    private BluetoothAdapter adapter;
    private BluetoothLeScanner scanner;
    private BluetoothGatt gatt;
    private BluetoothGattCharacteristic tx;
    private boolean ready, scanning, busy, ru, initialized;
    private int expected = -1, phase = 0, generation = 0;
    private TextView connection, sound, detail, log, language;
    private Button scan, disconnect, off, on, query, quickMute;
    private BluetoothDevice lastDevice; private String lastName; private int firstAction=-1;
    private LinearLayout devices;
    private final Set<String> seen = new HashSet<>();
    private final StringBuilder journal = new StringBuilder();
    private final int BG=0xff10191d, PANEL=0xff1d2b30, WHITE=0xffedf5f3, MUTED=0xffa8bcbf, GREEN=0xff80d6bd;
    private String tr(String r,String e){return ru?r:e;}
    private int dp(float x){return (int)(getResources().getDisplayMetrics().density*x+.5f);}
    @Override public void onCreate(Bundle state){super.onCreate(state); ru=getPreferences(0).getBoolean("ru", !Locale.getDefault().getLanguage().equals("en")); adapter=getSystemService(BluetoothManager.class).getAdapter(); build();}
    private GradientDrawable bg(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
    private TextView text(String s,int size,int color){TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setTextColor(color);return v;}
    private void add(LinearLayout l,View v,int gap){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(gap);l.addView(v,p);}
    private LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private LinearLayout panel(){LinearLayout l=column();l.setBackground(bg(PANEL,18));l.setPadding(dp(18),dp(16),dp(18),dp(16));return l;}
    private Button button(String s,boolean primary,Runnable action){Button b=new Button(this);b.setText(s);b.setTextSize(15);b.setAllCaps(false);b.setMinHeight(dp(52));b.setTextColor(primary?BG:WHITE);b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(primary?GREEN:0xff35484f));b.setOnClickListener(v->action.run());return b;}
    private void build(){
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(BG);LinearLayout root=column();root.setPadding(dp(20),dp(20),dp(20),dp(24));scroll.addView(root);setContentView(scroll);
        language=text(ru?"English":"Русский",14,GREEN);language.setGravity(Gravity.END);language.setPadding(0,0,0,dp(8));language.setOnClickListener(v->{closeConnection();ru=!ru;getPreferences(0).edit().putBoolean("ru",ru).apply();build();});add(root,language,0);
        TextView title=text("Honeywell\nAir Control",30,WHITE);title.setTypeface(null,Typeface.BOLD);add(root,title,0);add(root,text("HTRAM-V1-W  /  Bluetooth LE  /  v0.1.2",14,MUTED),7);
        LinearLayout c=panel();add(root,c,22);add(c,text(tr("УСТРОЙСТВО","DEVICE"),12,GREEN),0);connection=text(tr("Не подключено","Not connected"),19,WHITE);add(c,connection,8);
        scan=button(tr("Найти датчик","Find monitor"),true,this::startScan);add(c,scan,12);devices=column();add(c,devices,4);disconnect=button(tr("Отключиться","Disconnect"),false,()->{closeConnection();connection.setText(tr("Не подключено","Not connected"));});add(c,disconnect,4);
        LinearLayout s=panel();add(root,s,16);add(s,text(tr("ЗВУКОВОЙ СИГНАЛ ДАТЧИКА","MONITOR AUDIBLE ALARM"),12,GREEN),0);sound=text(tr("Состояние неизвестно","State unknown"),25,WHITE);sound.setTypeface(null,Typeface.BOLD);add(s,sound,12);detail=text(tr("Подключись к датчику, чтобы прочитать настройку.","Connect to read the current setting."),14,MUTED);add(s,detail,8);
        off=button(tr("Отключить звук","Mute alarm"),true,()->new AlertDialog.Builder(this).setTitle(tr("Отключить динамик?","Mute the monitor?" )).setMessage(tr("Следи за показаниями и визуальными предупреждениями CO₂ на датчике.","Keep checking CO₂ readings and visual warnings on the monitor.")).setNegativeButton(tr("Отмена","Cancel"),null).setPositiveButton(tr("Отключить","Mute"),(d,w)->command(0)).show());add(s,off,16);
        on=button(tr("Включить звук","Enable alarm"),false,()->command(1));add(s,on,6);query=button(tr("Проверить состояние","Refresh state"),false,()->command(-1));add(s,query,6);
        quickMute=button(tr("Быстро отключить при подключении","Mute on fresh connection"),false,()->new AlertDialog.Builder(this).setTitle(tr("Отключить динамик?","Mute the monitor?")).setMessage(tr("Соединение будет установлено заново; команда отключения отправится первой. Следи за CO₂ по экрану.","Reconnect and send the mute command first. Continue checking CO₂ on the monitor.")).setNegativeButton(tr("Отмена","Cancel"),null).setPositiveButton(tr("Отключить","Mute"),(d,w)->{if(lastDevice!=null)connect(lastDevice,lastName,0);}).show());add(s,quickMute,6);
        add(root,text(tr("Локальная работа · Без аккаунта и интернета","Local only · No account or internet"),13,MUTED),16);
        LinearLayout diag=panel();add(root,diag,16);add(diag,text(tr("Диагностика","Diagnostics"),16,WHITE),0);log=text(journal.toString(),11,MUTED);log.setTypeface(Typeface.MONOSPACE);log.setTextIsSelectable(true);add(diag,log,8);add(diag,button(tr("Копировать журнал","Copy log"),false,()->{getSystemService(android.content.ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("BLE log",journal.toString()));}),8);updateButtons();
    }
    private void record(String s){journal.append(new java.text.SimpleDateFormat("HH:mm:ss",Locale.ROOT).format(new Date())).append("  ").append(s).append('\n');if(journal.length()>12000)journal.delete(0,journal.length()-10000);if(log!=null)log.setText(journal.toString());}
    private void updateButtons(){if(off==null)return;off.setEnabled(ready&&!busy);on.setEnabled(ready&&!busy);query.setEnabled(ready&&!busy);scan.setEnabled(gatt==null&&!scanning);disconnect.setEnabled(gatt!=null||scanning);if(quickMute!=null)quickMute.setEnabled(lastDevice!=null&&!scanning&&allowed());}
    private boolean allowed(){return checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN)==PackageManager.PERMISSION_GRANTED&&checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)==PackageManager.PERMISSION_GRANTED;}
    private void startScan(){
        if(!allowed()){requestPermissions(new String[]{Manifest.permission.BLUETOOTH_SCAN,Manifest.permission.BLUETOOTH_CONNECT},42);return;}
        if(adapter==null){connection.setText(tr("Bluetooth недоступен","Bluetooth unavailable"));return;}
        if(!adapter.isEnabled()){startActivityForResult(new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE),43);return;}
        stopScan();seen.clear();devices.removeAllViews();connection.setText(tr("Поиск датчика…","Searching…"));
        for(BluetoothDevice d:adapter.getBondedDevices())if(matches(d.getName())) showDevice(d,d.getName());
        scanner=adapter.getBluetoothLeScanner();if(scanner==null){connection.setText(tr("Сканер недоступен","Scanner unavailable"));return;}
        scanning=true;updateButtons();try{scanner.startScan(null,new ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build(),scanCallback);}catch(Exception e){stopScan();record(e.toString());connection.setText(tr("Ошибка поиска","Scan failed"));return;}
        h.postDelayed(scanEnd,15000);
    }
    private final Runnable scanEnd=()->{stopScan();if(gatt==null)connection.setText(seen.isEmpty()?tr("Датчик не найден. Активируй Bluetooth на датчике.","Not found. Enable pairing on the monitor."):tr("Выбери датчик","Choose monitor"));};
    private boolean matches(String n){return n!=null&&(n.toLowerCase(Locale.ROOT).contains("htram")||n.toLowerCase(Locale.ROOT).contains("honeywell"));}
    private final ScanCallback scanCallback=new ScanCallback(){@Override public void onScanResult(int t,ScanResult r){h.post(()->{if(!scanning)return;ScanRecord rec=r.getScanRecord();String n=rec==null?null:rec.getDeviceName();if(n==null)n=r.getDevice().getName();boolean svc=rec!=null&&rec.getServiceUuids()!=null&&rec.getServiceUuids().contains(new ParcelUuid(Protocol.SERVICE));if(matches(n)||svc)showDevice(r.getDevice(),n);});} @Override public void onScanFailed(int code){h.post(()->{stopScan();record("Scan error: "+code);connection.setText(tr("Ошибка поиска","Scan error")+" "+code);});}};
    private void showDevice(BluetoothDevice d,String n){if(!seen.add(d.getAddress()))return;String name=n==null?"HTRAM":n;add(devices,button(name+" · "+d.getAddress().substring(12),false,()->connect(d,name)),3);}
    private void stopScan(){h.removeCallbacks(scanEnd);if(scanning&&scanner!=null&&allowed())try{scanner.stopScan(scanCallback);}catch(Exception ignored){}scanning=false;scanner=null;updateButtons();}
    @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==42&&allowed())startScan();else if(r==42)connection.setText(tr("Нужно разрешение «Устройства поблизости»","Nearby devices permission required"));}
    @Override protected void onActivityResult(int r,int c,Intent d){super.onActivityResult(r,c,d);if(r==43&&c==RESULT_OK)startScan();}
    private void connect(BluetoothDevice device,String name){connect(device,name,-1);}
    private void connect(BluetoothDevice device,String name,int action){closeConnection();lastDevice=device;lastName=name;firstAction=action;devices.removeAllViews();connection.setText(tr("Подключение: ","Connecting: ")+name);record("Connect "+name);try{gatt=device.connectGatt(this,false,callback,BluetoothDevice.TRANSPORT_LE);if(gatt==null){fail(tr("Не удалось подключиться","Connection failed"));return;}}catch(Exception e){record(e.toString());fail(tr("Не удалось подключиться","Connection failed"));return;}updateButtons();int gen=generation;h.postDelayed(()->{if(gen==generation&&!ready)fail(tr("Время подключения истекло","Connection timed out"));},25000);}
    private final BluetoothGattCallback callback=new BluetoothGattCallback(){
        @Override public void onConnectionStateChange(BluetoothGatt g,int status,int state){h.post(()->{if(g!=gatt)return;record("Connection status="+status+" state="+state);if(status!=0||state==BluetoothProfile.STATE_DISCONNECTED){fail(tr("Соединение прервано","Disconnected")+" ("+status+")");}else if(state==BluetoothProfile.STATE_CONNECTED){connection.setText(tr("Подключено. Проверка сервиса…","Connected. Checking service…"));if(!g.discoverServices())fail(tr("Ошибка обнаружения сервисов","Service discovery failed"));}});}
        @Override public void onServicesDiscovered(BluetoothGatt g,int status){h.post(()->{if(g!=gatt)return;if(status!=0){fail("GATT discovery: "+status);return;}BluetoothGattService svc=g.getService(Protocol.SERVICE);if(svc==null){fail(tr("Это не поддерживаемый датчик","Unsupported device"));return;}tx=svc.getCharacteristic(Protocol.WRITE);BluetoothGattCharacteristic rx=svc.getCharacteristic(Protocol.NOTIFY);if(tx==null||rx==null||(tx.getProperties()&BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE)==0){fail(tr("Не найдены нужные характеристики","Required characteristics unavailable"));return;}BluetoothGattDescriptor d=rx.getDescriptor(Protocol.CCCD);boolean notify=(rx.getProperties()&BluetoothGattCharacteristic.PROPERTY_NOTIFY)!=0;if(d==null||(!notify&&(rx.getProperties()&BluetoothGattCharacteristic.PROPERTY_INDICATE)==0)||!g.setCharacteristicNotification(rx,true)){fail(tr("Не удалось включить уведомления","Cannot enable notifications"));return;}byte[] v=notify?BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE:BluetoothGattDescriptor.ENABLE_INDICATION_VALUE;boolean ok;if(Build.VERSION.SDK_INT>=33)ok=g.writeDescriptor(d,v)==BluetoothStatusCodes.SUCCESS;else{d.setValue(v);ok=g.writeDescriptor(d);}if(!ok)fail(tr("Ошибка подписки","Subscription failed"));});}
        @Override public void onDescriptorWrite(BluetoothGatt g,BluetoothGattDescriptor d,int status){h.post(()->{if(g!=gatt||!Protocol.CCCD.equals(d.getUuid()))return;if(status!=0){fail(tr("Ошибка подписки","Subscription failed")+" "+status);return;}record("Notifications enabled");if(firstAction==0){firstAction=-1;initialized=true;ready=true;connection.setText(tr("Быстрое отключение","Quick mute"));command(0);}else beginSession();});}
        @Override public void onCharacteristicWrite(BluetoothGatt g,BluetoothGattCharacteristic c,int status){h.post(()->{if(g!=gatt||!Protocol.WRITE.equals(c.getUuid()))return;record("Write status="+status);if(!busy)return;if(status!=0){fail(tr("Ошибка отправки","Write failed")+" "+status);return;}
            int gen=generation, op=operation;
            if(phase==10){phase=11;h.postDelayed(()->{if(gen==generation&&op==operation&&busy&&phase==11)send(Protocol.REALTIME);},350);}
            else if(phase==11){phase=13;h.postDelayed(()->{if(gen==generation&&op==operation&&busy&&phase==13)send(Protocol.INIT);},350);}
            else if(phase==13){phase=14;h.postDelayed(()->{if(gen==generation&&op==operation&&busy&&phase==14)send(Protocol.HEARTBEAT);},350);}
            else if(phase==14){phase=15;h.postDelayed(()->{if(gen==generation&&op==operation&&busy&&phase==15){initialized=true;ready=true;busy=false;connection.setText(tr("Датчик подключён","Monitor connected"));record("Initialization writes completed; checking alarm state");command(-1);schedulePoll();}},350);}
            else if(phase==1){phase=2;h.postDelayed(()->{if(gen==generation&&op==operation&&busy&&phase==2)sendQuery();},800);}
            else if(phase==12){phase=0;busy=false;updateButtons();}});}
        @Override public void onCharacteristicChanged(BluetoothGatt g,BluetoothGattCharacteristic c,byte[] value){byte[] b=value.clone();h.post(()->receive(g,c,b));}
        @Override public void onCharacteristicChanged(BluetoothGatt g,BluetoothGattCharacteristic c){byte[] b=c.getValue();if(b!=null){byte[] copy=b.clone();h.post(()->receive(g,c,copy));}}
    };
    private void command(int desired){if(!ready||busy)return;busy=true;expected=desired;phase=desired<0?3:1;sound.setTextColor(WHITE);sound.setText(tr("Проверка…","Checking…"));detail.setText(tr("Ожидание ответа датчика","Waiting for monitor response"));updateButtons();int gen=generation;int op=++operation;h.postDelayed(()->{if(generation==gen&&operation==op&&busy){fail(tr("Нет подтверждения. Подключись снова.","No confirmation. Reconnect and retry."));}},12000);if(desired<0)sendQuery();else send(desired==0?Protocol.OFF:Protocol.ON);}
    private int operation=0;
    private void beginSession(){
        ready=false;initialized=false;busy=true;phase=10;
        connection.setText(tr("Инициализация Bluetooth…","Initializing Bluetooth…"));
        updateButtons();
        int gen=generation,op=++operation;
        h.postDelayed(()->{if(gen==generation&&op==operation&&!initialized)fail(tr("Ошибка инициализации","Initialization timeout"));},6000);
        record("Sync device clock (UTC)");
        send(Protocol.syncTime(Calendar.getInstance(TimeZone.getTimeZone("UTC"))));
    }
    private final Runnable pollTask=new Runnable(){@Override public void run(){
        if(!ready||!initialized||gatt==null)return;
        if(!busy){
            busy=true;phase=12;int gen=generation,op=++operation;
            updateButtons();send(Protocol.HEARTBEAT);
            h.postDelayed(()->{if(gen==generation&&op==operation&&busy&&phase==12)fail(tr("Нет подтверждения записи","Polling write timeout"));},3000);
        }
        schedulePoll();
    }};
    private void schedulePoll(){h.removeCallbacks(pollTask);if(ready&&initialized)h.postDelayed(pollTask,1000);}
    private void sendQuery(){phase=3;send(Protocol.QUERY);}
    private void send(byte[] b){if(gatt==null||tx==null){unknown(tr("Нет соединения","Not connected"));return;}record("TX "+Protocol.hex(b));try{boolean ok;if(Build.VERSION.SDK_INT>=33)ok=gatt.writeCharacteristic(tx,b,BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE)==BluetoothStatusCodes.SUCCESS;else{tx.setWriteType(BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE);tx.setValue(b);ok=gatt.writeCharacteristic(tx);}if(!ok)fail(tr("Команда не отправлена","Command not sent"));}catch(Exception e){record(e.toString());fail(tr("Ошибка отправки","Write error"));}}
    private void receive(BluetoothGatt g,BluetoothGattCharacteristic c,byte[] b){if(g!=gatt||!Protocol.NOTIFY.equals(c.getUuid()))return;record("RX "+Protocol.hex(b));int value=Protocol.soundState(b);if(value<0||!busy||phase!=3)return;int target=expected;busy=false;phase=0;expected=-1;sound.setText(value==0?tr("Звук отключён","Alarm muted"):tr("Звук включён","Alarm enabled"));sound.setTextColor(GREEN);detail.setText(target>=0&&value!=target?tr("Датчик не подтвердил нужную настройку.","Monitor reported a different state."):tr("Подтверждено ответом датчика.","Confirmed by monitor response."));updateButtons();}
    private void unknown(String msg){busy=false;phase=0;expected=-1;sound.setTextColor(WHITE);sound.setText(tr("Состояние неизвестно","State unknown"));detail.setText(msg);record(msg);updateButtons();}
    private void fail(String msg){closeConnection();connection.setText(msg);detail.setText(tr("Подключись снова для проверки.","Reconnect to verify."));record(msg);}
    private void closeConnection(){generation++;operation++;firstAction=-1;h.removeCallbacks(pollTask);stopScan();ready=false;initialized=false;busy=false;phase=0;expected=-1;tx=null;BluetoothGatt old=gatt;gatt=null;if(old!=null)try{old.disconnect();old.close();}catch(Exception ignored){}if(sound!=null)unknown(tr("Нет соединения","Not connected"));updateButtons();}
    @Override protected void onDestroy(){closeConnection();h.removeCallbacksAndMessages(null);super.onDestroy();}
}
